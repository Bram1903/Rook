/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.velocity;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.connection.update.ServerUpdate;
import ac.rook.core.player.replica.movement.fishing.CastHook;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

@Getter
public final class Velocity extends ServerUpdate {

    public enum Kind {
        SET,
        ADD,
        HOOK_PULL,
        RAVAGER_ROAR,
        SPECTATOR
    }

    private final Kind kind;
    private final double x;
    private final double y;
    private final double z;
    private final @Nullable CastHook hook;

    private Velocity(Kind kind, double x, double y, double z, @Nullable TrackedEntity source, @Nullable CastHook hook) {
        super(source);

        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.hook = hook;
    }

    static Velocity set(double x, double y, double z) {
        return new Velocity(Kind.SET, x, y, z, null, null);
    }

    static Velocity add(double x, double y, double z) {
        return new Velocity(Kind.ADD, x, y, z, null, null);
    }

    static Velocity hookPull(CastHook hook, @Nullable TrackedEntity angler) {
        return new Velocity(Kind.HOOK_PULL, 0.0, 0.0, 0.0, angler, hook);
    }

    static Velocity spectator() {
        return new Velocity(Kind.SPECTATOR, 0.0, 0.0, 0.0, null, null);
    }

    static Velocity ravagerRoar(@Nullable TrackedEntity ravager) {
        return new Velocity(Kind.RAVAGER_ROAR, 0.0, 0.0, 0.0, ravager, null);
    }
}
