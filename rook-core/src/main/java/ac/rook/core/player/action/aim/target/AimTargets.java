/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.target;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class AimTargets {

    private static final int MAX_TARGETS = 8;
    private static final double RANGE = 8.0;
    private static final int MAX_TICKS_AWAY = 20; // a check may read a crystal for a moment after the hit

    private final RookPlayer player;
    private final List<AimTarget> targets = new ArrayList<>();
    private final List<AimTarget> unused = new ArrayList<>();
    private final List<TrackedEntity> near = new ArrayList<>();
    private final MutableBox around = MutableBox.empty();

    public AimTargets(RookPlayer player) {
        this.player = player;
    }

    public int count() {
        return targets.size();
    }

    public AimTarget get(int index) {
        return targets.get(index);
    }

    public @Nullable AimTarget find(int entityId) {
        for (int index = 0; index < targets.size(); index++) {
            if (targets.get(index).entityId() == entityId) {
                return targets.get(index);
            }
        }
        return null;
    }

    public @Nullable AimTarget attacked() {
        return find(player.combat().target());
    }

    public void addNew() {
        addAttacked();
        addNear();
    }

    public void tickEnd(PossiblePosition eyes) {
        long tick = player.ticks().count();
        for (int index = targets.size() - 1; index >= 0; index--) {
            AimTarget target = targets.get(index);
            target.update(player.entities().entity(target.entityId()), eyes, tick, RANGE);
            if (target.ticksAway() > MAX_TICKS_AWAY
                    && target.entityId() != player.combat().target()) {
                remove(target);
            }
        }
    }

    private void addAttacked() {
        int entityId = player.combat().target();
        if (player.entities().entity(entityId) == null || find(entityId) != null) {
            return;
        }
        if (targets.size() == MAX_TARGETS) {
            remove(farthest());
        }
        add(entityId);
    }

    private void addNear() {
        if (targets.size() == MAX_TARGETS) {
            return;
        }
        SentPosition at = player.positions().current();
        around.set(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(RANGE);
        near.clear();
        player.entities().near(around, near);
        for (int index = 0; index < near.size() && targets.size() < MAX_TARGETS; index++) {
            TrackedEntity entity = near.get(index);
            boolean followed = EntityType.PLAYER.equals(entity.type()) || EntityType.END_CRYSTAL.equals(entity.type());
            if (followed && player.entities().entity(entity.id()) == entity && find(entity.id()) == null) {
                add(entity.id());
            }
        }
    }

    private void add(int entityId) {
        AimTarget target = unused.isEmpty() ? new AimTarget() : unused.removeLast();
        target.start(entityId);
        targets.add(target);
    }

    private void remove(AimTarget target) {
        targets.remove(target);
        unused.add(target);
    }

    private AimTarget farthest() {
        AimTarget farthest = targets.getFirst();
        for (int index = 1; index < targets.size(); index++) {
            if (targets.get(index).distance() > farthest.distance()) {
                farthest = targets.get(index);
            }
        }
        return farthest;
    }
}
