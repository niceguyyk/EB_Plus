package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class CarriedRenderBoundsMixin {

    @Inject(method = "shouldRender(DDD)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void ebe$keepCarriedVisible(
            double x,
            double y,
            double z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        Entity entity = (Entity) (Object) this;

        if (entity instanceof PlayerEntity player
                && EBE.isCarried(player)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getVisibilityBoundingBox",
            at = @At("HEAD"),
            cancellable = true)
    private void ebe$renderFullModel(
            CallbackInfoReturnable<Box> cir
    ) {
        Entity entity = (Entity) (Object) this;

        if (entity instanceof PlayerEntity player
                && EBE.isCarried(player)) {
            cir.setReturnValue(
                    entity.getBoundingBox().expand(1.5)
            );
        }
    }
}
