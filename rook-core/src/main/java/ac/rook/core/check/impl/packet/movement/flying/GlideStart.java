/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.flying;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.glide.GlideConditions;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class GlideStart implements PacketCheck<PlayerCommand>, SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Glide", "Start", "Started gliding when it is not possible")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean flaggedThisTick;

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        if (!PlayerCommand.Action.START_FALL_FLYING.equals(command.action())) {
            return;
        }
        String cause = new GlideConditions(player).cause();
        if (cause == null && alreadyGlides(player)) {
            cause = "already gliding";
        }
        if (cause != null) {
            flagAndMitigate(player, MitigationLadder.GLIDE, MitigationLadder.MOVEMENT, cause);
            flaggedThisTick = true;
        }
    }

    @Override
    public void tickSimulated(RookPlayer player) {
        boolean started = player.flags().glideStartsThisTick() > 0 && !flaggedThisTick;
        flaggedThisTick = false;
        SimulationResult result = player.simulation().result();
        if (!started || !result.checked() || !predictable(result.tick())) {
            return;
        }
        String cause = cause(result.tick(), player.user().protocol());
        if (cause != null) {
            flagAndMitigate(player, MitigationLadder.GLIDE, MitigationLadder.MOVEMENT, cause);
        }
    }

    // LocalPlayer.aiStep and Player.tryToStartFallFlying
    private static @Nullable String cause(Tick tick, Protocol protocol) {
        if (tick.previous().onGround()) {
            return "on the ground";
        }
        if (!tick.keys().mayHoldJump()) {
            return "jump key not pressed";
        }
        if (!tick.previousKeys().mayReleaseJump()) {
            return "jump key not pressed again";
        }
        if (tick.collision().climbable().before().isTrue()) {
            return "climbing";
        }
        boolean lavaStops = protocol.isAtLeast(Release.V26_3);
        boolean inLiquid = tick.collision().water().touches().isTrue()
                || lavaStops && tick.collision().lava().touches().isTrue();
        return inLiquid ? "in a liquid" : null;
    }

    // the engine knows where a ladder may have ended the glide with no packet
    private static boolean alreadyGlides(RookPlayer player) {
        return player.flags().glideRepeated().isTrue()
                && player.simulation().result().tick().flight().fallFlying().isTrue();
    }

    private static boolean predictable(Tick tick) {
        return tick.mover() == Mover.PLAYER
                && !tick.spawn().newPlayer()
                && !tick.teleports().teleported()
                && !tick.teleports().wasTeleported()
                && !tick.vehicle().dismounted()
                && tick.otherCamera().isFalse()
                && tick.spin().launch().isFalse()
                && tick.collision().pushed().isZero();
    }
}
