package net.ebe.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.ebe.EBE;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class CarriedLivingRendererMixin {
    @ModifyExpressionValue(
            method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/LivingEntity;prevBodyYaw:F", ordinal = 1)
    )
    private float ebe$faceCarrierPrevious(float vehiclePrevBodyYaw, LivingEntity passenger) {
        return passenger instanceof PlayerEntity player && EBE.isCarried(player)
                ? vehiclePrevBodyYaw + 180.0F : vehiclePrevBodyYaw;
    }

    @ModifyExpressionValue(
            method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/LivingEntity;bodyYaw:F", ordinal = 1)
    )
    private float ebe$faceCarrierCurrent(float vehicleBodyYaw, LivingEntity passenger) {
        return passenger instanceof PlayerEntity player && EBE.isCarried(player)
                ? vehicleBodyYaw + 180.0F : vehicleBodyYaw;
    }
}
