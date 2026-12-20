package net.ebe.mixin;

import net.ebe.EBEClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class CarriedClientCollisionMixin {

    private boolean ebe$isCarried() {
        return (Object) this instanceof PlayerEntity passenger
                && EBEClient.isCarried(passenger);
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void ebe$notPushable(CallbackInfoReturnable<Boolean> cir) {
        if (ebe$isCarried()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canHit", at = @At("HEAD"), cancellable = true)
    private void ebe$notTargetable(CallbackInfoReturnable<Boolean> cir) {
        if (ebe$isCarried()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void ebe$doNotPushOthers(Entity other, CallbackInfo ci) {
        if (ebe$isCarried()) {
            ci.cancel();
        }
    }
}