package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import local.obsprivacy.HudOrigin;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Fabric screen addons do not inherit the explicit vanilla container permission. */
@Pseudo
@Mixin(targets="net.fabricmc.fabric.impl.client.screen.ScreenEventFactory",remap=false)
abstract class FabricScreenCallbackMixin {
    @WrapMethod(method="lambda$createBeforeExtractEvent$1", require=0)
    private static void obsprivacy$beforeExtract(ScreenEvents.BeforeExtract[] callbacks, Screen s,
            GuiGraphicsExtractor g, int x, int y, float delta, Operation<Void> original) {
        HudOrigin.untrusted(() -> original.call(callbacks,s,g,x,y,delta));
    }

    @WrapMethod(method="lambda$createAfterExtractEvent$1", require=0)
    private static void obsprivacy$afterExtract(ScreenEvents.AfterExtract[] callbacks, Screen s,
            GuiGraphicsExtractor g, int x, int y, float delta, Operation<Void> original) {
        HudOrigin.untrusted(() -> original.call(callbacks,s,g,x,y,delta));
    }

    @WrapMethod(method="lambda$createAfterBackgroundEvent$1", require=0)
    private static void obsprivacy$afterBackground(ScreenEvents.AfterBackground[] callbacks, Screen s,
            GuiGraphicsExtractor g, int x, int y, float delta, Operation<Void> original) {
        HudOrigin.untrusted(() -> original.call(callbacks,s,g,x,y,delta));
    }

    @WrapMethod(method="lambda$createAfterForegroundEvent$1", require=0)
    private static void obsprivacy$afterForeground(ScreenEvents.AfterForeground[] callbacks, Screen s,
            GuiGraphicsExtractor g, int x, int y, float delta, Operation<Void> original) {
        HudOrigin.untrusted(() -> original.call(callbacks,s,g,x,y,delta));
    }
}
