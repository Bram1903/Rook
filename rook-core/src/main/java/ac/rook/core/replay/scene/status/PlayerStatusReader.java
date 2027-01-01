/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status;

import ac.rook.core.replay.playback.seek.Playback;
import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.status.effect.EffectHistory;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;

import java.io.IOException;
import java.util.Optional;

// on the replay's thread
public final class PlayerStatusReader {

    private static final PacketKey LATENCY =
            new PacketKey(Play.Clientbound.PLAYER_INFO_UPDATE, PlayerInfoUpdate.Action.UPDATE_LATENCY);

    private final RecordingInfo recording;
    private final PacketLookup lookup;
    private final EffectHistory effects;

    public PlayerStatusReader(SceneContext context) {
        this.recording = context.recording();
        this.lookup = new PacketLookup(context);
        this.effects = new EffectHistory(lookup);
    }

    public PlayerStatus read(Playback playback) throws IOException {
        RecordedWorld world = playback.world();
        return new PlayerStatus(
                recording,
                world.player().inventory().copy(),
                vitals(world),
                effects.at(world, playback.nanos()),
                world.session().client(),
                pingMillis(world));
    }

    private Optional<Vitals> vitals(RecordedWorld world) throws IOException {
        return lookup.packet(world.player().packets().get(PacketKey.whole(Play.Clientbound.SET_HEALTH)))
                .map(packet -> lookup.decode(packet, SetHealth.class, world))
                .map(health -> new Vitals(health.health(), health.food(), health.saturation()));
    }

    private Optional<Integer> pingMillis(RecordedWorld world) throws IOException {
        return lookup.packet(
                        world.session().playerInfos().get(recording.uniqueId()).flatMap(infos -> infos.get(LATENCY)))
                .map(packet -> lookup.decode(packet, PlayerInfoUpdate.class, world))
                .flatMap(this::pingMillis);
    }

    private Optional<Integer> pingMillis(PlayerInfoUpdate update) {
        return update.entries().stream()
                .filter(entry -> entry.profileId().equals(recording.uniqueId()))
                .map(PlayerInfoUpdate.Entry::latency)
                .findFirst();
    }
}
