/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.cast;

import ac.rook.core.entity.PickableTypes;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.rotation.UncertainPick;
import ac.rook.core.player.action.attack.hit.HitReason;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

public final class HitReasons {

    private final RookPlayer player;
    private final UncertainPick pick;

    public HitReasons(RookPlayer player) {
        this.player = player;
        this.pick = new UncertainPick(player);
    }

    public @Nullable HitReason atAttack(TrackedEntity target) {
        if (player.entities().removing(target.id())) {
            return HitReason.TARGET_MAY_BE_ABSENT;
        }
        if (!PickableTypes.exact(target.type())) {
            return HitReason.TARGET_NOT_EXACT;
        }
        if (target.riding().mayBeDrivenByPlayer()) {
            return HitReason.TARGET_DRIVEN;
        }
        if (target.riding().mayRidePlayer()) {
            return HitReason.TARGET_ON_PLAYER;
        }
        if (pick.otherCamera()) {
            return HitReason.CAMERA;
        }
        if (player.gameMode().is(GameMode.SPECTATOR).isTrue()) {
            return HitReason.SPECTATOR;
        }
        return null;
    }

    public @Nullable HitReason atLook() {
        if (!player.clientLoad().ticksPlayer()) {
            return HitReason.LOADING;
        }
        if (pick.rotatedByVehicle()) {
            return HitReason.ROTATED_BY_VEHICLE;
        }
        return pick.rotatedByServer() ? HitReason.ROTATED_BY_SERVER : null;
    }
}
