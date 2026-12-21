package net.ebe;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Uuids;

import java.util.UUID;

public record PickupRequestPayload(UUID target) implements CustomPayload {

    public static final Id<PickupRequestPayload> ID =
            new Id<>(EBE.id("pickup_request"));

    public static final PacketCodec<RegistryByteBuf, PickupRequestPayload> CODEC =
            PacketCodec.tuple(
                    Uuids.PACKET_CODEC,
                    PickupRequestPayload::target,
                    PickupRequestPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}