package ru.hugmod.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import ru.hugmod.HugMod;

import java.util.UUID;

/** Сервер -> клиент: начало/конец объятия между двумя игроками (для анимации позы). */
public record HugStatePayload(UUID a, UUID b, int total, boolean start) implements CustomPayload {

    public static final CustomPayload.Id<HugStatePayload> ID =
            new CustomPayload.Id<>(Identifier.of(HugMod.MOD_ID, "hug_state"));

    public static final PacketCodec<RegistryByteBuf, HugStatePayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, HugStatePayload::a,
            Uuids.PACKET_CODEC, HugStatePayload::b,
            PacketCodecs.VAR_INT, HugStatePayload::total,
            PacketCodecs.BOOL, HugStatePayload::start,
            HugStatePayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
