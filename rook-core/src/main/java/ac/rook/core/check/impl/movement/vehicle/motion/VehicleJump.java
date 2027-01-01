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
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.move.input.JumpCharge;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class VehicleJump implements PacketCheck<PlayerCommand> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Jump", "Made an impossible jump on a mount")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    private static final Set<EntityType> NEVER_JUMP =
            Set.of(EntityType.PIG, EntityType.STRIDER, EntityType.HAPPY_GHAST); // PlayerRideableJumping

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        String cause = cause(player.vehicle(), command);
        if (cause != null) {
            flagAndMitigate(player, MitigationLadder.PACKET, MitigationLadder.MOVEMENT, cause);
        }
    }

    private static @Nullable String cause(Vehicle vehicle, PlayerCommand command) {
        if (PlayerCommand.Action.STOP_RIDING_JUMP.equals(command.action())) {
            return "sent a jump stop, which vanilla never sends";
        }
        if (!PlayerCommand.Action.START_RIDING_JUMP.equals(command.action())) {
            return command.data() == 0 ? null : "power " + command.data() + " on a command without jump power";
        }
        if (!JumpCharge.isPossible(command.data())) {
            return "power " + command.data() + " is not possible";
        }
        if (!mayJump(vehicle)) {
            return "the vehicle cannot jump";
        }
        return vehicle.moves().jumpCharge().tooStrong()
                ? "power " + command.data() + " after charging too short"
                : null;
    }

    private static boolean mayJump(Vehicle vehicle) {
        return vehicle.any(ridden -> ridden != null && !NEVER_JUMP.contains(ridden.type()) && !ridden.boatOrMinecart());
    }
}
