/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.motion;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.vehicle.PaddleBoat;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.input.Input;

public final class VehiclePaddle implements PacketCheck<PaddleBoat>, SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Paddle", "Paddled differently than the pressed keys")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<PaddleBoat> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PADDLE_BOAT);
    }

    @Override
    public void packet(RookPlayer player, PaddleBoat paddles) {
        if (player.vehicle().riding().isFalse()) {
            flagAndMitigate(player, MitigationLadder.PACKET, "not in a boat");
        } else if (player.vehicle().moves().rowing().rows(player.vehicle())
                && !(fits(player.keys().down(VehiclePaddle::left), paddles.left())
                        && fits(player.keys().down(VehiclePaddle::right), paddles.right()))) {
            flagAndMitigate(player, MitigationLadder.PACKET, player.keys().movementKeys());
        }
    }

    // AbstractBoat.tick sends its paddles ahead of the move
    @Override
    public void tickSimulated(RookPlayer player) {
        VehicleMoves moves = player.vehicle().moves();
        if (moves.rowing().rows(player.vehicle())
                && player.simulation().result().tick().vehicle().ticked().isTrue()
                && moves.current().sent()
                && player.vehicle().updates().count() == 0
                && moves.paddles().sentIn() != player.ticks().count()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT, "moved without sending paddles");
        }
    }

    private static boolean fits(TriState expected, boolean sent) {
        return sent ? expected.canBeTrue() : expected.canBeFalse();
    }

    // AbstractBoat.controlBoat
    private static boolean left(Input keys) {
        return keys.right() && !keys.left() || keys.forward();
    }

    private static boolean right(Input keys) {
        return keys.left() && !keys.right() || keys.forward();
    }
}
