"""Check bytecode contract against Mojang's exact 26.2 client. Not a Mixin runtime test."""
import subprocess,sys,re,hashlib,json,pathlib
root=pathlib.Path(__file__).resolve().parents[1]
client=pathlib.Path(sys.argv[1]).resolve(); javap=sys.argv[2] if len(sys.argv)>2 else 'javap'
expected='2dc72797acbc1b63fc16a11c4ac393605f453754'
assert hashlib.sha1(client.read_bytes()).hexdigest()==expected,'Unexpected Minecraft client bytes'
checks=0

def dump(cls,code=False):
    return subprocess.check_output([javap,'-classpath',str(client),'-p','-s']+(['-c'] if code else [])+[cls],text=True)

def method(text,name,desc):
    global checks
    # javap prints declarations followed by descriptor lines, including private lambdas.
    assert re.search(r'\b'+re.escape(name)+r'\([^\n]*\);\n\s+descriptor: '+re.escape(desc)+r'\n',text),name+desc
    checks+=1
hud=dump('net.minecraft.client.gui.Hud',True)
pair='(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V'
for name in ['extractChat','extractTabList']: method(hud,name,pair)
method(hud,'displayScoreboardSidebar','(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V')
method(hud,'extractDebugOverlay','(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V')
sidebar=hud.split('private void displayScoreboardSidebar(',1)[1].split('    Exception table:',1)[0]
sidebar=re.split(r'^  (?:public|private|protected|static) ', sidebar,maxsplit=1,flags=re.M)[0]
calls={
 'GuiGraphicsExtractor.fill:(IIIII)V':2,
 'GuiGraphicsExtractor.text:(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V':3
}
for target,count in calls.items():
    assert sidebar.count(target)==count, target
    checks+=1
extraction=hud.split('public void extractRenderState(',1)[1].split('private void extractBossOverlay(',1)[0]
assert extraction.index('Method extractHotbarAndDecorations:') < extraction.index('Method extractScoreboardSidebar:')
checks+=1
state=dump('net.minecraft.client.renderer.state.gui.GuiRenderState')
for name in ['addGuiElement','addGlyphToCurrentLayer']:
    method(state,name,'(Lnet/minecraft/client/renderer/state/gui/GuiElementRenderState;)V')
method(state,'addText','(Lnet/minecraft/client/renderer/state/gui/GuiTextRenderState;)V')
method(state,'addBlitToCurrentLayer','(Lnet/minecraft/client/renderer/state/gui/BlitRenderState;)V')
gui=dump('net.minecraft.client.gui.render.GuiRenderer',True)
for name in ['render','close']: method(gui,name,'()V')
method(gui,'lambda$prepareText$0','(Lnet/minecraft/client/renderer/state/gui/GuiTextRenderState;)V')
method(gui,'addElementToMesh','(Lnet/minecraft/client/renderer/state/gui/GuiElementRenderState;)V')
method(gui,'executeDraw','(Lnet/minecraft/client/gui/render/GuiRenderer$Draw;Lcom/mojang/blaze3d/systems/RenderPass;)V')
method(gui,'executeDrawRange','(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;II)V')
call='// Method executeDrawRange:(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;II)V'
assert gui.count(call)==2;checks+=1
mesh=gui.split('private void addElementToMesh(',1)[1].split('private void prepareText',1)[0]
assert mesh.count('// InterfaceMethod java/util/List.add:(Ljava/lang/Object;)Z')==1;checks+=1
for field,desc in [('draws','Ljava/util/List;'),('previousDraw','Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;'),('firstDrawIndexAfterBlur','I')]:
    assert re.search(re.escape(field)+r';\n\s+descriptor: '+re.escape(desc),gui),field
    checks+=1
pause=dump('net.minecraft.client.gui.screens.PauseScreen')
method(pause,'init','()V')
assert re.search(r'showPauseMenu;\n\s+descriptor: Z',pause)
checks+=1
method(dump('net.minecraft.client.gui.Gui'),'setScreen','(Lnet/minecraft/client/gui/screens/Screen;)V')
game=dump('net.minecraft.client.renderer.GameRenderer',True)
method(game,'render','(Lnet/minecraft/client/DeltaTracker;Z)V')
method(game,'renderLevel','(Lnet/minecraft/client/DeltaTracker;)V')
render=game.split('public void render(net.minecraft.client.DeltaTracker, boolean);',1)[1].split('private void tryTakeScreenshotIfNeeded();',1)[0]
world='Method renderLevel:(Lnet/minecraft/client/DeltaTracker;)V'
gui_call='Method net/minecraft/client/gui/render/GuiRenderer.render:()V'
assert render.count(world)==render.count(gui_call)==1
assert render.index('Method net/minecraft/client/Minecraft.isGameLoadFinished:()Z') < render.index(world) < render.index(gui_call)
checks+=2
for name in ('extractCrosshair','extractHotbarAndDecorations','extractEffects','extractBossOverlay',
             'extractCameraOverlays','extractSleepOverlay','extractDemoOverlay','extractOverlayMessage',
             'extractTitle','extractSavingIndicator'):
    method(hud,name,pair)
