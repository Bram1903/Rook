/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.hero;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// Hero's Anchor Optimizer swaps an anchor that will explode for a fake one: as solid, and a block may replace it
class HerosAnchorOptimizerTest {

    private static final int HOTBAR = 36;
    private static final int X = 5;
    private static final int Y = 64;
    private static final int Z = 5;
    private static final Set<String> FAMILIES = Set.of("Simulation", "Place", "Swing");
    private static final Rotation DOWN = new Rotation(0.0F, 90.0F);
    private static final Rotation AT_SIDE = new Rotation(90.0F, 75.0F);

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private int sequence;

    @BeforeEach
    void anchor() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.BLOCK_UPDATE, update -> {
                update.position(new BlockPosition(X, Y, Z));
                update.blockState(world.chunks().state(BlockType.RESPAWN_ANCHOR).with(BlockProperty.CHARGES, 1));
            });
            world.setSlot(0, HOTBAR, world.player().user().data().itemStack(ItemType.STONE, 64));
        });
    }

    @Test
    void aBlockInPlaceOfTheFakeAnchorHoldsThePlayer() {
        world.standAt(X + 0.5, Y + 1.0, Z + 0.5);
        stay(3);
        click(Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F));
        stay(1);
        click(Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F));
        stay(1);
        sendBlock(BlockType.AIR, 1);
        stay(2);
        sendBlock(BlockType.STONE, 2);
        stay(2);
        assertThat(flagged()).isEmpty();
    }

    @Test
    void aFakeAnchorIsAsSolidAsTheOneItReplaced() {
        world.standAt(X + 1.3, Y, Z + 0.5);
        move(X + 1.3, Y, AT_SIDE);
        click(Direction.EAST, new Vector3f(1.0F, 0.5005279F, 0.5F));
        move(X + 1.2, Y, AT_SIDE);
        assertThat(flagged()).containsExactly("Simulation (Phase)");
    }

    private void stay(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            world.confirmed(() -> {});
            move(X + 0.5, Y + 1.0, DOWN);
        }
    }

    private void move(double x, double y, Rotation rotation) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, y, Z + 0.5));
            move.rotation(rotation);
            move.onGround(true);
        });
        world.session().tickEnd();
    }

    private void click(Direction face, Vector3f at) {
        int sent = ++sequence;
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(new BlockPosition(X, Y, Z), face, at));
            use.sequence(sent);
        });
        world.session().swing(Release.V1_21_11);
    }

    private void sendBlock(BlockType type, int acked) {
        world.confirmed(() -> {
            world.block(X, Y, Z, type);
            world.session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, ack -> ack.sequence(acked));
        });
    }

    private List<String> flagged() {
        List<CheckInfo> checks = CheckRegistry.standard().infos();
        List<String> flagged = new ArrayList<>();
        for (int index = 0; index < checks.size(); index++) {
            CheckInfo check = checks.get(index);
            int level = world.player()
                    .violations()
                    .level(index, world.player().checks().nanos());
            if (level > 0 && FAMILIES.contains(check.family())) {
                flagged.add(check.name());
            }
        }
        return flagged;
    }
}
