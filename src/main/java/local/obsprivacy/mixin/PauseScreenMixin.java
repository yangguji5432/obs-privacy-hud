package local.obsprivacy.mixin;

import local.obsprivacy.ObsSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
    @Shadow @Final private boolean showPauseMenu;
    protected PauseScreenMixin(Component title) { super(title); }
    @Inject(method="init", at=@At("TAIL"))
    private void obsprivacy$options(CallbackInfo ci) {
        if (showPauseMenu) addRenderableWidget(Button.builder(Component.literal("OBS 设置"),
            b -> Minecraft.getInstance().gui.setScreen(new ObsSettingsScreen(this)))
            .bounds(5, height - 25, 76, 20).build());
    }
}
