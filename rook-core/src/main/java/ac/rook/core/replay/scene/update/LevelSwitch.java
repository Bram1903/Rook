/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.update;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

import java.util.Set;

// a login, a respawn or a new configuration, after which the old scene is over
final class LevelSwitch {

    private static final Set<PacketType<?>> TYPES =
            Set.of(Play.Clientbound.LOGIN, Play.Clientbound.RESPAWN, Play.Clientbound.START_CONFIGURATION);

    private final RecordedWorld world;
    private @Nullable PacketPlace place;

    LevelSwitch(RecordedWorld world) {
        this.world = world;
    }

    void onPacket(RecordedPacket packet) {
        if (TYPES.contains(packet.type())) {
            place = packet.place();
        }
    }

    boolean switched() {
        return place != null;
    }

    // the teleport to the new place follows some packets after a respawn
    boolean playerPlaced() {
        return place != null
                && world.playerEntity()
                        .filter(player -> player.movement().movedSince(place))
                        .isPresent();
    }
}
