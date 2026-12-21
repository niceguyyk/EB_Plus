package net.ebe;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class EBE implements ModInitializer {

	public static final String MOD_ID = "ebe";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final double CARRY_FORWARD = 0.5;
	public static final double CARRY_HEIGHT = 0.95;
	// Höhe des Oberkörpers über den Füßen eines normal großen Players.
	private static final double TARGET_TORSO_HEIGHT = 1.30;

	public static double carryRideHeight(PlayerEntity carrier, PlayerEntity passenger) {
		double attachmentY = passenger.getVehicleAttachmentPos(carrier).y;
		// Der sichtbare Oberkörper bleibt auf Höhe der Arme des Carriers.
		return (CARRY_HEIGHT - attachmentY + TARGET_TORSO_HEIGHT) * carrier.getScale()
				- TARGET_TORSO_HEIGHT * passenger.getScale() + attachmentY;
	}

	private static final Map<UUID, UUID> CARRYING = new HashMap<>();
	private static final Map<UUID, UUID> CLIENT_CARRIES = new HashMap<>();

	public static float carryYaw(PlayerEntity carrier) {
		return carrier.getBodyYaw();
	}

	public static void setClientCarry(UUID carrierId, UUID passengerId) {
		CLIENT_CARRIES.put(carrierId, passengerId);
	}

	public static void removeClientCarry(UUID carrierId) {
		CLIENT_CARRIES.remove(carrierId);
	}

	public static void clearClientCarries() {
		CLIENT_CARRIES.clear();
	}

	public static boolean isCarryPair(PlayerEntity carrier, PlayerEntity passenger) {
		if (carrier.getWorld().isClient()) {
			return passenger.getUuid().equals(CLIENT_CARRIES.get(carrier.getUuid()));
		}
		return passenger.getUuid().equals(CARRYING.get(carrier.getUuid()));
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(
				PickupRequestPayload.ID,
				PickupRequestPayload.CODEC
		);

		PayloadTypeRegistry.playS2C().register(
				CarryStatePayload.ID,
				CarryStatePayload.CODEC
		);

		ServerPlayNetworking.registerGlobalReceiver(
				PickupRequestPayload.ID,				(payload, context) -> handlePickup(
						context.server(),
						context.player(),
						payload.target()
				)
		);


		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				CARRYING.forEach((carrierId, targetId) ->
						ServerPlayNetworking.send(
								handler.player,
								new CarryStatePayload(carrierId, targetId, true)
						)
				)
		);

		ServerTickEvents.END_SERVER_TICK.register(EBE::removeInvalidRides);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CARRYING.clear());


		PlayerBlockBreakEvents.BEFORE.register(
				(world, player, pos, state, blockEntity) ->
						!isCarried(player)
		);

		AttackBlockCallback.EVENT.register(
				(player, world, hand, pos, direction) ->
						isCarried(player)
								? ActionResult.FAIL
								: ActionResult.PASS
		);

		UseBlockCallback.EVENT.register(
				(player, world, hand, hit) ->
						isCarried(player)
								? ActionResult.FAIL
								: ActionResult.PASS
		);

		UseItemCallback.EVENT.register(
				(player, world, hand) ->
						isCarried(player)
								? TypedActionResult.fail(
								player.getStackInHand(hand)
						)
								: TypedActionResult.pass(
								player.getStackInHand(hand)
						)
		);
	}

	private static void handlePickup(
			MinecraftServer server,
			ServerPlayerEntity carrier,
			UUID targetId
	) {

		if (targetId.equals(carrier.getUuid())) {
			drop(server, carrier.getUuid());
			return;
		}

		ServerPlayerEntity target =
				server.getPlayerManager().getPlayer(targetId);

		if (target == null
				|| target == carrier
				|| target.getWorld() != carrier.getWorld()
				|| !carrier.isAlive()
				|| !target.isAlive()
				|| carrier.isSpectator()
				|| target.isSpectator()
				|| carrier.squaredDistanceTo(target) > 9.0) {
			carrier.sendMessage(
					Text.literal("Not in reach"),
					true
			);
			return;
		}



		if (carrier.hasVehicle()
				|| target.hasVehicle()
				|| carrier.hasPassengers()
				|| target.hasPassengers()
				|| CARRYING.containsKey(carrier.getUuid())
				|| CARRYING.containsKey(targetId)
				|| CARRYING.containsValue(carrier.getUuid())
				|| CARRYING.containsValue(targetId)) {
			carrier.sendMessage(
					Text.literal("player is already busy."),
					true
			);
			return;
		}

		if (target.startRiding(carrier, true)) {
			CARRYING.put(carrier.getUuid(), targetId);
			float facingYaw = carrier.getBodyYaw();
			target.setSneaking(false);
			float towardCarrier = facingYaw + 180.0F;
			target.setYaw(towardCarrier);
			target.setHeadYaw(towardCarrier);
			target.setBodyYaw(towardCarrier);
			target.setPitch(0.0F);
			target.calculateDimensions();
			carrier.updatePassengerPosition(target);
			sendPassengerState(carrier, target);

			syncCarry(server, carrier.getUuid(), targetId, true);

			carrier.sendMessage(
					Text.literal(target.getName().getString() + " picked up"),
					true
			);
		} else {
			carrier.sendMessage(
					Text.literal("Pickup failed"),
					true
			);
		}
	}

	private static void drop(MinecraftServer server, UUID carrierId) {
		UUID targetId = CARRYING.remove(carrierId);
		if (targetId == null) {
			return;
		}

		syncCarry(server, carrierId, targetId, false);

		ServerPlayerEntity carrier =
				server.getPlayerManager().getPlayer(carrierId);
		ServerPlayerEntity target =
				server.getPlayerManager().getPlayer(targetId);

		if (carrier != null
				&& target != null
				&& target.getVehicle() == carrier) {
			target.stopRiding();
			sendPassengerState(carrier, target);
			if (target != null) {
				target.calculateDimensions();
			}
		}
	}

	private static void removeInvalidRides(MinecraftServer server) {
		Iterator<Map.Entry<UUID, UUID>> rides =
				CARRYING.entrySet().iterator();

		while (rides.hasNext()) {
			Map.Entry<UUID, UUID> ride = rides.next();

			ServerPlayerEntity carrier =
					server.getPlayerManager().getPlayer(ride.getKey());
			ServerPlayerEntity target =
					server.getPlayerManager().getPlayer(ride.getValue());

			boolean shouldDrop =
					carrier == null
							|| target == null
							|| !carrier.isAlive()
							|| !target.isAlive()
							|| carrier.getWorld() != target.getWorld()
							|| target.getVehicle() != carrier
							|| carrier.isSneaking();

			if (shouldDrop) {
				syncCarry(
						server,
						ride.getKey(),
						ride.getValue(),
						false
				);

				if (carrier != null
						&& target != null
						&& target.getVehicle() == carrier) {
					target.stopRiding();
					sendPassengerState(carrier, target);
				}

				rides.remove();
				if (target != null) {
					target.calculateDimensions();
				}
			} else {
				// DONT CHANGE !!!!!
				float facingYaw = carryYaw(carrier);
				float base = facingYaw + 180.0F;
				float relative = MathHelper.wrapDegrees(target.getYaw() - base);
				float head = base + MathHelper.clamp(relative, -35.0F, 35.0F);

				target.setYaw(head);
				target.setHeadYaw(head);
				target.setBodyYaw(base);
				target.setPitch(MathHelper.clamp(target.getPitch(), -35.0F, 50.0F));
			}
		}
	}

	public static boolean isCarriedBy(
			ServerPlayerEntity carrier,
			PlayerEntity passenger
	) {
		return passenger.getUuid().equals(
				CARRYING.get(carrier.getUuid())
		);
	}

	public static boolean isCarried(PlayerEntity player) {
		if (player.getWorld().isClient()) {
			return CLIENT_CARRIES.containsValue(player.getUuid());
		}
		return CARRYING.containsValue(player.getUuid())
				&& player.getVehicle() instanceof PlayerEntity;
	}

	private static void syncCarry(
			MinecraftServer server,
			UUID carrierId,
			UUID targetId,
			boolean active
	) {
		CarryStatePayload payload =
				new CarryStatePayload(carrierId, targetId, active);

		for (ServerPlayerEntity receiver :
				server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(receiver, payload);
		}
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	private static void sendPassengerState(ServerPlayerEntity carrier, ServerPlayerEntity target) {
		EntityPassengersSetS2CPacket packet = new EntityPassengersSetS2CPacket(carrier);
		carrier.networkHandler.sendPacket(packet);
		target.networkHandler.sendPacket(packet);
	}

}
