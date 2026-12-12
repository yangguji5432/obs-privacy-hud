package local.obsprivacy.mixin;

import local.obsprivacy.HudOrigin;
import local.obsprivacy.MenuVisibility;
import local.obsprivacy.ContainerVisibility;
import local.obsprivacy.Privacy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiOriginMixin {
    @Shadow public abstract Screen screen();
    @Shadow public abstract Overlay overlay();
    @Inject(method="extractRenderState",at=@At("HEAD"))
    private void obsprivacy$begin(DeltaTracker delta,boolean world,boolean ready,CallbackInfo ci) {
        // Track provenance before any GUI draws. World-only output never replays GUI.
        HudOrigin.begin(world && Privacy.collectHud() && !Privacy.settings.allHud);
    }
    @Inject(method="setScreen",at=@At("HEAD"))
    private void obsprivacy$screenChange(Screen next,CallbackInfo ci) {
        MenuVisibility.changing(screen());
    }
    @WrapOperation(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void obsprivacy$screen(Screen actual, GuiGraphicsExtractor graphics, int x,int y,float delta, Operation<Void> draw) {
        HudOrigin.screen(actual);
        var options = Privacy.settings;
        var origin = ContainerVisibility.isAllowed(actual.getClass(),options.showInventory,options.showContainers)
            ? HudOrigin.Origin.SCREEN : HudOrigin.Origin.BLOCKED;
        Runnable drawScreen = () -> draw.call(actual, graphics, x,y,delta);
        long ticket = MenuVisibility.ticket();
        if (MenuVisibility.allowedAt(options,screen(),actual,ticket)) HudOrigin.menu(actual,ticket,drawScreen);
        else HudOrigin.within(origin,drawScreen);
    }
    @WrapOperation(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Overlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void obsprivacy$overlay(Overlay actual, GuiGraphicsExtractor graphics, int x,int y,float delta, Operation<Void> draw) {
        HudOrigin.overlay();
        HudOrigin.untrusted(() -> draw.call(actual, graphics, x,y,delta));
    }
}
