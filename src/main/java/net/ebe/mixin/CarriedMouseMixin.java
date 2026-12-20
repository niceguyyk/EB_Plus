package net.ebe.mixin;

import net.ebe.EBEClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class CarriedMouseMixin {

    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void ebe$lockCarriedLook(
            double timeDelta,
            CallbackInfo ci
    ) {
        if (EBEClient.isCarried(
                MinecraftClient.getInstance().player
        )) {
            ci.cancel();
        }
    }
}