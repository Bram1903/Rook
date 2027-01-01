/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// TridentItem.releaseUsing moves the player up ahead of the tick, and Entity.move takes the launch with the cobweb
class RiptideInCobwebTest {

    private static final int HOTBAR = 36;
    private static final int TICKS_TO_CHARGE = 10;
    private static final Rotation UP = new Rotation(0.0F, -90.0F);
    private static final double GROUND = 64.0;
    private static final double HOP = 1.1999999F * (double) 0.05F; // WebBlock.entityInside

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @BeforeEach
    void chargeInCobweb() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.block(0, 64, 0, BlockType.COBWEB);
            world.block(0, 65, 0, BlockType.WATER);
            world.setSlot(
                    0,
                    HOTBAR,
                    world.player()
                            .user()
                            .data()
                            .itemStack(ItemType.TRIDENT, 1)
                            .with(DataComponentType.ENCHANTMENTS, ItemEnchantments.of(Map.of(Enchantment.RIPTIDE, 3))));
        });
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(0.5, GROUND, 0.5);
        }
        world.session().send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.rotation(UP);
        });
        for (int tick = 0; tick <= TICKS_TO_CHARGE; tick++) {
            move(GROUND, true);
        }
        world.session().send(Play.Serverbound.PLAYER_ACTION, release -> {
            release.action(PlayerAction.Action.RELEASE_USE_ITEM);
            release.position(new BlockPosition(0, 0, 0));
            release.direction(Direction.DOWN);
        });
    }

    @Test
    void theCobwebSlowsTheHop() {
        assertThat(move(GROUND + HOP, false).hasOffset()).isFalse();
    }

    @Test
    void theCobwebTakesTheLaunch() {
        assertThat(move(GROUND + 3.0 * 0.05, false).hasOffset()).isTrue();
    }

    private SimulationResult move(double y, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, y, 0.5));
            move.rotation(UP);
            move.onGround(onGround);
        });
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }
}
