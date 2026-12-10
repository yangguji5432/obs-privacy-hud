// JNI integration with the BSD-2-Clause-licensed, pinned Spout2 SDK.
#include <windows.h>
#include <cstdint>
#include <cstring>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <memory>
#include <mutex>
#include <string>
#include <thread>
#include <jni.h>
#include "Spout.h"

namespace {
constexpr int ABI = 1;
// Core OpenGL enumerants absent in the Windows OpenGL 1.1 header.
constexpr GLenum kDRAW_FRAMEBUFFER_BINDING=0x8CA6;
constexpr GLenum kREAD_FRAMEBUFFER_BINDING=0x8CAA;
constexpr GLenum kACTIVE_TEXTURE=0x84E0;
constexpr GLenum kRENDERBUFFER_BINDING=0x8CA7;
constexpr GLenum kFRAMEBUFFER_SRGB=0x8DB9;
constexpr GLenum kFRAMEBUFFER=0x8D40;
constexpr GLenum kRENDERBUFFER=0x8D41;
constexpr GLenum kFRAMEBUFFER_COMPLETE=0x8CD5;
constexpr unsigned long long stale_ms = 500;
constexpr const char* name = "OBS Privacy HUD - Minecraft";
static_assert(sizeof(jlong)==sizeof(void*) && sizeof(jint)==4,"Windows x64 JNI ABI required");
using BindFbo = void (APIENTRY*)(GLenum,GLuint);
using BindBuffer = void (APIENTRY*)(GLenum,GLuint);
using ActiveTexture = void (APIENTRY*)(GLenum);
using ClearBuffer = void (APIENTRY*)(GLenum,GLint,const GLfloat*);
using ColorMaskI = void (APIENTRY*)(GLuint,GLboolean,GLboolean,GLboolean,GLboolean);
using GetBooleanI = void (APIENTRY*)(GLenum,GLuint,GLboolean*);
using IsEnabledI = GLboolean (APIENTRY*)(GLenum,GLuint);
using ToggleI = void (APIENTRY*)(GLenum,GLuint);
template <class T> T extension(const char* n) {
    auto p=wglGetProcAddress(n); auto addr=reinterpret_cast<std::uintptr_t>(p);
    return addr<=3 || addr==static_cast<std::uintptr_t>(-1) ? nullptr : reinterpret_cast<T>(p);
}
struct GlState {
    BindFbo bind_fbo=extension<BindFbo>("glBindFramebuffer");
    BindBuffer bind_buffer=extension<BindBuffer>("glBindBuffer");
    ActiveTexture active_texture=extension<ActiveTexture>("glActiveTexture");
    ClearBuffer clear_buffer=extension<ClearBuffer>("glClearBufferfv");
    ColorMaskI color_mask=extension<ColorMaskI>("glColorMaski");
    GetBooleanI get_bool=extension<GetBooleanI>("glGetBooleani_v");
    IsEnabledI enabled=extension<IsEnabledI>("glIsEnabledi");
    ToggleI enable=extension<ToggleI>("glEnablei"), disable=extension<ToggleI>("glDisablei");
    GLint w=0,r=0,a=0,texture=0,texture0=0,pack=0,unpack=0,pa=0,ua=0,ra=0;
    GLint vp[4]{}, box[4]{};
    GLboolean scissor=GL_FALSE,srgb=GL_FALSE,mask[4]{};
    bool ok=false;
    GlState() {
        if (!bind_fbo || !bind_buffer || !active_texture || !clear_buffer ||
            !color_mask || !get_bool || !enabled || !enable || !disable) return;
        glGetIntegerv(kDRAW_FRAMEBUFFER_BINDING,&w);
        glGetIntegerv(kREAD_FRAMEBUFFER_BINDING,&r);
        glGetIntegerv(kACTIVE_TEXTURE,&a);
        glGetIntegerv(GL_TEXTURE_BINDING_2D,&texture);
        if (a!=GL_TEXTURE0) {
            active_texture(GL_TEXTURE0);
            glGetIntegerv(GL_TEXTURE_BINDING_2D,&texture0);
        } else texture0=texture;
        glGetIntegerv(GL_PIXEL_PACK_BUFFER_BINDING,&pack);
        glGetIntegerv(GL_PIXEL_UNPACK_BUFFER_BINDING,&unpack);
        glGetIntegerv(GL_PACK_ALIGNMENT,&pa);
        glGetIntegerv(GL_UNPACK_ALIGNMENT,&ua);
        glGetIntegerv(kRENDERBUFFER_BINDING,&ra);
        glGetIntegerv(GL_VIEWPORT,vp);
        glGetIntegerv(GL_SCISSOR_BOX,box);
        scissor=enabled(GL_SCISSOR_TEST,0);
        srgb=glIsEnabled(kFRAMEBUFFER_SRGB);
        get_bool(GL_COLOR_WRITEMASK,0,mask);
        // Isolate SDK work from host FBO draw/read attachment state.
        bind_fbo(kFRAMEBUFFER,0);
        bind_buffer(GL_PIXEL_PACK_BUFFER,0);
        bind_buffer(GL_PIXEL_UNPACK_BUFFER,0);
        disable(GL_SCISSOR_TEST,0);
        glDisable(kFRAMEBUFFER_SRGB);
        color_mask(0,GL_TRUE,GL_TRUE,GL_TRUE,GL_TRUE);
        ok=true;
    }
    ~GlState() {
        if (!ok) return;
        bind_fbo(GL_DRAW_FRAMEBUFFER,w);
        bind_fbo(GL_READ_FRAMEBUFFER,r);
        bind_buffer(GL_PIXEL_PACK_BUFFER,pack);
        bind_buffer(GL_PIXEL_UNPACK_BUFFER,unpack);
        glPixelStorei(GL_PACK_ALIGNMENT,pa);
        glPixelStorei(GL_UNPACK_ALIGNMENT,ua);
        active_texture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D,texture0);
        if (a!=GL_TEXTURE0) { active_texture(a); glBindTexture(GL_TEXTURE_2D,texture); }
        auto bind_rb=extension<BindFbo>("glBindRenderbuffer");
        if (bind_rb) bind_rb(kRENDERBUFFER,ra);
        glViewport(vp[0],vp[1],vp[2],vp[3]);
        glScissor(box[0],box[1],box[2],box[3]);
        if (scissor) enable(GL_SCISSOR_TEST,0); else disable(GL_SCISSOR_TEST,0);
        if (srgb) glEnable(kFRAMEBUFFER_SRGB); else glDisable(kFRAMEBUFFER_SRGB);
        color_mask(0,mask[0],mask[1],mask[2],mask[3]);
    }
};

