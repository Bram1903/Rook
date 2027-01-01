/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.fastbreak;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InterruptedBreakTest {

    private static final BlockType GRASS = new BlockType(Identifier.withDefaultNamespace("short_grass"));
    private static final int SWORD = 0;
    private static final int PEARL = 1;
    private static final int COBWEB_TICKS = 8; // with a sword

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @BeforeEach
    void startOnACobwebBesideGrass() {
        dig.hotbar(SWORD, ItemType.NETHERITE_SWORD);
        dig.hotbar(PEARL, ItemType.ENDER_PEARL);
        dig.placed(DigSession.X + 1, DigSession.Y, DigSession.Z, GRASS);
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.COBWEB);
        lookAt(DigSession.X);
        dig.start(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.breakingTick();
        dig.abort(DigSession.X, DigSession.Y, DigSession.Z);
        dig.tickEnd();
    }

    // MultiPlayerGameMode.startDestroyBlock keeps the last block and its item where it breaks another at once
    @Test
    void goesOnWithTheItemOfTheBreakBefore() {
        breakGrassWithPearl();
        finishCobwebIn(COBWEB_TICKS);

        assertThat(dig.level(FastBreakSpeed.INFO)).isZero();
        assertThat(dig.level(FastBreakTool.INFO)).isZero();
    }

    @Test
    void flagsATickTooFew() {
        breakGrassWithPearl();
        finishCobwebIn(COBWEB_TICKS - 1);

        assertThat(dig.level(FastBreakSpeed.INFO)).isEqualTo(1);
    }

    private void breakGrassWithPearl() {
        lookAt(DigSession.X + 1);
        dig.select(PEARL);
        dig.start(DigSession.X + 1, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.swing();
        lookAt(DigSession.X);
        dig.select(SWORD);
    }

    private void lookAt(int x) {
        dig.look(DigSession.toward(x, DigSession.Y, DigSession.Z, Direction.NORTH));
        dig.tickEnd();
    }

    private void finishCobwebIn(int ticks) {
        for (int tick = 1; tick < ticks; tick++) {
            dig.breakingTick();
        }
        dig.finish(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.breakingTick();
    }
}