method(hud,'extractDeferredSubtitles','()V')
method(hud,'extractSubtitleOverlay','(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V')
method(state,'addPicturesInPictureState','(Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;)V')
method(gui,'preparePictureInPictureState','(Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;I)V')
method(gui,'lambda$prepareItemElements$1','(ILnet/minecraft/client/renderer/state/gui/GuiItemRenderState;)V')
method(state,'addItem','(Lnet/minecraft/client/renderer/state/gui/GuiItemRenderState;)V')
method(gui,'submitBlitFromItemAtlas','(Lnet/minecraft/client/renderer/state/gui/GuiItemRenderState;Lnet/minecraft/client/gui/render/GuiItemAtlas$SlotView;)V')
actual=dump('net.minecraft.client.gui.Gui',True)
extract=actual.split('public void extractRenderState(',1)[1].split('public net.minecraft.client.gui.screens.Screen screen()',1)[0]
method(actual,'extractRenderState','(Lnet/minecraft/client/DeltaTracker;ZZ)V')
method(actual,'overlay','()Lnet/minecraft/client/gui/screens/Overlay;')
for marker in ['Method net/minecraft/client/gui/screens/Screen.extractRenderStateWithTooltipAndSubtitles:', 'Method net/minecraft/client/gui/screens/Overlay.extractRenderState:']:
    assert extract.count(marker)==1 and extract.index('Method net/minecraft/client/gui/Hud.extractRenderState:')<extract.index(marker)
    checks+=1
draw=gui.split('private void draw();',1)[1].split('private void executeDrawRange(',1)[0]
assert draw.index('InterfaceMethod java/util/List.isEmpty:()Z') < draw.index('return') < draw.index('Method executeDrawRange:')
checks+=1
tracy=dump('com.mojang.blaze3d.TracyFrameCapture',True)
assert 'Field net/minecraft/client/renderer/RenderPipelines.TRACY_BLIT:' in tracy
assert 'Field com/mojang/blaze3d/textures/FilterMode.LINEAR:' in tracy
checks+=2
target=dump('com.mojang.blaze3d.pipeline.MainTarget',True)
assert 'Field com/mojang/blaze3d/GpuFormat.RGBA8_UNORM:' in target
checks+=1
depth='Method com/mojang/blaze3d/systems/CommandEncoder.clearDepthTexture:'
assert render.index(world) < render.index(depth) < render.index(gui_call)
assert 'dconst_0' in render[:render.index(depth)].splitlines()[-2]
assert 'Method com/mojang/blaze3d/systems/RenderPass.bindTexture:' in tracy
checks+=3
encoder=dump('com.mojang.blaze3d.systems.CommandEncoder', True)
method(encoder,'copyTextureToTexture','(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/textures/GpuTexture;IIIIIII)V')
assert 'Method com/mojang/blaze3d/systems/CommandEncoderBackend.copyTextureToTexture:' in encoder
checks+=1
gl=dump('com.mojang.blaze3d.opengl.GlTexture')
method(gl,'glId','()I')
method(gl,'isClosed','()Z')
mixin=(root/'src/main/java/local/obsprivacy/mixin/GuiRendererMixin.java').read_text()
assert 'RenderTarget source = obsprivacy$clean;' in mixin and 'private void obsprivacy$capture()' in mixin
assert mixin.count('obsprivacy$spout.send(') == 1 and 'obsprivacy$spout.send(output);' in mixin
assert 'obsprivacy$copy(main);' in mixin and 'main.getColorTexture(),obsprivacy$clean.getColorTexture(),0,0,0,0,0,main.width,main.height' in mixin
assert 'WorldFrame.claim(this)' in mixin and 'mc.level != null && worldDrawn' in mixin
proof=(root/'src/main/java/local/obsprivacy/mixin/GameRendererMixin.java').read_text()
assert proof.index('original.call(receiver,delta);') < proof.index('obsprivacy$worldDrawn = true;')
assert 'WorldFrame.within(receiver, obsprivacy$worldDrawn' in proof
assert 'obsprivacy$spout.begin(canCapture,Privacy.outputRevision()' in mixin
assert '!HudOrigin.eligible(origin,obsprivacy$showModHud,obsprivacy$inventory)' in mixin
assert 'mode == CaptureMode.WORLD && !obsprivacy$privateMenu' in mixin and 'original.call();' in mixin
checks+=9
print(f'PASS: {checks} bytecode-contract checks against Minecraft 26.2 SHA-1 {expected}.')
print('This does NOT launch Mixin, Minecraft rendering, Hypixel, or OBS.')