class GpuSender final : public Spout {
    HGLRC context=wglGetCurrentContext();
    HANDLE access=nullptr;
    std::mutex lease_mutex;
    std::condition_variable lease_change;
    std::atomic<unsigned long long> last{0};
    std::atomic<bool> expired{false};
    bool stopping=false;
    bool registered=false;
    std::thread watchdog;

    bool clearLinked(GlState& gl) {
        if (!m_hInteropDevice || !m_hInteropObject || !m_fbo ||
            LockInteropObject(m_hInteropDevice,&m_hInteropObject)!=S_OK) return false;
        gl.bind_fbo(GL_DRAW_FRAMEBUFFER,m_fbo);
        glFramebufferTexture2DEXT(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,m_glTexture,0);
        glDrawBuffer(GL_COLOR_ATTACHMENT0);
        const bool complete=glCheckFramebufferStatusEXT(GL_DRAW_FRAMEBUFFER)==kFRAMEBUFFER_COMPLETE;
        if (complete) {
            const GLfloat black[4]={0.f,0.f,0.f,1.f};
            gl.clear_buffer(GL_COLOR,0,black);
        }
        glFramebufferTexture2DEXT(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,0,0);
        gl.bind_fbo(GL_DRAW_FRAMEBUFFER,0);
        return UnlockInteropObject(m_hInteropDevice,&m_hInteropObject)==S_OK && complete;
    }
    void unpublish() {
        if (registered) {
            // Metadata only. No GL call from the worker; receiver drops its cached texture.
            sendernames.ReleaseSenderName(m_SenderName);
            registered=false;
        }
    }
    void monitor() {
        std::unique_lock lock(lease_mutex);
        while (!stopping) {
            lease_change.wait_for(lock,std::chrono::milliseconds(35));
            if (stopping) break;
            const auto t=last.load(std::memory_order_acquire);
            if (t && GetTickCount64()-t>stale_ms) {
                expired.store(true,std::memory_order_release);
                unpublish();
                break;
            }
        }
    }
public:
    bool create(GlState& gl,unsigned w,unsigned h) {
        SetAutoShare(false);
        SetBufferMode(false);
        SetSenderName(name);
        SetSenderFormat(DXGI_FORMAT_R8G8B8A8_UNORM);
        if (!OpenSpout() || !m_bTextureShare || m_bCPUshare || !IsBLITavailable()) return false;
        if (!CreateInterop(w,h,DXGI_FORMAT_R8G8B8A8_UNORM,false)) return false;
        // Do not publish the handle until the GPU texture is opaque black.
        if (!clearLinked(gl)) return false;
        const std::string mutex_name=std::string(name)+"_SpoutAccessMutex";
        access=CreateMutexA(nullptr,FALSE,mutex_name.c_str());
        if (!access) return false;
        if (!sendernames.CreateSender(m_SenderName,w,h,m_dxShareHandle,DXGI_FORMAT_R8G8B8A8_UNORM)) return false;
        registered=true;
        m_bInitialized=true;
        m_bSender=true;
        if (std::strcmp(m_SenderName,name)!=0) { unpublish(); return false; }
        SetSenderID(m_SenderName,false,true);
        frame.EnableFrameCount(m_SenderName);
        last.store(GetTickCount64(),std::memory_order_release);
        watchdog=std::thread([this]{monitor();});
        return true;
    }
    int send(GLuint id,unsigned w,unsigned h,GlState &gl) {
        if (expired.load(std::memory_order_acquire)) return -2;
        if (!sameContext() || !gl.ok || !id || !glIsTexture(id) || w!=m_Width || h!=m_Height ||
            !m_bTextureShare || m_bCPUshare || !m_hInteropDevice || !m_hInteropObject || !access) return -1;
        // Match official Spout cross-process mutex protocol, but skip a frame
        // rather than block the Minecraft render thread for Spout's 67ms timeout.
        const DWORD result=WaitForSingleObject(access,0);
        if (result==WAIT_TIMEOUT) return 0;
        if (result!=WAIT_OBJECT_0) {
            if (result==WAIT_ABANDONED) ReleaseMutex(access);
            return -1;
        }
        bool copied=false;
        if (LockInteropObject(m_hInteropDevice,&m_hInteropObject)==S_OK) {
            const bool wrote=SetSharedTextureData(id,GL_TEXTURE_2D,w,h,true,0);
            copied=UnlockInteropObject(m_hInteropDevice,&m_hInteropObject)==S_OK && wrote;
            if (copied) frame.SetNewFrame();
        }
        ReleaseMutex(access);
        if (!copied) return -1;
        last.store(GetTickCount64(),std::memory_order_release);
        return expired.load(std::memory_order_acquire) ? -2 : 1;
    }
    bool sameContext() const { return context && wglGetCurrentContext()==context && wglGetCurrentDC()!=nullptr; }
    void end(GlState* gl) {
        {
            std::lock_guard lock(lease_mutex);
            stopping=true;
            expired.store(true,std::memory_order_release);
        }
        lease_change.notify_one();
        if (watchdog.joinable()) watchdog.join();
        if (gl && gl->ok && sameContext() && access && registered) {
            const auto status=WaitForSingleObject(access,0);
            if (status==WAIT_OBJECT_0 || status==WAIT_ABANDONED) {
                if (clearLinked(*gl)) frame.SetNewFrame();
                ReleaseMutex(access);
            }
        }
        unpublish();
        if (access) { CloseHandle(access); access=nullptr; }
        // Normal render-thread disposal completes both GL and D3D destruction.
        if (gl && gl->ok && sameContext()) {
            // Avoid a second global unregister after another instance could
            // claim the fixed name; the Spout destructor still cleans counters.
            m_bInitialized=false;
            ReleaseSender();
        }
    }
};

