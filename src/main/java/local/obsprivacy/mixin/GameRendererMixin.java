package local.obsprivacy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import local.obsprivacy.WorldFrame;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** 26.2 has no persistent shouldRenderLevel flag; observe this actual frame's selected render calls. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Unique private boolean obsprivacy$worldDrawn;

    @WrapMethod(method="render")
    private void obsprivacy$frame(DeltaTracker delta, boolean renderLevel, Operation<Void> original) {
        boolean previous = obsprivacy$worldDrawn;
        obsprivacy$worldDrawn = false;
        try { original.call(delta,renderLevel); }
        finally { obsprivacy$worldDrawn = previous; }
    }

    @WrapOperation(method="render", at=@At(value="INVOKE", target=
        "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void obsprivacy$world(GameRenderer receiver, DeltaTracker delta, Operation<Void> original) {
        original.call(receiver,delta);
        obsprivacy$worldDrawn = true;
    }

    @WrapOperation(method="render", at=@At(value="INVOKE", target=
        "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void obsprivacy$worldGui(GuiRenderer receiver, Operation<Void> original) {
        WorldFrame.within(receiver, obsprivacy$worldDrawn, () -> original.call(receiver));
    }
}
