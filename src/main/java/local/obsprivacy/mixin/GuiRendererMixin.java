package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.*;
import java.util.function.Supplier;
import local.obsprivacy.Privacy;
import local.obsprivacy.HudOrigin;
import local.obsprivacy.MenuVisibility;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import local.obsprivacy.CaptureMode;
import local.obsprivacy.ContainerVisibility;
import local.obsprivacy.CaptureBudget;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.Minecraft;
import local.obsprivacy.SpoutOutput;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiProfilerChartRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Shadow @Final private List<Object> draws;
    @Shadow private StagedVertexBuffer.Draw previousDraw;
    @Shadow private int firstDrawIndexAfterBlur;
    @Unique private final Set<Object> obsprivacy$privateDraws = Collections.newSetFromMap(new IdentityHashMap<>());
    @Unique private final Set<Object> obsprivacy$approvedDraws = Collections.newSetFromMap(new IdentityHashMap<>());
    @Unique private boolean obsprivacy$privateMenu, obsprivacy$whitelistOnly, obsprivacy$batchApproved;
    @Unique private RenderTarget obsprivacy$clean, obsprivacy$small;
    @Unique private SpoutOutput obsprivacy$spout;
    @Unique private boolean obsprivacy$scheduled, obsprivacy$filtering, obsprivacy$batchPrivate, obsprivacy$captured;

    @Unique private boolean obsprivacy$inventory, obsprivacy$mirrored, obsprivacy$showModHud;
    @Unique private ClientLevel obsprivacy$level;
    @Unique private Screen obsprivacy$menu, obsprivacy$lastMenu;
    @Unique private long obsprivacy$menuEpoch;

    @WrapMethod(method="render")
    private void obsprivacy$render(Operation<Void> original) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != obsprivacy$level) {
            obsprivacy$level = mc.level;
            MenuVisibility.forgetConfiguration();
            Privacy.revokeOutput();
        }
        var options = Privacy.settings;
        Screen screen = mc.gui.screen();
        // Extracted state wins if a mod closes/changes the screen between extraction and drawing.
        Object extracted = HudOrigin.screen();
        boolean allowedScreen = screen != null && screen == extracted && ContainerVisibility.isAllowed(
            screen.getClass(),options.showInventory,options.showContainers);
        boolean hasScreen = screen != null || extracted != null, hasOverlay = mc.gui.overlay() != null || HudOrigin.hasOverlay();
        boolean allowedMenu = options.showMenus && screen != null
            && MenuVisibility.allowedAt(options,screen,extracted,HudOrigin.extractedMenuTicket());
        CaptureMode mode = CaptureMode.chooseWithMenus(mc.level != null && mc.gameRenderer.gameRenderState().shouldRenderLevel,
            hasScreen, hasOverlay, allowedScreen, allowedMenu, options.allHud);
        obsprivacy$menu = mode == CaptureMode.MENU ? screen : null;
        if (obsprivacy$lastMenu != null && obsprivacy$lastMenu != obsprivacy$menu
                && obsprivacy$menuEpoch == Privacy.outputRevision()) Privacy.revokeOutput();
        obsprivacy$lastMenu = obsprivacy$menu;
        obsprivacy$menuEpoch = Privacy.outputRevision();
        obsprivacy$privateMenu = mode == CaptureMode.WORLD && hasScreen && !hasOverlay && !options.allHud;
        obsprivacy$inventory = mode == CaptureMode.INVENTORY;
        obsprivacy$showModHud = options.showModHud;
        boolean canCapture = Privacy.collectHud() && mode != CaptureMode.OFF;
        if (canCapture && obsprivacy$spout==null) obsprivacy$spout=new SpoutOutput();
        if (obsprivacy$spout!=null) obsprivacy$spout.begin(canCapture,Privacy.outputRevision(),options.captureFps());
        obsprivacy$mirrored = false;
        obsprivacy$scheduled = canCapture && obsprivacy$spout.reserve();
        obsprivacy$captured = false;
        obsprivacy$batchPrivate = obsprivacy$batchApproved = false;
        obsprivacy$privateDraws.clear();
        obsprivacy$approvedDraws.clear();
        try {
            // This hook runs after world rendering, before any GUI draws or menu blur.
            // Always seed the mirror before even prepare() (panorama/PIP/blur may touch main).
            // Menu/HUD draws only replay onto this fresh world; raw GUI is never a fallback.
            if (obsprivacy$scheduled) {
                try {
                    RenderTarget main = mc.gameRenderer.mainRenderTarget();
                    // Spout never uses the game's surface as an output source.
                    obsprivacy$copy(main);
                    if (mode == CaptureMode.WORLD && !obsprivacy$privateMenu) {
                        obsprivacy$capture();
                        obsprivacy$scheduled = false;
                    }
                } catch (RuntimeException e) { obsprivacy$scheduled=false; obsprivacy$spout.fail(e); }
            }
            original.call();
            // F1/empty GUI takes no executeDrawRange path. Still deliver this frame's world.
            if (obsprivacy$scheduled && !obsprivacy$captured && !obsprivacy$mirrored) {
                try { obsprivacy$capture(); }
                catch (RuntimeException e) { obsprivacy$spout.fail(e); }
            }
        } finally {
            obsprivacy$scheduled = false;
            obsprivacy$privateDraws.clear();
            obsprivacy$approvedDraws.clear();
            HudOrigin.end();
            Privacy.clearTags();
        }
    }

    @WrapMethod(method="lambda$prepareText$0")
    private void obsprivacy$glyphs(GuiTextRenderState state, Operation<Void> original) {
        HudOrigin.within(HudOrigin.origin(state), () ->
            Privacy.scoped(obsprivacy$scheduled && Privacy.marked(state), () -> original.call(state)));
    }

    @WrapMethod(method="submitBlitFromItemAtlas")
    private void obsprivacy$itemGlyph(GuiItemRenderState state, GuiItemAtlas.SlotView slot, Operation<Void> original) {
        HudOrigin.within(HudOrigin.origin(state), () ->
            Privacy.scoped(obsprivacy$scheduled && Privacy.marked(state), () -> original.call(state,slot)));
    }

    @WrapMethod(method="preparePictureInPictureState")
    private void obsprivacy$pipBlit(PictureInPictureRenderState state, int scale, Operation<Void> original) {
        var kind=state.getClass();
        var origin=kind == GuiEntityRenderState.class || kind == GuiProfilerChartRenderState.class
            ? HudOrigin.origin(state) : HudOrigin.Origin.UNKNOWN;
        HudOrigin.within(origin, () ->
            Privacy.scoped(obsprivacy$scheduled && Privacy.marked(state), () -> original.call(state,scale)));
    }

    @WrapMethod(method="lambda$prepareItemElements$1")
    private void obsprivacy$oversizedItem(int scale, GuiItemRenderState state, Operation<Void> original) {
        HudOrigin.within(HudOrigin.origin(state), () ->
            Privacy.scoped(obsprivacy$scheduled && Privacy.marked(state), () -> original.call(scale,state)));
    }

    @Inject(method="addElementToMesh", at=@At("HEAD"))
    private void obsprivacy$startBatch(GuiElementRenderState state, CallbackInfo ci) {
        if (!obsprivacy$scheduled) return;
        var origin = HudOrigin.origin(state);
        boolean privateState = Privacy.marked(state)
            || (obsprivacy$menu != null ? !HudOrigin.eligibleMenu(origin)
                : !HudOrigin.eligible(origin,obsprivacy$showModHud,obsprivacy$inventory));
        boolean approvedState = !privateState && origin == HudOrigin.Origin.GAMEPLAY;
        // Unknown blur is only known after batching. Keep approved draws separate
        // even on normal gameplay frames so that fallback never drops/exposes a mixed batch.
        if (privateState != obsprivacy$batchPrivate || approvedState != obsprivacy$batchApproved) {
            previousDraw = null;
            obsprivacy$batchPrivate = privateState;
            obsprivacy$batchApproved = approvedState;
        }
    }

    @WrapOperation(method="addElementToMesh", at=@At(value="INVOKE",target="Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean obsprivacy$rememberBatch(List<?> list, Object draw, Operation<Boolean> original) {
        boolean result=original.call(list,draw);
        if (list == draws) {
            if (obsprivacy$batchPrivate) obsprivacy$privateDraws.add(draw);
            else if (obsprivacy$batchApproved) obsprivacy$approvedDraws.add(draw);
        }
        return result;
    }

    @WrapOperation(method="draw", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"), require=2)
    private void obsprivacy$mirror(GuiRenderer self, Supplier<String> label, RenderTarget main, GpuBufferSlice uniforms, int start, int end, Operation<Void> original) {
        if (obsprivacy$scheduled && !obsprivacy$captured) {
            boolean blurred = firstDrawIndexAfterBlur < draws.size();
            // Both private screens and unclassified third-party blur keep only known
            // gameplay draws. Work from the clean world copy; never replay the actual blur.
            obsprivacy$whitelistOnly = obsprivacy$privateMenu || (blurred && !obsprivacy$inventory && obsprivacy$menu==null);
            try {
                if (!obsprivacy$mirrored) {
                    if (start != 0) throw new IllegalStateException("Unexpected GUI drawing order");
                    obsprivacy$mirrored = true;
                }
                if (blurred && start == firstDrawIndexAfterBlur) {
                    RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(obsprivacy$clean.getDepthTexture(), 0);
                }
                obsprivacy$filtering = true;
                try { original.call(self, label, obsprivacy$clean, uniforms, start, end); }
                finally { obsprivacy$filtering = false; }
                if (end == draws.size()) obsprivacy$capture();
            } catch (RuntimeException e) {
                obsprivacy$spout.fail(e);
                obsprivacy$scheduled = false;
            } finally {
                obsprivacy$whitelistOnly = false;
            }
        }
        original.call(self,label,main,uniforms,start,end);
    }

    @Inject(method="executeDraw", at=@At("HEAD"), cancellable=true)
    private void obsprivacy$skip(@Coerce Object draw, RenderPass pass, CallbackInfo ci) {
        if (obsprivacy$filtering && !HudOrigin.visible(obsprivacy$privateDraws.contains(draw),
            obsprivacy$approvedDraws.contains(draw), obsprivacy$whitelistOnly)) ci.cancel();
    }
    @Unique private void obsprivacy$copy(RenderTarget main) {
        if (main.width <= 0 || main.height <= 0 || (long)main.width*main.height>8_400_000L)
            throw new IllegalStateException("Unsupported framebuffer size");
        if (obsprivacy$clean == null)
            obsprivacy$clean = new TextureTarget("OBS clean frame", main.width, main.height, main.getColorTexture().getFormat(), main.getDepthTexture().getFormat());
        else if (obsprivacy$clean.width != main.width || obsprivacy$clean.height != main.height)
            obsprivacy$clean.resize(main.width,main.height);
        obsprivacy$clean.copyColorFrom(main);
        // GameRenderer just cleared main depth before entering GUI; there is no
        // world depth to retain. Use the same clear instead of copying the surface.
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(obsprivacy$clean.getDepthTexture(),0);
    }
    @Unique private void obsprivacy$capture() {
        if (obsprivacy$menu != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != obsprivacy$level || mc.gui.overlay() != null || HudOrigin.hasOverlay()
                    || mc.gui.screen() != obsprivacy$menu
                    || !MenuVisibility.allowedAt(Privacy.settings,mc.gui.screen(),HudOrigin.screen(),HudOrigin.extractedMenuTicket())) {
                if (obsprivacy$menuEpoch == Privacy.outputRevision()) Privacy.revokeOutput();
                obsprivacy$spout.close();
                obsprivacy$captured = true;
                return;
            }
        }
        // The only send input is the private copy or a downscale of that same copy.
        RenderTarget source = obsprivacy$clean;
        var size = CaptureBudget.size(Privacy.settings.captureResolution(),source.width,source.height);
        RenderTarget output = source;
        if (size.width() != source.width || size.height() != source.height) {
            if (obsprivacy$small == null)
                obsprivacy$small = new TextureTarget("OBS scaled frame", size.width(), size.height(), source.getColorTexture().getFormat(), null);
            else if (obsprivacy$small.width != size.width() || obsprivacy$small.height != size.height())
                obsprivacy$small.resize(size.width(),size.height());
            // Vanilla Tracy capture uses the same fullscreen blit and sampler.
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "OBS downscale", obsprivacy$small.getColorTextureView(), Optional.empty())) {
                RenderSystem.bindDefaultUniforms(pass);
                pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT));
                pass.setUniform("InSampler",source.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                pass.draw(3,1,0,0);
            }
            output=obsprivacy$small;
        }
        obsprivacy$spout.send(output);
        obsprivacy$captured = true;
    }
    @Inject(method="close", at=@At("HEAD"))
    private void obsprivacy$close(CallbackInfo ci) {
        Privacy.revokeOutput();
        obsprivacy$level = null;
        obsprivacy$menu = obsprivacy$lastMenu = null;
        MenuVisibility.forgetConfiguration();
        if (obsprivacy$spout!=null) { obsprivacy$spout.close(); obsprivacy$spout=null; }
        if (obsprivacy$clean!=null) { obsprivacy$clean.destroyBuffers(); obsprivacy$clean=null; }
        if (obsprivacy$small!=null) { obsprivacy$small.destroyBuffers(); obsprivacy$small=null; }
    }
}
