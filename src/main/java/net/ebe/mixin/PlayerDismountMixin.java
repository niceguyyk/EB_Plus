package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerDismountMixin {

    @Inject(method = "shouldDismount",
            at = @At("HEAD"),
            cancellable = true)
    private void ebe$onlyCarrierCanDismount(
            CallbackInfoReturnable<Boolean> cir
    ) {
        PlayerEntity player =
                (PlayerEntity) (Object) this;

        if (player.getVehicle()
                instanceof PlayerEntity carrier) {
            if (player.getWorld().isClient()) {
                cir.setReturnValue(false);
            } else if (carrier
                    instanceof ServerPlayerEntity serverCarrier
                    && EBE.isCarriedBy(serverCarrier, player)) {
                cir.setReturnValue(false);
            }
        }
    }
}