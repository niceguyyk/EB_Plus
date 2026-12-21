package net.ebe.mixin;

import net.ebe.EBE;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class CarriedMouseMixin {

    @Inject(method = "updateMouse", at = @At("TAIL"))
    private void ebe$limitCarriedLook(double timeDelta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null
                || !EBE.isCarried(client.player)
                || !(client.player.getVehicle()
                instanceof PlayerEntity carrier)) {
            return;
        }

        float bodyDirection = EBE.carryYaw(carrier) + 180.0F;

        float difference = MathHelper.wrapDegrees(
                client.player.getYaw() - bodyDirection
        );

        float limitedYaw = bodyDirection
                + MathHelper.clamp(difference, -35.0F, 35.0F);

        client.player.setYaw(limitedYaw);
        client.player.setHeadYaw(limitedYaw);
        client.player.prevBodyYaw = carrier.prevBodyYaw + 180.0F;
        client.player.setBodyYaw(bodyDirection);

        client.player.setPitch(MathHelper.clamp(
                client.player.getPitch(),
                -35.0F,
                50.0F
        ));
    }
}
