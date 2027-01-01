/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryEarlyTest {

    private static final ItemType SPEAR = new ItemType(Identifier.withDefaultNamespace("iron_spear"));
    private static final int SWORD_SLOT = 0;
    private static final int SPEAR_SLOT = 1;
    private static final int EMPTY_SLOT = 9;

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @BeforeEach
    void startToBreak() {
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.STONE);
        dig.hotbar(SWORD_SLOT, ItemType.NETHERITE_SWORD);
        dig.hotbar(SPEAR_SLOT, SPEAR);
        dig.look(DigSession.AT_DIRT);
        dig.tickEnd();
        dig.start(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.breakingTick();
    }

    // Minecraft.continueAttack stops no break with a spear in the hand, and does not run with a screen open
    @Test
    void allowsClicksBehindTheOneThatTookTheSpearFromTheHand() {
        openWithSpear();
        click();

        assertThat(dig.level(InventoryEarly.INFO)).isZero();
    }

    @Test
    void flagsAClickOnceTheInventoryWasClosed() {
        openWithSpear();
        dig.session().send(Play.Serverbound.CONTAINER_CLOSE, close -> close.containerId(0));
        dig.tickEnd();
        click();

        assertThat(dig.level(InventoryEarly.INFO)).isEqualTo(1);
    }

    @Test
    void flagsAClickOverABreakWithoutASpear() {
        dig.tickEnd();
        click();

        assertThat(dig.level(InventoryEarly.INFO)).isEqualTo(1);
    }

    private void openWithSpear() {
        dig.select(SPEAR_SLOT);
        dig.tickEnd();
        dig.session().send(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.slot(EMPTY_SLOT);
            click.button(SPEAR_SLOT);
            click.containerInput(ContainerInput.SWAP);
            click.changedSlots(Map.of());
            click.carriedItem(HashedStack.EMPTY);
        });
        dig.tickEnd();
        dig.tickEnd();
    }

    private void click() {
        dig.session().send(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.slot(EMPTY_SLOT + 1);
            click.containerInput(ContainerInput.PICKUP);
            click.changedSlots(Map.of());
            click.carriedItem(HashedStack.EMPTY);
        });
        dig.tickEnd();
    }
}
