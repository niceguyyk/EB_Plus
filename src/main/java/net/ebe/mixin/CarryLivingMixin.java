package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class CarryLivingMixin {
    @Inject(method = "getPassengerRidingPos", at = @At("HEAD"), cancellable = true)
    private void ebe$carryInFront(Entity passenger, CallbackInfoReturnable<Vec3d> cir) {
        LivingEntity carrier = (LivingEntity) (Object) this;
        if (carrier instanceof PlayerEntity player
                && passenger instanceof PlayerEntity target
                && carrier.hasPassenger(target)) {
            double yaw = Math.toRadians(EBE.carryYaw(player));
            cir.setReturnValue(carrier.getPos().add(
                    -Math.sin(yaw) * EBE.CARRY_FORWARD,
                    EBE.CARRY_HEIGHT,
                    Math.cos(yaw) * EBE.CARRY_FORWARD
            ));
        }
    }

    private boolean ebe$isCarried() {
        return (Object) this instanceof PlayerEntity passenger
                && EBE.isCarried(passenger);
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void ebe$notPushable(CallbackInfoReturnable<Boolean> cir) {
        if (ebe$isCarried()) cir.setReturnValue(false);
    }

    @Inject(method = "canHit", at = @At("HEAD"), cancellable = true)
    private void ebe$notTargetable(CallbackInfoReturnable<Boolean> cir) {
        if (ebe$isCarried()) cir.setReturnValue(false);
    }

    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void ebe$doNotPushOthers(Entity other, CallbackInfo ci) {
        if (ebe$isCarried()) ci.cancel();
    }

}
