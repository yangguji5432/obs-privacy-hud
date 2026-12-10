package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import local.obsprivacy.Privacy;
import local.obsprivacy.HudOrigin;
import local.obsprivacy.HudOrigin.Origin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Hud.class)
abstract class HudMixin {
    @WrapMethod(method={"extractCrosshair","extractHotbarAndDecorations","extractEffects","extractBossOverlay"})
    private void obsprivacy$gameplay(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> original) {
        HudOrigin.within(true, () -> original.call(g,dt));
    }

    @WrapMethod(method={"extractCameraOverlays","extractSleepOverlay","extractDemoOverlay",
        "extractOverlayMessage","extractTitle","extractSavingIndicator"})
    private void obsprivacy$vanilla(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, () -> original.call(g,dt));
    }

    @WrapMethod(method="extractSubtitleOverlay")
    private void obsprivacy$subtitles(GuiGraphicsExtractor g, boolean deferred, Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, () -> original.call(g,deferred));
    }

    @WrapMethod(method="extractDeferredSubtitles")
    private void obsprivacy$deferredSubtitles(Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, original::call);
    }

    @WrapMethod(method="extractChat")
    private void obsprivacy$chat(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, () -> Privacy.scoped(Privacy.settings.chat, () -> original.call(g,dt)));
    }
    // Scope the two draws that fill the board and the three calls that submit its text.
    // Do not classify unrelated hotbar/health submissions a mod may add to the method.
    @WrapOperation(method="displayScoreboardSidebar",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), require=2)
    private void obsprivacy$scoreboardBackground(GuiGraphicsExtractor g, int left, int top,
        int right, int bottom, int argb, Operation<Void> original) {
        HudOrigin.scoreboard(Privacy.settings.scoreboard, () -> original.call(g,left,top,right,bottom,argb));
    }

    @WrapOperation(method="displayScoreboardSidebar",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"), require=3)
    private void obsprivacy$scoreboardText(GuiGraphicsExtractor g, Font font, Component text, int x,
        int y, int color, boolean shadow, Operation<Void> original) {
        HudOrigin.scoreboard(Privacy.settings.scoreboard, () -> original.call(g,font,text,x,y,color,shadow));
    }
    @WrapMethod(method="extractTabList")
    private void obsprivacy$tab(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, () -> Privacy.scoped(Privacy.settings.tab, () -> original.call(g,dt)));
    }
    @WrapMethod(method="extractDebugOverlay")
    private void obsprivacy$debug(GuiGraphicsExtractor g, Operation<Void> original) {
        HudOrigin.within(Origin.VANILLA, () -> Privacy.scoped(Privacy.settings.debugText, () -> original.call(g)));
    }
}
