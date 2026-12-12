package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import local.obsprivacy.HudOrigin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Screen.class)
abstract class MenuScreenIsolationMixin {
    @WrapMethod(method="extractRenderStateWithTooltipAndSubtitles")
    private void obsprivacy$isolateOtherScreen(GuiGraphicsExtractor g,int x,int y,float delta,Operation<Void> original) {
        HudOrigin.isolateNestedScreen(this,() -> original.call(g,x,y,delta));
    }
}
