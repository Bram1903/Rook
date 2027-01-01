/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.order;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BreakItemTest {

    private static final BlockType SNOW = new BlockType(Identifier.withDefaultNamespace("snow_block"));
    private static final int SPEAR = 0;
    private static final int SHOVEL = 1;
    private static final int PEARL = 2;

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @BeforeEach
    void breakSnowWithASpear() {
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, SNOW);
        dig.hotbar(SPEAR, new ItemType(Identifier.withDefaultNamespace("iron_spear")));
        dig.hotbar(SHOVEL, new ItemType(Identifier.withDefaultNamespace("netherite_shovel")));
        dig.hotbar(PEARL, ItemType.ENDER_PEARL);
        dig.startBreak();
    }

    // MultiPlayerGameMode.startDestroyBlock breaks it at once with the item just selected, and sends no slot
    @Test
    void allowsABlockBrokenWithAnUnsentSlot() {
        dig.select(SHOVEL);
        dig.tickEnd();

        assertThat(dig.level(BreakItem.INFO)).isZero();
    }

    @Test
    void flagsASlotThatCannotBreakTheBlock() {
        dig.select(PEARL);
        dig.tickEnd();

        assertThat(dig.level(BreakItem.INFO)).isEqualTo(1);
    }

    @Test
    void flagsABlockWithNoOtherSlot() {
        dig.tickEnd();

        assertThat(dig.level(BreakItem.INFO)).isEqualTo(1);
    }
}
