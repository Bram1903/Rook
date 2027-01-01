/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.sprint;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.simulation.result.SprintConditions;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

// LocalPlayer.aiStep ends such a sprint before sendIsSprintingIfNeeded
public final class SprintStart implements PacketCheck<PlayerCommand>, SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Sprint", "Start", "Started sprinting when it is not possible")
            .alertAt(50, 200)
            .gradualMitigations()
            .withoutLastingMitigations();

    private boolean flaggedThisTick;

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        if (!PlayerCommand.Action.START_SPRINTING.equals(command.action())) {
            return;
        }
        String cause = cause(player);
        if (cause != null) {
            flagAndMitigate(player, MitigationLadder.SPRINT, cause);
            flaggedThisTick = true;
        }
    }

    @Override
    public void tickSimulated(RookPlayer player) {
        boolean started = player.flags().sprintStartedAgain().isTrue() && !flaggedThisTick;
        flaggedThisTick = false;
        if (!started) {
            return;
        }
        String cause = stopCause(player);
        if (cause != null) {
            flagAndMitigate(player, MitigationLadder.SPRINT, cause);
        }
    }

    private static @Nullable String cause(RookPlayer player) {
        if (player.effects().has(MobEffect.BLINDNESS).isTrue()) {
            return "blind";
        }
        if (player.vehicle().riding().canBeTrue()) {
            return cannotSprint(player.vehicle()) ? "riding" : null;
        }
        if (mayBeSwimming(player) || teleportedIntoWater(player)) {
            return null;
        }
        if (player.keys().down(Input::forwardImpulse).isFalse()) {
            return "not walking forward";
        }
        return player.food().enoughToSprint().isFalse() ? "too hungry" : null;
    }

    // Entity.canSprint
    private static boolean cannotSprint(Vehicle vehicle) {
        if (!vehicle.certain() || !vehicle.riding().isTrue() || vehicle.possible(0) == null) {
            return false;
        }
        EntityType type = vehicle.possible(0).type();
        return !EntityType.CAMEL.equals(type) && !EntityType.CAMEL_HUSK.equals(type) && !EntityType.PLAYER.equals(type);
    }

    // LocalPlayer.shouldStopSwimSprinting lets a swimmer on the bottom sprint on without a key
    private static boolean mayBeSwimming(RookPlayer player) {
        BlockCollision collision = player.simulation().result().tick().collision();
        TriState touchedWater = collision.water().touches();
        TriState landedInWater = collision.fluidsAfter().water().touches();
        return player.flags()
                .swimming()
                .is(true)
                .or(touchedWater)
                .or(landedInWater)
                .canBeTrue();
    }

    // Entity.updateSwimming, for a sprint the server wrote
    private static boolean teleportedIntoWater(RookPlayer player) {
        Vector3d feet = player.teleports().landed();
        if (feet == null || !player.teleports().landedThisTick()) {
            return false;
        }
        return player.world()
                .block(BlockPosition.floor(feet.x()), BlockPosition.floor(feet.y()), BlockPosition.floor(feet.z()))
                .matches(state -> Fluid.WATER.equals(state.fluidState().type()))
                .canBeTrue();
    }

    private static @Nullable String stopCause(RookPlayer player) {
        if (SprintConditions.stops(player)) {
            return "blocked by water, a wall or the pressed keys";
        }
        return SprintConditions.cannotStart(player) ? "sneaking, gliding or using an item" : null;
    }
}
