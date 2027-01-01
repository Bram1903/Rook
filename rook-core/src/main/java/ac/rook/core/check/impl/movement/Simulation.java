/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.result.offset.OffsetDetails;
import ac.rook.core.simulation.result.offset.OffsetType;

import java.util.List;
import java.util.stream.Stream;

public final class Simulation implements SimulatedTickCheck {

    public static final List<CheckInfo> TYPES =
            Stream.of(OffsetType.values()).map(Simulation::info).toList();

    private static CheckInfo info(OffsetType type) {
        CheckInfo info = CheckInfo.of(CheckCategory.MOVEMENT, "Simulation", type.displayName(), type.description());
        return switch (type) {
            case SPEED, FLY, SPRINT, FLUID -> info.alertAt(50, 200).alertAsFamily();
            case VELOCITY -> info.alertAt(5, 10).banAt(20);
            default -> info.alertAt(3, 10);
        };
    }

    public static CheckInfo type(OffsetType type) {
        return TYPES.get(type.ordinal());
    }

    @Override
    public void tickSimulated(RookPlayer player) {
        SimulationResult result = player.simulation().result();
        boolean endsUse = player.simulation().config().preventNoSlow()
                && serverOnlyUse(player.inventory().usingItem());
        if (result.impossible()
                && !player.unloadedChunkLimit().cancels(player.checks().nanos())) {
            OffsetDetails offset = result.details();
            flagAndMitigate(player, MitigationLadder.MOVEMENT, type(offset.type()), offset.details());
            endsUse |= offset.type() == OffsetType.NO_SLOW;
        }
        if (endsUse) {
            player.mitigations().endItemUse(type(OffsetType.NO_SLOW));
        }
    }

    private static boolean serverOnlyUse(UsingItem usingItem) {
        return (usingItem.mayHaveEnded() || usingItem.usedOnServerOnly()) && !usingItem.endedByServer();
    }
}
