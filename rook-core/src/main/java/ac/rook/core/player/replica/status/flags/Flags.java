/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.flags;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Getter
public final class Flags {

    private static final int SPRINT_CHANGES_PER_TICK = 1; // LocalPlayer.sendIsSprintingIfNeeded

    private final SplitState<Boolean> sprinting;
    private final SplitState<Boolean> swimming;
    private final SplitState<Boolean> fallFlying;
    private final SplitState<Boolean> noGravity;
    private final SplitState<Pose> pose;
    // LivingEntity.isSleeping
    private final SplitState<Boolean> sleeping;

    @Setter(AccessLevel.PACKAGE)
    private @Nullable BlockPosition bed;

    @Setter(AccessLevel.PACKAGE)
    private TriState sprintingRepeated = TriState.FALSE;

    @Setter(AccessLevel.PACKAGE)
    private int sprintChangesThisTick;

    // whether the client certainly was not sprinting before the start it sent
    @Setter(AccessLevel.PACKAGE)
    private boolean sprintStarted;

    @Setter(AccessLevel.PACKAGE)
    private TriState sprintStartedAgain = TriState.FALSE;

    @Setter(AccessLevel.PACKAGE)
    private TriState sprintStoppedAgain = TriState.FALSE;

    @Setter(AccessLevel.PACKAGE)
    private long lastWrite; // the last ping sent as the server wrote the shared flags

    @Setter(AccessLevel.PACKAGE)
    private int glideStartsThisTick;

    @Setter(AccessLevel.PACKAGE)
    private TriState glideRepeated = TriState.FALSE;

    public Flags(Transactions transactions) {
        this.sprinting = transactions.splitState(false);
        this.swimming = transactions.splitState(false);
        this.fallFlying = transactions.splitState(false);
        this.noGravity = transactions.splitState(false);
        this.pose = transactions.splitState(Pose.STANDING);
        this.sleeping = transactions.splitState(false);
    }

    public boolean sprintOverLimit() {
        return sprintChangesThisTick > SPRINT_CHANGES_PER_TICK;
    }

    public static boolean changesSprinting(PlayerCommand command) {
        PlayerCommand.Action action = command.action();
        return PlayerCommand.Action.START_SPRINTING.equals(action)
                || PlayerCommand.Action.STOP_SPRINTING.equals(action);
    }
}
