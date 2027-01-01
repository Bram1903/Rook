/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.PlaySession;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

public final class DigSession {

    public static final double EYE = 1.62;
    public static final int X = 0;
    public static final int Y = 64;
    public static final int Z = 2;
    public static final Rotation AT_DIRT = toward(X, Y, Z, Direction.NORTH);
    public static final Rotation AWAY = new Rotation(0.0F, -90.0F);

    private static final int FIRST_HOTBAR_SLOT = 36;

    private final Release release;
    private final WorldSession world;
    private int sequence;

    public DigSession(Release release) {
        this.release = release;
        this.world = new WorldSession(release);
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        standAt(0.5, 64.0, 0.5);
    }

    public RookPlayer player() {
        return world.player();
    }

    public PlaySession session() {
        return world.session();
    }

    public WorldSession world() {
        return world;
    }

    public void standAt(double x, double y, double z) {
        session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, y, z));
            move.rotation(new Rotation(0.0F, 0.0F));
            move.onGround(true);
        });
        session().tickEnd();
    }

    public void placed(int x, int y, int z, BlockType type) {
        world.confirmed(() -> world.block(x, y, z, type));
    }

    public void acked() {
        int acked = sequence;
        world.confirmed(() -> session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, ack -> ack.sequence(acked)));
    }

    public void start(int x, int y, int z, Direction face) {
        action(PlayerAction.Action.START_DESTROY_BLOCK, x, y, z, face);
    }

    public void finish(int x, int y, int z, Direction face) {
        action(PlayerAction.Action.STOP_DESTROY_BLOCK, x, y, z, face);
    }

    public void abort(int x, int y, int z) {
        action(PlayerAction.Action.ABORT_DESTROY_BLOCK, x, y, z, Direction.DOWN);
    }

    public void hotbar(int index, ItemType item) {
        ItemStack stack = player().user().data().itemStack(item, 1);
        world.confirmed(() -> world.setSlot(0, FIRST_HOTBAR_SLOT + index, stack));
    }

    public void select(int index) {
        session().send(Play.Serverbound.SET_CARRIED_ITEM, packet -> packet.slot(index));
    }

    public void use(int x, int y, int z, Direction face) {
        int sent = ++sequence;
        session().send(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(BlockHitResult.of(new BlockPosition(x, y, z), face, new Vector3f(0.5F, 0.5F, 0.5F)));
            packet.sequence(sent);
        });
    }

    public void swing() {
        session().swing(release);
    }

    public void look(Rotation rotation) {
        session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> {
            move.rotation(rotation);
            move.onGround(true);
        });
    }

    public void tickEnd() {
        session().tickEnd();
    }

    public void startBreak() {
        look(AT_DIRT);
        start(X, Y, Z, Direction.NORTH);
        swing();
        tickEnd();
    }

    public void breakingTick() {
        swing();
        tickEnd();
    }

    public void breakIn(int ticks) {
        startBreak();
        for (int tick = 1; tick < ticks; tick++) {
            if (tick == ticks - 1) {
                finish(X, Y, Z, Direction.NORTH);
            }
            breakingTick();
        }
    }

    public boolean cancels(MitigationType type) {
        return player().mitigations().active(type, player().checks().nanos());
    }

    public static Rotation toward(int x, int y, int z, Direction face) {
        double dx = x + 0.5 + face.stepX() * 0.5 - 0.5;
        double dy = y + 0.5 + face.stepY() * 0.5 - (64.0 + EYE);
        double dz = z + 0.5 + face.stepZ() * 0.5 - 0.5;
        float yaw = (float) Math.toDegrees(-Math.atan2(dx, dz));
        float pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return new Rotation(yaw, pitch);
    }

    public int level(CheckInfo check) {
        RookPlayer player = player();
        CheckRegistry registry = CheckRegistry.standard();
        for (int index = 0; index < registry.infos().size(); index++) {
            if (registry.info(index) == check) {
                return player.violations().level(index, player.checks().nanos());
            }
        }
        throw new IllegalArgumentException("Not a standard check: " + check);
    }

    private void action(PlayerAction.Action action, int x, int y, int z, Direction face) {
        int sent = ++sequence;
        session().send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(action);
            packet.position(new BlockPosition(x, y, z));
            packet.direction(face);
            packet.sequence(sent);
        });
    }
}
