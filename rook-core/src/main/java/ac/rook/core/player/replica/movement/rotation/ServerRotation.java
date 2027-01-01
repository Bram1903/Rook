/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerRotation;

public record ServerRotation(Rotation rotation, boolean relativeYaw, boolean relativePitch) {

    public static ServerRotation of(PlayerRotation packet) {
        return new ServerRotation(packet.rotation(), packet.relativeYaw(), packet.relativePitch());
    }

    public boolean matches(Rotation sent) {
        return yawMatches(sent) && pitchMatches(sent);
    }

    private boolean yawMatches(Rotation sent) {
        return relativeYaw || !Float.isFinite(rotation.yaw()) || sent.yaw() == rotation.yaw();
    }

    private boolean pitchMatches(Rotation sent) {
        return relativePitch
                || !Float.isFinite(rotation.pitch())
                || SentRotations.pitchOutOfRange(rotation)
                || sent.pitch() == rotation.pitch();
    }
}
