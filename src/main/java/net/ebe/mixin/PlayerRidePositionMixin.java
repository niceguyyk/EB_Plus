package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class PlayerRidePositionMixin {

    @Inject(method = "setSneaking", at = @At("HEAD"), cancellable = true)
    private void ebe$preventPassengerSneak(boolean sneaking, CallbackInfo ci) {
        if (!sneaking) return;
        Entity self = (Entity) (Object) this;
        if (self instanceof PlayerEntity passenger && EBE.isCarried(passenger)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "updatePassengerPosition(Lnet/minecraft/entity/Entity;)V",
            at = @At("TAIL")
    )
    private void ebe$alignCarriedBody(Entity passenger, CallbackInfo ci) {
        Entity carrier = (Entity) (Object) this;

        if (carrier instanceof PlayerEntity player
                && passenger instanceof PlayerEntity target
                && EBE.isCarryPair(player, target)) {
            target.setBodyYaw(EBE.carryYaw(player) + 180.0F);
        }
    }
}
