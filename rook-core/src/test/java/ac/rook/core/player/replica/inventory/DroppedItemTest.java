/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.player.action.attack.AttackSession;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DroppedItemTest {

    private final AttackSession session = new AttackSession(Release.V1_21_11);

    @BeforeEach
    void standNextToAnother() {
        session.addPlayer(AttackSession.TARGET, 0.4, 64.6, 0.0);
    }

    // ServerPlayer.drop sends no slot for what the client removed itself
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 5})
    void whoDroppedASpearHitsWithTheHand(int ticksLater) {
        hold(ItemType.IRON_SPEAR, 1);
        drop();
        tickEnd(ticksLater);
        EntityHit hit = session.attackLooking(AttackSession.EAST);
        assertThat(hit.tooClose()).isFalse();
    }

    @Test
    void theReachOfADroppedSpearIsGone() {
        hold(ItemType.IRON_SPEAR, 1);
        double withSpear = session.attackLooking(AttackSession.EAST).maxDistance();
        drop();
        tickEnd(3);
        assertThat(session.attackLooking(AttackSession.EAST).maxDistance()).isLessThan(withSpear);
    }

    // MultiPlayerGameMode.tick sends another selected slot at the start of the next tick
    @Test
    void aDropIsCertainOnceTheNextTickSentNoOtherSlot() {
        hold(ItemType.DIRT, 5);
        drop();
        drop();
        tickEnd(1);
        assertThat(selected().predicted()).isTrue();
        drop();
        tickEnd(2);
        assertThat(selected().predicted()).isFalse();
        assertThat(selected().possible(0).count()).isEqualTo(2);
    }

    @Test
    void aDropMayBeFromTheSlotSentBehindIt() {
        hold(ItemType.DIRT, 1);
        drop();
        tickEnd(1);
        session.session().send(Play.Serverbound.SET_CARRIED_ITEM, (SetCarriedItem packet) -> packet.slot(1));
        tickEnd(3);
        session.session().send(Play.Serverbound.SET_CARRIED_ITEM, (SetCarriedItem packet) -> packet.slot(0));
        tickEnd(1);
        assertThat(selected().isEmpty()).isEqualTo(TriState.UNKNOWN);
    }

    private SlotContents selected() {
        return session.player().inventory().selected();
    }

    private void hold(ItemType type, int count) {
        session.world()
                .confirmed(() -> session.world()
                        .setSlot(
                                0,
                                InventorySession.HOTBAR,
                                session.player().user().data().itemStack(type, count)));
    }

    private void drop() {
        session.session().send(Play.Serverbound.PLAYER_ACTION, (PlayerAction packet) -> {
            packet.action(PlayerAction.Action.DROP_ITEM);
            packet.position(new BlockPosition(0, 0, 0));
            packet.direction(Direction.DOWN);
        });
    }

    private void tickEnd(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            session.session().tickEnd();
        }
    }
}
