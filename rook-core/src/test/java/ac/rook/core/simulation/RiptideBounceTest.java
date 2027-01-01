/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.entity.EntitySession;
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
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// a riptide hops out of the water, and where it lands in water again LivingEntity.checkFallDamage pushes it ahead of
// LivingEntity.checkAutoSpinAttack
class RiptideBounceTest {

    private static final int HOTBAR = 36;
    private static final int TICKS_TO_CHARGE = 10;
    private static final int TARGET = 7;
    private static final Rotation DOWN = new Rotation(0.0F, 24.0F);
    private static final double GROUND = 64.0;
    private static final double START = 4.5;
    private static final double LAUNCH = 3.0 * Math.cos(Math.toRadians(24.0)); // TridentItem.releaseUsing, riptide 3
    private static final double AIR_DRAG = 0.91F;
    private static final double BOUNCE = -0.2; // LivingEntity.checkAutoSpinAttack
    private static final double CURRENT = 0.014; // Entity.WATER_FLOW_SCALE
    private static final double RISE = -0.08 * (double) 0.98F * BOUNCE;

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void theBounceTurnsTheCurrentAround() {
        assertThat(bounce(CURRENT * AIR_DRAG * BOUNCE).hasOffset()).isFalse();
    }

    @Test
    void byNoMoreThanThat() {
        assertThat(bounce(CURRENT * AIR_DRAG * BOUNCE * 2.0).hasOffset()).isTrue();
    }

    private SimulationResult bounce(double pushed) {
        chargeInWater();
        world.receive(entities.add(TARGET, EntityType.PLAYER, START, GROUND, 5.8));
        world.session().send(Play.Serverbound.PLAYER_ACTION, release -> {
            release.action(PlayerAction.Action.RELEASE_USE_ITEM);
            release.position(new BlockPosition(0, 0, 0));
            release.direction(Direction.DOWN);
        });
        double landed = START + LAUNCH;
        assertThat(move(START, GROUND, landed, true).hasOffset()).isFalse();
        return move(START + CURRENT + pushed, GROUND + RISE, landed + LAUNCH * AIR_DRAG * BOUNCE, false);
    }

    private void chargeInWater() {
        world.confirmed(() -> {
            world.block(4, 64, 4, BlockType.WATER);
            world.block(4, 64, 7, BlockType.WATER);
            world.block(5, 63, 7, BlockType.WATER); // which the other flows down to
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
            world.standAt(START, GROUND, START);
        }
        world.session().send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.rotation(DOWN);
        });
        for (int tick = 0; tick <= TICKS_TO_CHARGE; tick++) {
            move(START, GROUND, START, true);
        }
    }

    private SimulationResult move(double x, double y, double z, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, y, z));
            move.rotation(DOWN);
            move.onGround(onGround);
        });
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }
}
