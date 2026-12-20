package net.ebe.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PlayerRidePositionMixin {

    @Inject(method = "getPassengerRidingPos", at = @At("HEAD"), cancellable = true)
    private void ebe$carryInFront(
            Entity passenger,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        Entity carrier = (Entity) (Object) this;

        if (carrier instanceof PlayerEntity && passenger instanceof PlayerEntity) {
            double yaw = Math.toRadians(carrier.getBodyYaw());

            cir.setReturnValue(carrier.getPos().add(
                    -Math.sin(yaw) * 0.5,
                    1.10,
                    Math.cos(yaw) * 0.5
            ));
        }
    }

    @Inject(
            method = "updatePassengerPosition(Lnet/minecraft/entity/Entity;)V",
            at = @At("TAIL")
    )
    private void ebe$alignCarriedBody(Entity passenger, CallbackInfo ci) {
        Entity carrier = (Entity) (Object) this;

        if (carrier instanceof PlayerEntity && passenger instanceof PlayerEntity) {
            passenger.setBodyYaw(carrier.getBodyYaw());
        }
    }
}