/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.Camel;
import lombok.Getter;

import java.util.Set;

public final class CamelState implements MountState {

    public static final Set<EntityType> TYPES = Set.of(EntityType.CAMEL, EntityType.CAMEL_HUSK);

    public static final int DASH_COOLDOWN_TICKS = 55; // Camel.DASH_COOLDOWN_TICKS
    private static final int STAND_UP_TICKS = 52; // Camel.STANDUP_DURATION_TICKS
    private static final int TIME_SYNC_TICKS = 20; // MinecraftServer.synchronizeTime

    @Getter
    private final SplitState<Boolean> dashing;

    @Getter
    private final SplitState<Boolean> sitting;

    @Getter
    private final DashCooldown dashCooldown;

    private final Transactions transactions;
    private final ClientTicks ticks;
    private long poseChangeEnd = Long.MIN_VALUE;
    private int pendingPoses;

    public CamelState(Transactions transactions, ClientTicks ticks) {
        this.dashing = transactions.splitState(false);
        this.sitting = transactions.splitState(false);
        this.dashCooldown = new DashCooldown(DASH_COOLDOWN_TICKS, transactions, ticks);
        this.transactions = transactions;
        this.ticks = ticks;
    }

    public TriState standsStill(long tick) {
        boolean stands = sitting.is(true).isFalse() && pendingPoses == 0 && tick > poseChangeEnd;
        return stands ? TriState.FALSE : TriState.UNKNOWN;
    }

    @Override
    public void update(EntityData data) {
        Boolean dash = data.get(Camel.DASH);
        if (dash != null) {
            dashing.set(dash);
            dashCooldown.dashWritten(dash);
        }
        Long lastPoseChange = data.get(Camel.LAST_POSE_CHANGE_TICK);
        if (lastPoseChange != null) {
            sitting.set(lastPoseChange < 0L);
            poseWritten();
        }
    }

    private void poseWritten() {
        pendingPoses++;
        transactions.queueToPostPing(() -> {
            pendingPoses--;
            poseChangeEnd = ticks.count() + 1 + STAND_UP_TICKS + TIME_SYNC_TICKS;
        });
    }
}
