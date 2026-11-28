package com.example.undertalefight;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record FightPayload(int entityId, float accuracy) implements CustomPayload {
    public static final CustomPayload.Id<FightPayload> ID =
            new CustomPayload.Id<>(Identifier.of(FightMod.MOD_ID, "strike"));

    public static final PacketCodec<RegistryByteBuf, FightPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, FightPayload::entityId,
            PacketCodecs.FLOAT, FightPayload::accuracy,
            FightPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
