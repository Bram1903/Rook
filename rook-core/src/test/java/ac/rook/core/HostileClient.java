/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

// what a client may do to the blocks, entities and slots near it, in any order and with any number
final class HostileClient {

    private static final int ACTIONS = 11;
    private static final List<PlayerCommand.Action> COMMANDS = List.of(
            PlayerCommand.Action.STOP_SLEEPING,
            PlayerCommand.Action.START_SPRINTING,
            PlayerCommand.Action.STOP_SPRINTING,
            PlayerCommand.Action.START_RIDING_JUMP,
            PlayerCommand.Action.STOP_RIDING_JUMP,
            PlayerCommand.Action.OPEN_INVENTORY,
            PlayerCommand.Action.START_FALL_FLYING);

    private final Random random;
    private final GameData data;
    private int sequence;

    HostileClient(Random random, Release release) {
        this.random = random;
        this.data = HeadlessProtocol.data(release);
    }

    // null where the release has no such packet
    byte @Nullable [] packet(PlaySession session, int ownId) {
        return switch (random.nextInt(18)) {
            case 0, 1 ->
                written(session, Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
                    move.position(near());
                    move.rotation(look());
                    move.onGround(random.nextBoolean());
                });
            case 2 -> written(session, Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(near()));
            case 3 -> written(session, Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(look()));
            case 4, 5 ->
                written(session, Play.Serverbound.USE_ITEM_ON, use -> {
                    use.hand(hand());
                    use.hitResult(BlockHitResult.of(block(), direction(), cursor())
                            .withInside(random.nextBoolean())
                            .withWorldBorderHit(random.nextInt(8) == 0));
                    use.sequence(sequence++);
                });
            case 6 ->
                written(session, Play.Serverbound.USE_ITEM, use -> {
                    use.hand(hand());
                    use.rotation(look());
                    use.sequence(sequence++);
                });
            case 7, 8 ->
                written(session, Play.Serverbound.PLAYER_ACTION, digging -> {
                    digging.action(PlayerAction.Action.START_DESTROY_BLOCK);
                    digging.position(block());
                    digging.direction(direction());
                    digging.sequence(sequence++);
                });
            case 9 -> written(session, Play.Serverbound.ATTACK, attack -> attack.entityId(entity(ownId)));
            case 10 ->
                written(session, Play.Serverbound.INTERACT, interact -> {
                    Interact.Action[] actions = Interact.Action.values();
                    interact.entityId(entity(ownId));
                    interact.action(actions[random.nextInt(actions.length)]);
                    interact.position(Vector3d.of(random.nextDouble(), random.nextDouble(), random.nextDouble()));
                    interact.hand(hand());
                });
            case 11 -> written(session, Play.Serverbound.SET_CARRIED_ITEM, slot -> slot.slot(random.nextInt(-1, 12)));
            case 12, 13 ->
                written(session, Play.Serverbound.CONTAINER_CLICK, click -> {
                    ContainerInput[] inputs = ContainerInput.values();
                    click.containerId(random.nextInt(3));
                    click.slot(slot());
                    click.button(random.nextInt(-1, 12));
                    click.containerInput(inputs[random.nextInt(inputs.length)]);
                    click.changedSlots(Map.of(slot(), HashedStack.EMPTY));
                    click.carriedItem(HashedStack.EMPTY);
                });
            case 14 ->
                written(session, Play.Serverbound.SET_CREATIVE_MODE_SLOT, creative -> {
                    creative.slot(slot());
                    creative.item(ItemStack.EMPTY);
                });
            case 15 ->
                written(session, Play.Serverbound.MOVE_VEHICLE, move -> {
                    move.position(near());
                    move.rotation(look());
                    move.onGround(random.nextBoolean());
                });
            case 16 ->
                written(session, Play.Serverbound.PLAYER_COMMAND, command -> {
                    command.entityId(random.nextInt(4) == 0 ? entity(ownId) : ownId);
                    command.action(COMMANDS.get(random.nextInt(COMMANDS.size())));
                    command.data(random.nextInt(-1, 102));
                });
            default ->
                written(
                        session,
                        Play.Serverbound.PLAYER_INPUT,
                        input -> input.input(Input.EMPTY
                                .withForward(random.nextBoolean())
                                .withJump(random.nextBoolean())
                                .withShift(random.nextBoolean())
                                .withSprint(random.nextBoolean())));
        };
    }

    private <P extends ServerboundPacket> byte @Nullable [] written(
            PlaySession session, PacketType<P> type, Consumer<P> fields) {
        if (data.packetId(type) < 0) {
            return null;
        }
        byte[] packet = session.written(type, fields);
        if (type.equals(Play.Serverbound.PLAYER_ACTION)) {
            packet[1] = (byte) random.nextInt(ACTIONS); // the ids differ with the release
        }
        byte[] changed = random.nextInt(8) == 0 ? withOtherBytes(random, packet) : packet;
        return session.reads(data, type, changed) ? changed : null;
    }

    static byte[] withOtherBytes(Random random, byte[] packet) {
        byte[] changed = packet.clone();
        for (int change = 0; change < 2 && changed.length > 1; change++) {
            changed[1 + random.nextInt(changed.length - 1)] = (byte) random.nextInt();
        }
        return changed;
    }

    private Vector3d near() {
        return Vector3d.of(random.nextDouble(-1.0, 2.0), 64.0 + random.nextInt(3) / 2.0, random.nextDouble(-1.0, 2.0));
    }

    private Rotation look() {
        return new Rotation(random.nextFloat(-180.0F, 180.0F), random.nextFloat(-90.0F, 90.0F));
    }

    private BlockPosition block() {
        return new BlockPosition(random.nextInt(-3, 5), random.nextInt(61, 68), random.nextInt(-3, 5));
    }

    private Direction direction() {
        Direction[] directions = Direction.values();
        return directions[random.nextInt(directions.length)];
    }

    private Vector3f cursor() {
        return new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
    }

    private InteractionHand hand() {
        return random.nextInt(3) == 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private int entity(int ownId) {
        int id = random.nextInt(-1, HostileServer.ENTITIES + 2);
        return id == 0 ? ownId : id;
    }

    private int slot() {
        return random.nextInt(10) == 0 ? -999 : random.nextInt(-2, 95);
    }
}
