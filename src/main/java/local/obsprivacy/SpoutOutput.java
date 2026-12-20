package local.obsprivacy;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.backend.opengl.GlTexture;

/** Render-thread-only bridge; no Java encoder, pixel array or downloadable source is used. */
public final class SpoutOutput implements AutoCloseable {
    private final SpoutPacing pace=new SpoutPacing();
    private long handle, revision;
    private int width,height;
    private boolean failed;
    private static final boolean SUPPORTED = SpoutNative.platformSupported(
        System.getProperty("os.name",""),System.getProperty("os.arch",""));
    enum State {
        IDLE("Spout2 等待进入世界"),
        STARTING("Spout2 等待首帧"),
        LIVE("Spout2 正在输出"),
        UNSUPPORTED("仅支持 Windows x64 / OpenGL"),
        CONFIG_ERROR("配置无效，输出已停用"),
        FAILED("输出失败，请检查显卡和 OpenGL");

        final String label;
        State(String label) { this.label = label; }
    }
    private static volatile State status = State.IDLE;

    static State state() {
        if (!SUPPORTED) return State.UNSUPPORTED;
        if (!Privacy.configurationReady()) return State.CONFIG_ERROR;
        return status;
    }
    public static String status() { return state().label; }
    public static String name() { return SpoutNative.NAME; }
    public static boolean supportsPlatform() { return SUPPORTED; }
    public void begin(boolean safeWorld,long epoch,int fps) {
        if (pace.begin(SUPPORTED && safeWorld,epoch,fps)) close();
        revision=epoch;
        if (SUPPORTED && !failed && handle == 0) status = safeWorld ? State.STARTING : State.IDLE;
    }
    public boolean reserve() { return !failed && pace.reserve(System.nanoTime()); }
    public void send(RenderTarget filtered) {
        if (failed || !pace.active()) return;
        if (revision!=Privacy.outputRevision()) { close(); return; }
        try {
            var source=filtered.getColorTexture();
            if (!(source instanceof GlTexture texture) || source.getFormat()!=GpuFormat.RGBA8_UNORM || texture.isClosed())
                throw new IllegalStateException("Spout2 requires a live RenderPearl OpenGL RGBA8 texture (not Vulkan)");
            SpoutNative.load();
            int w=filtered.width, h=filtered.height;
            if(width!=w||height!=h) close(); // Resize is a separate share handle.
            if(pace.waiting(System.nanoTime())) return;
            if(handle==0) {
                long nativeResult=SpoutNative.nOpen(w,h);
                if(nativeResult<=0) throw new IllegalStateException("Spout GPU-only GL/DX11 initialization failed ("+nativeResult+")");
                handle=nativeResult;width=w;height=h;
                Privacy.LOG.log(System.Logger.Level.INFO, "Spout2 GPU-only sender ready, "+w+"x"+h);
            }
            int result=SpoutNative.nSend(handle,texture.glId(),w,h);
            if(result==-2){close();return;} // Stale: next permitted frame starts a clean sender.
            if(result<0)throw new IllegalStateException("Spout GPU interop copy failed ("+result+")");
            // A busy receiver returns zero. Opening a handle alone does not publish a frame.
            if(result>0) status=State.LIVE;
        } catch(Exception|LinkageError ex) { fail(ex); }
    }
    public void fail(Throwable cause) {
        if(failed) return;
        failed=true;
        close();
        status=State.FAILED;
        Privacy.LOG.log(System.Logger.Level.WARNING,"Spout2 stopped; no unfiltered fallback was used.",cause);
    }
    @Override public void close() {
        if (!failed) status=State.IDLE;
        long old=handle;handle=0;width=height=0;
        if(old!=0) {
            try { SpoutNative.nClose(old); }
            catch (LinkageError | RuntimeException ex) { Privacy.LOG.log(System.Logger.Level.WARNING,"Spout2 cleanup failed",ex); }
            finally { pace.retired(System.nanoTime()); }
        }
    }
}
