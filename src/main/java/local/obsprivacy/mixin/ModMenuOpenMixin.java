package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.terraformersmc.modmenu.gui.ModsScreen;
import local.obsprivacy.MenuVisibility;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="com.terraformersmc.modmenu.gui.ModsScreen",remap=false)
abstract class ModMenuOpenMixin {
    @WrapOperation(method="safelyOpenConfigScreen(Ljava/lang/String;)V",require=0, at=@At(value="INVOKE",
        target="Lcom/terraformersmc/modmenu/ModMenu;getConfigScreen(Ljava/lang/String;Lnet/minecraft/client/gui/screens/Screen;)Lnet/minecraft/client/gui/screens/Screen;"))
    private Screen obsprivacy$factory(String id, Screen parent, Operation<Screen> original,
            @Share("obsprivacyResult") LocalRef<Screen> result) {
        Screen screen = original.call(id,parent);
        result.set(screen);
        return screen;
    }

    @WrapOperation(method="safelyOpenConfigScreen(Ljava/lang/String;)V",require=0, at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void obsprivacy$openConfig(Gui gui, Screen candidate, Operation<Void> original,
            @Share("obsprivacyResult") LocalRef<Screen> result) {
        boolean exact = this.getClass() == (Class<?>)ModsScreen.class && gui.screen() == (Object)this
            && candidate != null && !(candidate instanceof ModsScreen) && result.get() == candidate;
        long ticket = MenuVisibility.ticket();
        original.call(gui,candidate);
        if (exact) MenuVisibility.finish(ticket,candidate,gui.screen());
    }
}
