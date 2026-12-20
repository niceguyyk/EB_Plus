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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class EBE implements ModInitializer {

	public static final String MOD_ID = "ebe";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// Carrier-UUID -> Target-UUID
	private static final Map<UUID, UUID> CARRYING = new HashMap<>();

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
				PickupRequestPayload.ID,
				(payload, context) -> handlePickup(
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
		ServerLifecycleEvents.SERVER_STOPPED.register(
				server -> CARRYING.clear()
		);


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
			target.calculateDimensions();
			carrier.updatePassengerPosition(target);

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
				}

				rides.remove();
				if (target != null) {
					target.calculateDimensions();
				}
			} else {

				target.setYaw(carrier.getYaw());
				target.setHeadYaw(carrier.getYaw());
				target.setBodyYaw(carrier.getBodyYaw());
				target.setPitch(0.0F);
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

	private static boolean isCarried(PlayerEntity player) {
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
}