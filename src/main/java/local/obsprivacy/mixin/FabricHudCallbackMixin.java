package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import local.obsprivacy.HudOrigin;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Optional Fabric API bridge. Identity distinguishes its actual vanilla delegate from mods. */
@Pseudo
@Mixin(targets="net.fabricmc.fabric.impl.client.rendering.hud.HudElementRegistryImpl$RootLayer",remap=false)
abstract class FabricHudCallbackMixin {
    @WrapOperation(method="extractRenderState", at=@At(value="INVOKE", target=
        "Lnet/fabricmc/fabric/api/client/rendering/v1/hud/HudElement;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"),
        require=0)
    private void obsprivacy$fabricHud(HudElement callback, GuiGraphicsExtractor g, DeltaTracker dt,
                                    Operation<Void> original, @Local(argsOnly=true) HudElement vanilla) {
        if (callback == vanilla) original.call(callback,g,dt);
        else HudOrigin.untrusted(() -> original.call(callback,g,dt));
    }
}