constexpr bool validDimensions(jint w,jint h) {
    return w>0 && h>0 && static_cast<long long>(w)*h<=8'400'000;
}
GpuSender* from(jlong id) { return reinterpret_cast<GpuSender*>(static_cast<std::uintptr_t>(id)); }
}

extern "C" __declspec(dllexport) jint JNICALL Java_local_obsprivacy_SpoutNative_nAbi(JNIEnv*,jclass) { return ABI; }

extern "C" __declspec(dllexport) jlong JNICALL Java_local_obsprivacy_SpoutNative_nOpen(JNIEnv*,jclass,jint w,jint h) {
    if (!validDimensions(w,h) || !wglGetCurrentContext() || !wglGetCurrentDC()) return -1;
    try {
        GlState gl;
        if (!gl.ok) return -2;
        auto ptr=std::make_unique<GpuSender>();
        try {
            if (ptr->create(gl,w,h)) return reinterpret_cast<std::uintptr_t>(ptr.release());
        } catch (...) {}
        ptr->end(&gl);
        return -3;
    } catch (...) { return -4; }
}

extern "C" __declspec(dllexport) jint JNICALL Java_local_obsprivacy_SpoutNative_nSend(
    JNIEnv*,jclass,jlong handle,jint t,jint w,jint h) {
    auto* p=from(handle);
    if (!p || !p->sameContext() || !validDimensions(w,h)) return -1;
    try { GlState state; return p->send(static_cast<GLuint>(t),w,h,state); }
    catch (...) { return -1; }
}

extern "C" __declspec(dllexport) void JNICALL Java_local_obsprivacy_SpoutNative_nClose(JNIEnv*,jclass,jlong handle) {
    auto* p=from(handle);
    if (!p) return;
    try {
        if (p->sameContext()) {
            GlState gl;
            if (gl.ok) { p->end(&gl); delete p; return; }
        }
        // Never issue GL calls on a different/lost WGL context. Unregister
        // immediately and let Windows release any abandoned driver handles.
        p->end(nullptr);
    } catch (...) {}
}
