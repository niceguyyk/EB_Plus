package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.EntityAttachmentType;
import net.minecraft.entity.EntityAttachments;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class CarriedServerDimensionsMixin {

    private static final EntityDimensions EBE_CARRIED =
            EntityDimensions.fixed(0.01F, 0.01F)
                    .withEyeHeight(1.62F)
                    .withAttachments(
                            EntityAttachments.builder().add(
                                    EntityAttachmentType.VEHICLE,
                                    PlayerEntity.VEHICLE_ATTACHMENT_POS
                            )
                    );

    @Inject(
            method = "getBaseDimensions",
            at = @At("HEAD"),
            cancellable = true
    )
    private void ebe$smallWhileCarried(
            EntityPose pose,
            CallbackInfoReturnable<EntityDimensions> cir
    ) {
        PlayerEntity player = (PlayerEntity) (Object) this;

        if (player.getVehicle()
                instanceof ServerPlayerEntity carrier
                && EBE.isCarriedBy(carrier, player)) {
            cir.setReturnValue(EBE_CARRIED);
        }
    }
}