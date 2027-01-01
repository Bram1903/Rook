/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.join.ViewerRegistries;
import ac.rook.core.replay.scene.packet.ViewerEntityIds;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.RecordedWorldTracker;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

// a translator builds on how the client joined, so it gets the recorded one's configuration and login first
public final class TranslatedJoin implements SceneJoin {

    private final RookProtocol rookProtocol;
    private final RecordingSource source;
    private final PacketTranslator translator;

    public TranslatedJoin(RookProtocol rookProtocol, RecordingSource source, PacketTranslator translator) {
        this.rookProtocol = rookProtocol;
        this.source = source;
        this.translator = translator;
    }

    @Override
    public Optional<SceneViewer> viewer(RecordedWorld world, ProtocolUser user) throws IOException {
        PacketCodec codec = rookProtocol.codec();
        Release release = Objects.requireNonNull(user.protocol().newest());
        RecordedWorld joined = new RecordedWorld(codec.data(release));
        TranslatedPackets join = new TranslatedPackets(codec, world.data(), joined.data(), translator);
        RecordedWorldTracker tracker = new RecordedWorldTracker(joined, codec);
        for (RecordedPacket packet : joinPackets(world, user.entityId())) {
            for (RecordedPacket translated : join.of(packet)) {
                tracker.onPacket(translated);
            }
        }
        if (!ViewerRegistries.canShow(joined, user.data())) {
            return Optional.empty();
        }
        TranslatedPackets packets = new TranslatedPackets(codec, world.data(), joined.data(), translator);
        ViewerEntityIds entityIds = new ViewerEntityIds(user.entityId());
        return Optional.of(new SceneViewer(entityIds, world.data(), new TranslatedScenes(rookProtocol, packets)));
    }

    private List<RecordedPacket> joinPackets(RecordedWorld world, int viewerId) throws IOException {
        SortedSet<PacketPlace> places = new TreeSet<>(world.session().configuration());
        world.session().packets().get(PacketKey.whole(Play.Clientbound.LOGIN)).ifPresent(places::add);
        List<RecordedPacket> packets = new ArrayList<>();
        for (RecordedPacket packet : source.packets(places)) {
            packets.add(packet.type().equals(Play.Clientbound.LOGIN) ? login(packet, world, viewerId) : packet);
        }
        return packets;
    }

    private RecordedPacket login(RecordedPacket packet, RecordedWorld world, int viewerId) {
        Login login = rookProtocol.codec().decode(world.data(), Play.Clientbound.LOGIN, packet.bytes());
        login.entityId(viewerId);
        world.level().spawnInfo().ifPresent(login::commonPlayerSpawnInfo);
        byte[] bytes = rookProtocol.codec().encode(world.data(), login);
        return new RecordedPacket(packet.place(), packet.nanos(), packet.type(), bytes);
    }
}
