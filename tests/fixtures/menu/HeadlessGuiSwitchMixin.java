package local.obsprivacy.testfixture;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fixture ONLY: run the unmodified production HEAD hook, then avoid native Minecraft window and user input. */
@Mixin(value=Gui.class, priority=500)
abstract class HeadlessGuiSwitchMixin {
    @Shadow private Screen screen;
    @Unique private Runnable fixture$extraTransition;

    @Inject(method="setScreen",at=@At("HEAD"),cancellable=true,order=2000)
    private void fixture$skipWindow(Screen next,CallbackInfo ci) {
        screen=next;
        Runnable extra=fixture$extraTransition;
        fixture$extraTransition=null;
        if (extra!=null) extra.run();
        ci.cancel();
    }
}
