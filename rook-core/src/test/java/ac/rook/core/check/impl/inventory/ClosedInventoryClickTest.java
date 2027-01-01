/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory;

import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ClosedInventoryClickTest {

    private static final int OUTSIDE = -999;
    private static final int SLOT = 13;
    private static final HashedStack CRYSTAL = HashedStack.of(ItemType.END_CRYSTAL, 1);

    private final InventoryCheckSession session = new InventoryCheckSession(Release.V1_21_11);

    @BeforeEach
    void startWithNothingOpen() {
        rotate(10.0F);
        session.tickEnd();
    }

    @Test
    void aDoubleClickWithNothingOpenNeverReachesTheServerAndOpensNothing() {
        doubleClick();

        assertThat(session.toServer()).doesNotContain("double click");
        assertThat(flagsRotating()).isFalse();
    }

    @Test
    void neitherDoesADragWithAnEmptyCursor() {
        click("start", ContainerInput.QUICK_CRAFT, 0, OUTSIDE, Map.of(), HashedStack.EMPTY);
        click("slot", ContainerInput.QUICK_CRAFT, 1, SLOT, Map.of(), HashedStack.EMPTY);
        click("end", ContainerInput.QUICK_CRAFT, 2, OUTSIDE, Map.of(), HashedStack.EMPTY);

        assertThat(session.toServer()).doesNotContain("start", "slot", "end");
        assertThat(flagsRotating()).isFalse();
    }

    @Test
    void aRealClickBehindItOpensTheInventory() {
        doubleClick();
        swapToOffHand();

        assertThat(session.toServer()).contains("swap");
        assertThat(flagsRotating()).isTrue();
    }

    @Test
    void oneInAnInventoryThatIsOpenChangesNothing() {
        swapToOffHand();
        doubleClick();

        assertThat(session.toServer()).contains("swap", "double click");
        assertThat(flagsRotating()).isTrue();
    }

    @Test
    void oneThatMovesAnItemOpensTheInventory() {
        click("carries", ContainerInput.PICKUP_ALL, 0, SLOT, Map.of(), CRYSTAL);
        assertThat(session.toServer()).contains("carries");
        assertThat(flagsRotating()).isTrue();
    }

    @Test
    void soDoesOneThatChangesASlot() {
        click("changes", ContainerInput.PICKUP_ALL, 0, SLOT, Map.of(SLOT, CRYSTAL), HashedStack.EMPTY);
        assertThat(session.toServer()).contains("changes");
        assertThat(flagsRotating()).isTrue();
    }

    @Test
    void anEmptyClickOfAnotherKindOpensTheInventory() {
        click("pickup", ContainerInput.PICKUP, 0, SLOT, Map.of(), HashedStack.EMPTY);
        assertThat(session.toServer()).contains("pickup");
        assertThat(flagsRotating()).isTrue();
    }

    @Test
    void oneNoScreenSendsStillFlags() {
        click("button", ContainerInput.PICKUP_ALL, 5, SLOT, Map.of(), HashedStack.EMPTY);
        assertThat(session.flags()).hasSize(1);

        click("no slot", ContainerInput.PICKUP_ALL, 0, 99, Map.of(), HashedStack.EMPTY);
        assertThat(session.flags()).hasSize(2);
    }

    @Test
    void aDoubleClickAheadOfACloseItHasNotSeenReachesTheServer() {
        click("pickup", ContainerInput.PICKUP, 0, SLOT, Map.of(), HashedStack.EMPTY);
        int[] closed = session.serverTick(() -> session.sendToClient(Play.Clientbound.CONTAINER_CLOSE, _ -> {}));
        doubleClick();
        session.receive(closed);

        assertThat(session.toServer()).contains("double click");
    }

    private void doubleClick() {
        click("double click", ContainerInput.PICKUP_ALL, 0, SLOT, Map.of(), HashedStack.EMPTY);
    }

    private void swapToOffHand() {
        click("swap", ContainerInput.SWAP, 40, SLOT, Map.of(), HashedStack.EMPTY);
    }

    private void click(
            String label,
            ContainerInput input,
            int button,
            int slot,
            Map<Integer, HashedStack> changed,
            HashedStack carried) {
        session.send(label, Play.Serverbound.CONTAINER_CLICK, click -> {
            click.containerId(InventoryMenu.CONTAINER_ID);
            click.containerInput(input);
            click.button(button);
            click.slot(slot);
            click.changedSlots(changed);
            click.carriedItem(carried);
        });
    }

    private boolean flagsRotating() {
        session.tickEnd();
        int before = session.flags().size();
        rotate(20.0F);
        session.tickEnd();
        return session.flags().size() > before;
    }

    private void rotate(float yaw) {
        session.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(yaw, 0.0F)));
    }
}
