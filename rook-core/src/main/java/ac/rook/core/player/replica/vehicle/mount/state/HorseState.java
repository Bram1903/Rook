/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;

import java.util.Set;

public final class HorseState implements MountState {

    public static final Set<EntityType> TYPES = Set.of(
            EntityType.HORSE,
            EntityType.DONKEY,
            EntityType.MULE,
            EntityType.SKELETON_HORSE,
            EntityType.ZOMBIE_HORSE,
            EntityType.LLAMA,
            EntityType.TRADER_LLAMA);

    private static final int STAND_TICKS = 20; // AbstractHorse.standIfPossible, setStanding(20)

    private final SplitState<Boolean> standing;
    private final boolean standsOnJump;
    private long mayStandUntil = Long.MIN_VALUE;
    private boolean maySlide; // AbstractHorse.allowStandSliding, from the jump until a tick it does not stand in
    private long jumpTick = Long.MIN_VALUE;

    public HorseState(Transactions transactions, Protocol protocol) {
        this.standing = transactions.splitState(false);
        this.standsOnJump = protocol.isAtLeast(Release.V1_21_5);
    }

    // AbstractHorse.getRiddenInput
    public TriState standsStill(long tick) {
        TriState standing = standing(tick);
        maySlide &= standing.canBeTrue() || tick <= jumpTick;
        return maySlide ? standing.and(TriState.UNKNOWN) : standing;
    }

    private TriState standing(long tick) {
        TriState written = standing.is(true);
        return written.isFalse() && tick <= mayStandUntil ? TriState.UNKNOWN : written;
    }

    @Override
    public void update(EntityData data) {
        Set<HorseFlag> flags = data.get(AbstractHorse.FLAGS);
        if (flags != null) {
            standing.set(flags.contains(HorseFlag.STANDING));
        }
    }

    @Override
    public void ridingJump(long tick) {
        maySlide = true;
        jumpTick = tick;
        if (standsOnJump) {
            mayStandUntil = Math.max(mayStandUntil, tick + STAND_TICKS + 1);
        }
    }
}
