package local.obsprivacy.mixin;

import local.obsprivacy.Privacy;
import local.obsprivacy.HudOrigin;
import net.minecraft.client.renderer.state.gui.*;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
abstract class GuiStateMixin {
    @Inject(method={"addGuiElement", "addGlyphToCurrentLayer"}, at=@At("HEAD"))
    private void obsprivacy$element(GuiElementRenderState state, CallbackInfo ci) { Privacy.mark(state); HudOrigin.record(state); }
    @Inject(method="addItem", at=@At("HEAD"))
    private void obsprivacy$item(GuiItemRenderState state, CallbackInfo ci) { Privacy.mark(state); HudOrigin.record(state); }
    @Inject(method="addText", at=@At("HEAD"))
    private void obsprivacy$text(GuiTextRenderState state, CallbackInfo ci) { Privacy.mark(state); HudOrigin.record(state); }
    @Inject(method="addBlitToCurrentLayer", at=@At("HEAD"))
    private void obsprivacy$blit(BlitRenderState state, CallbackInfo ci) { Privacy.mark(state); HudOrigin.record(state); }
    @Inject(method="addPicturesInPictureState", at=@At("HEAD"))
    private void obsprivacy$pip(PictureInPictureRenderState state, CallbackInfo ci) {
        Privacy.mark(state); HudOrigin.record(state);
    }
}
