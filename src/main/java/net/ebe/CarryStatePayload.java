package net.ebe;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.UUID;

public record CarryStatePayload(
        UUID carrier,
        UUID passenger,
        boolean active
) implements CustomPayload {

    public static final Id<CarryStatePayload> ID =
            new Id<>(EBE.id("carry_state"));

    public static final PacketCodec<RegistryByteBuf, CarryStatePayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> {
                        buf.writeUuid(payload.carrier());
                        buf.writeUuid(payload.passenger());
                        buf.writeBoolean(payload.active());
                    },
                    buf -> new CarryStatePayload(
                            buf.readUuid(),
                            buf.readUuid(),
                            buf.readBoolean()
                    )
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
