package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(WorldRenderer.class)
public abstract class CarriedRenderPositionMixin {
    @ModifyArgs(
            method = "renderEntity",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;render(Lnet/minecraft/entity/Entity;DDDFFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
    )
    private void ebe$followVisibleCarrierBody(Args args) {
        Entity entity = args.get(0);
        if (!(entity instanceof PlayerEntity passenger)
                || !(passenger.getVehicle() instanceof PlayerEntity carrier)
                || !EBE.isCarryPair(carrier, passenger)) {
            return;
        }

        float tickDelta = args.get(5);
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, carrier.prevBodyYaw, carrier.bodyYaw);
        double radians = Math.toRadians(bodyYaw);
        Vec3d attachment = passenger.getVehicleAttachmentPos(carrier);

        double carrierX = MathHelper.lerp(tickDelta, carrier.lastRenderX, carrier.getX());
        double carrierY = MathHelper.lerp(tickDelta, carrier.lastRenderY, carrier.getY());
        double carrierZ = MathHelper.lerp(tickDelta, carrier.lastRenderZ, carrier.getZ());

        double oldX = MathHelper.lerp(tickDelta, passenger.lastRenderX, passenger.getX());
        double oldY = MathHelper.lerp(tickDelta, passenger.lastRenderY, passenger.getY());
        double oldZ = MathHelper.lerp(tickDelta, passenger.lastRenderZ, passenger.getZ());

        args.set(1, (double) args.get(1) + carrierX - Math.sin(radians) * EBE.CARRY_FORWARD - attachment.x - oldX);
        args.set(2, (double) args.get(2) + carrierY + EBE.CARRY_HEIGHT - attachment.y - oldY);
        args.set(3, (double) args.get(3) + carrierZ + Math.cos(radians) * EBE.CARRY_FORWARD - attachment.z - oldZ);
    }
}
