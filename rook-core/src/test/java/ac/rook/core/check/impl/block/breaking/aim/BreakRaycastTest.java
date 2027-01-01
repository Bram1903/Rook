/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.aim;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BreakRaycastTest {

    private static final BlockType SNOW = new BlockType(Identifier.withDefaultNamespace("snow_block"));
    private static final int SWORD = 0;
    private static final int SHOVEL = 1;
    private static final int PEARL = 2;

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @BeforeEach
    void standBeforeSnow() {
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, SNOW);
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z + 1, SNOW);
        dig.hotbar(SWORD, ItemType.NETHERITE_SWORD);
        dig.hotbar(SHOVEL, new ItemType(Identifier.withDefaultNamespace("netherite_shovel")));
        dig.hotbar(PEARL, ItemType.ENDER_PEARL);
        dig.look(DigSession.toward(DigSession.X, DigSession.Y, DigSession.Z + 1, Direction.NORTH)); // through both
        dig.tickEnd();
        dig.start(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.breakingTick();
    }

    // MultiPlayerGameMode.startDestroyBlock breaks it at once with the item just selected, and sends no slot
    @Test
    void allowsTheBlockBehindOneBrokenWithAnUnsentSlot() {
        dig.select(SHOVEL);
        breakBehind();

        assertThat(dig.level(BreakRaycast.INFO)).isZero();
    }

    @Test
    void flagsTheBlockBehindOneThatNoSlotBroke() {
        breakBehind();

        assertThat(dig.level(BreakRaycast.INFO)).isEqualTo(1);
    }

    @Test
    void flagsTheBlockBehindOneThatTheSlotCannotBreak() {
        dig.select(PEARL);
        breakBehind();

        assertThat(dig.level(BreakRaycast.INFO)).isEqualTo(1);
    }

    private void breakBehind() {
        dig.start(DigSession.X, DigSession.Y, DigSession.Z + 1, Direction.NORTH);
        dig.breakingTick();
    }
}
