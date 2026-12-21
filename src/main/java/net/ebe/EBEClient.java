package net.ebe;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class EBEClient implements ClientModInitializer {

    private enum CarryRole {
        NONE,
        CARRIER,
        PASSENGER
    }

    private static final Identifier LAYER_ID =
            EBE.id("pickup_layer");

    private static final Identifier CARRIER_ANIM =
            EBE.id("carry_carrier");

    private static final Identifier PASSENGER_ANIM =
            EBE.id("carry_passenger");

    private static final Map<UUID, CarryRole> LAST_ROLES =
            new HashMap<>();


    private static final Map<UUID, UUID> ACTIVE_CARRIES =
            new HashMap<>();
    private static final Set<UUID> PENDING_PASSENGER_VIEW = new HashSet<>();

    private static KeyBinding pickupKey;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                CarryStatePayload.ID,
                (payload, context) ->
                        context.client().execute(() -> {
                            if (payload.active()) {
                                UUID oldPassenger = ACTIVE_CARRIES.put(
                                        payload.carrier(),
                                        payload.passenger()
                                );
                                EBE.setClientCarry(payload.carrier(), payload.passenger());
                                if (!payload.passenger().equals(oldPassenger)) {
                                    PENDING_PASSENGER_VIEW.add(payload.passenger());
                                } else {
                                    return;
                                }
                            } else {
                                ACTIVE_CARRIES.remove(payload.carrier());
                                EBE.removeClientCarry(payload.carrier());
                                PENDING_PASSENGER_VIEW.remove(payload.passenger());
                            }


                            if (context.client().world != null) {
                                for (AbstractClientPlayerEntity player
                                        : context.client().world.getPlayers()) {
                                    if (player.getUuid().equals(
                                            payload.passenger()
                                    )) {
                                        player.calculateDimensions();
                                    }
                                }
                            }
                        })
        );

        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                1500,
                player -> new PlayerAnimationController(
                        player,
                        (controller, state, animSetter) -> PlayState.STOP
                )
        );

        pickupKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.ebe.pickup",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_R,
                        "category.ebe.general"
                )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (pickupKey.wasPressed()) {
                if (client.player == null
                        || client.currentScreen != null) {
                    continue;
                }

                PlayerEntity player = client.player;

                if (ACTIVE_CARRIES.containsKey(player.getUuid())) {

                    ClientPlayNetworking.send(
                            new PickupRequestPayload(player.getUuid())
                    );
                } else if (client.crosshairTarget
                        instanceof EntityHitResult hit
                        && hit.getEntity()
                        instanceof PlayerEntity target) {

                    ClientPlayNetworking.send(
                            new PickupRequestPayload(target.getUuid())
                    );
                } else {
                    player.sendMessage(
                            Text.literal("Look at a player!"),
                            true
                    );
                }
            }

            updateAnimations(client.world);
            alignCarriedPlayers(client.world);

        });
    }

    private static void alignCarriedPlayers(ClientWorld world) {
        if (world == null) {
            return;
        }

        for (Map.Entry<UUID, UUID> carry
                : ACTIVE_CARRIES.entrySet()) {
            AbstractClientPlayerEntity carrier = null;
            AbstractClientPlayerEntity passenger = null;

            for (AbstractClientPlayerEntity player
                    : world.getPlayers()) {
                if (player.getUuid().equals(carry.getKey())) {
                    carrier = player;
                }

                if (player.getUuid().equals(carry.getValue())) {
                    passenger = player;
                }
            }

            if (carrier == null || passenger == null) {
                continue;
            }

            float facingYaw = EBE.carryYaw(carrier);

            if (passenger.getVehicle() != carrier) {
                double yaw =
                        Math.toRadians(facingYaw);
                double attachmentY = passenger.getVehicleAttachmentPos(carrier).y;

                passenger.setPosition(
                        carrier.getX() - Math.sin(yaw) * EBE.CARRY_FORWARD,
                        carrier.getY() + EBE.carryRideHeight(carrier, passenger) - attachmentY,
                        carrier.getZ() + Math.cos(yaw) * EBE.CARRY_FORWARD
                );
            }

            float bodyDirection = facingYaw + 180.0F;
            if (passenger == net.minecraft.client.MinecraftClient.getInstance().player
                    && PENDING_PASSENGER_VIEW.remove(passenger.getUuid())) {
                passenger.setYaw(bodyDirection);
                passenger.setHeadYaw(bodyDirection);
                passenger.prevYaw = bodyDirection;
                passenger.prevHeadYaw = bodyDirection;
                passenger.prevBodyYaw = bodyDirection;
                passenger.setPitch(0.0F);
            }
            float difference = MathHelper.wrapDegrees(
                    passenger.getYaw() - bodyDirection
            );
            float limitedYaw = bodyDirection
                    + MathHelper.clamp(difference, -35.0F, 35.0F);

            passenger.setYaw(limitedYaw);
            passenger.setHeadYaw(limitedYaw);

            passenger.prevBodyYaw = carrier.prevBodyYaw + 180.0F;
            passenger.setBodyYaw(bodyDirection);
            passenger.setPitch(MathHelper.clamp(
                    passenger.getPitch(),
                    -35.0F,
                    50.0F
            ));
        }
    }

    private static void updateAnimations(ClientWorld world) {
        if (world == null) {
            LAST_ROLES.clear();
            ACTIVE_CARRIES.clear();
            PENDING_PASSENGER_VIEW.clear();
            EBE.clearClientCarries();
            return;
        }

        for (AbstractClientPlayerEntity player
                : world.getPlayers()) {
            CarryRole role;

            if (ACTIVE_CARRIES.containsValue(
                    player.getUuid()
            )) {
                role = CarryRole.PASSENGER;
            } else if (ACTIVE_CARRIES.containsKey(
                    player.getUuid()
            )) {
                role = CarryRole.CARRIER;
            } else {
                role = CarryRole.NONE;
            }

            UUID id = player.getUuid();
            CarryRole previousRole =
                    LAST_ROLES.getOrDefault(
                            id,
                            CarryRole.NONE
                    );

            if (role != previousRole
                    && (role == CarryRole.PASSENGER
                    || previousRole == CarryRole.PASSENGER)) {
                player.calculateDimensions();
            }

            if (!(PlayerAnimationAccess.getPlayerAnimationLayer(
                    player,
                    LAYER_ID
            ) instanceof PlayerAnimationController controller)) {
                continue;
            }

            if (role == CarryRole.NONE) {
                if (LAST_ROLES.remove(id) != null) {
                    controller.stop();
                }
                continue;
            }

            if (role == previousRole
                    && controller.isActive()) {
                continue;
            }

            Identifier animation =
                    role == CarryRole.CARRIER
                            ? CARRIER_ANIM
                            : PASSENGER_ANIM;

            if (controller.triggerAnimation(animation)) {
                LAST_ROLES.put(id, role);
                controller.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
                controller.setFirstPersonConfiguration(new FirstPersonConfiguration()
                        .setShowRightArm(true)
                        .setShowLeftArm(true));

                EBE.LOGGER.info(
                        "Pickup-Animation started: Player={}, Role={}, Animation={}",
                        player.getName().getString(),
                        role,
                        animation
                );
            }
        }
    }
}
