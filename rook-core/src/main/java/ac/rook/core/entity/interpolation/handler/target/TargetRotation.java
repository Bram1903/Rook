/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

final class TargetRotation {

    private final boolean byFloatEquals;
    private float yaw;
    private float pitch;

    @Getter(AccessLevel.PACKAGE)
    private boolean known;

    TargetRotation(Protocol protocol) {
        this.byFloatEquals = protocol.isBefore(Release.V26_3);
    }

    TargetRotation(TargetRotation other) {
        this.byFloatEquals = other.byFloatEquals;
        this.yaw = other.yaw;
        this.pitch = other.pitch;
        this.known = other.known;
    }

    float yaw(@Nullable Rotation rotation) {
        return rotation != null ? rotation.yaw() : yaw;
    }

    float pitch(@Nullable Rotation rotation) {
        return rotation != null ? rotation.pitch() : pitch;
    }

    Rotation toRotation() {
        return new Rotation(yaw, pitch);
    }

    boolean known(@Nullable Rotation rotation, boolean knownInPacket, boolean active) {
        return rotation != null ? knownInPacket : active && known;
    }

    TriState matches(float yaw, float pitch, boolean known) {
        if (!known || !this.known) {
            return TriState.UNKNOWN;
        }
        return TriState.of(equal(yaw, this.yaw) && equal(pitch, this.pitch));
    }

    private boolean equal(float value, float other) {
        return byFloatEquals ? Float.compare(value, other) == 0 : value == other;
    }

    void set(float yaw, float pitch, boolean known) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.known = known;
    }

    boolean sameAs(TargetRotation other) {
        return known == other.known && Float.compare(yaw, other.yaw) == 0 && Float.compare(pitch, other.pitch) == 0;
    }
}
