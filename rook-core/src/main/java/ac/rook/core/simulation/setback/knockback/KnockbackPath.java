/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.core.simulation.tick.modifier.MovementAttributes;
import ac.rook.core.simulation.tick.modifier.MovementEffects;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;

import java.util.ArrayList;
import java.util.List;

final class KnockbackPath {

    static final int MAX_TICKS = 120; // a launch as high as a velocity goes is down again before
    private static final int MAX_FLOAT_TICKS = 15;

    private final SimulatedPlayer player;
    private final KnockbackMotion motion;
    private final List<SetbackPosition> positions = new ArrayList<>();
    private double fallen;

    KnockbackPath(SetbackGround ground, MovementAttributes attributes, MovementEffects effects) {
        this.player = new SimulatedPlayer(ground, attributes.stepHeight().min());
        this.motion = new KnockbackMotion(attributes, effects);
    }

    boolean startAt(Location from, Vector3d startMotion, double fallen) {
        this.fallen = fallen;
        motion.set(startMotion.x(), startMotion.y(), startMotion.z());
        return player.startAt(from);
    }

    void push(PendingKnockback knockback) {
        motion.push(knockback);
    }

    void move(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            move();
        }
    }

    SetbackPosition pushedAtStart() {
        return SetbackPosition.of(player.at(), 0.0).withMotion(motion.asVector());
    }

    // one that floats goes on by itself soon
    List<SetbackPosition> moveToEnd() {
        return motion.floats() ? moveShortly() : moveAllTheWay();
    }

    List<SetbackPosition> moveShortly() {
        return moveUntilStopped(MAX_FLOAT_TICKS);
    }

    List<SetbackPosition> moveAllTheWay() {
        return moveUntilStopped(MAX_TICKS);
    }

    // one place for each tick, as in vanilla, the last with what is left of the motion
    List<SetbackPosition> moveUntilStopped(int maxTicks) {
        do {
            positions.add(move());
        } while (positions.size() < maxTicks && !motion.stopped(player));
        if (!motion.stopped(player) || motion.rises()) {
            positions.add(positions.removeLast().withMotion(motion.asVector()));
        }
        return positions;
    }

    private SetbackPosition move() {
        double height = player.at().y();
        motion.tick(player);
        double moved = player.at().y() - height;
        double dropped = motion.falls() ? Math.max(0.0, -moved) : 0.0;
        fallen = moved > 0.0 || !motion.falls() ? 0.0 : fallen + dropped;
        SetbackPosition position = SetbackPosition.of(player.at(), dropped, fallen);
        if (!player.onGround()) {
            return position;
        }
        fallen = 0.0;
        return position.landing();
    }
}
