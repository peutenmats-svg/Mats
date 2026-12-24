package de.namechange;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Leerer Text bedeutet: nicht geaendert. */
public record Sync(UUID player, String name, String skin) implements CustomPacketPayload {
    public static final Type<Sync> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("namechange", "sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Sync::player,
            ByteBufCodecs.stringUtf8(16), Sync::name,
            ByteBufCodecs.stringUtf8(16), Sync::skin,
            Sync::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
