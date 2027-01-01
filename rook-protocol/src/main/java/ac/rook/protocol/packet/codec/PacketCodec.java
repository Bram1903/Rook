/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.connection.send.PacketWriter;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PacketCodec {
    private static final int CACHE_SIZE = 8;

    private final Protocols protocols;
    private final GameDataByProtocol gameData;
    // keyed by identity: a release's own game data, or one with a server's synced registries
    private final Map<GameData, ProtocolCodecs> codecs = new LinkedHashMap<>(CACHE_SIZE * 2, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<GameData, ProtocolCodecs> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public PacketCodec(Protocols protocols, GameDataByProtocol gameData) {
        this.protocols = protocols;
        this.gameData = gameData;
    }

    public GameData data(Release release) {
        return gameData.of(release.protocol());
    }

    public <P extends Packet> P decode(ProtocolUser user, PacketType<P> type, byte[] packet, Position position) {
        return ((ConnectionUser) user).decode(type, packet, position);
    }

    public byte[] encode(ProtocolUser user, Packet packet, Position position) {
        return ((ConnectionUser) user).encode(packet, position);
    }

    public <P extends Packet> P decode(GameData data, PacketType<P> type, byte[] packet) {
        return new PacketDecoder(codecs(data)).decode(type, packet, null);
    }

    public byte[] encode(GameData data, Packet packet) {
        ProtocolCodecs codecs = codecs(data);
        Release release = Objects.requireNonNull(codecs.ids().protocol().newest());
        SentPacket written = new PacketWriter(release, codecs).write(packet, Position.DEFAULT);
        return written.bytes().copy(0, written.bytes().length());
    }

    public GameData withSyncedRegistries(GameData base, List<PackedRegistry> registries, List<PackedTags> tags) {
        return gameData.synced().get(base, registries, tags).data();
    }

    private synchronized ProtocolCodecs codecs(GameData data) {
        return codecs.computeIfAbsent(data, protocols::codecs);
    }
}
