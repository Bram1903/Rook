/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.rotation;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.player.replica.movement.rotation.SentRotations;
import ac.rook.protocol.geometry.direction.Rotation;
import org.jspecify.annotations.Nullable;

public final class RotationPitch extends RotationPacketCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Rotation", "Pitch", "Sent an impossible pitch")
            .alertAt(1, 5)
            .banAt(10);

    @Override
    @Nullable
    String cause(Rotation rotation) {
        return SentRotations.pitchOutOfRange(rotation) ? "pitch " + rotation.pitch() : null;
    }
}
