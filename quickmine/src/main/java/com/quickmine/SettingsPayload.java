package com.quickmine;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sent from the client to the server whenever the settings change. */
public record SettingsPayload(boolean veinMining, boolean treeChopping, int maxBlocks, boolean fastBuild, int piece)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(QuickMine.MODID, "settings"));

    public static final StreamCodec<ByteBuf, SettingsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SettingsPayload::veinMining,
            ByteBufCodecs.BOOL, SettingsPayload::treeChopping,
            ByteBufCodecs.VAR_INT, SettingsPayload::maxBlocks,
            ByteBufCodecs.BOOL, SettingsPayload::fastBuild,
            ByteBufCodecs.VAR_INT, SettingsPayload::piece,
            SettingsPayload::new);

    public static SettingsPayload of(Settings s) {
        return new SettingsPayload(s.veinMining, s.treeChopping, s.maxBlocks, s.fastBuild, s.piece);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
