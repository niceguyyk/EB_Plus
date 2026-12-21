package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.entity.EntityAttachmentType;
import net.minecraft.entity.EntityAttachments;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class CarriedPlayerMixin {
    private static final EntityDimensions EBE_CARRIED =
            EntityDimensions.fixed(0.01F, 0.01F)
                    .withEyeHeight(0.90F)
                    .withAttachments(EntityAttachments.builder().add(
                            EntityAttachmentType.VEHICLE,
                            PlayerEntity.VEHICLE_ATTACHMENT_POS
                    ));

    private boolean ebe$isCarried() {
        PlayerEntity passenger = (PlayerEntity) (Object) this;
        return EBE.isCarried(passenger);
    }

    @Inject(method = "getBaseDimensions", at = @At("HEAD"), cancellable = true)
    private void ebe$smallWhileCarried(EntityPose pose,
                                       CallbackInfoReturnable<EntityDimensions> cir) {
        if (ebe$isCarried()) cir.setReturnValue(EBE_CARRIED);
    }

    @Inject(method = "shouldDismount", at = @At("HEAD"), cancellable = true)
    private void ebe$onlyCarrierCanDismount(CallbackInfoReturnable<Boolean> cir) {
        if (ebe$isCarried()) cir.setReturnValue(false);
    }
}
