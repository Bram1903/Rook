/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.strength;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Player.tick starts attackStrengthTicker over in the tick of the throw, whenever the server sends what is left
class StabAfterThrowTest {

    private static final int SPEAR = 0;
    private static final int PEARL = 1;
    private static final int FIRST_HOTBAR_SLOT = 36;
    private static final int CHARGE_TICKS = 5; // at the attack speed of a hand

    private final DigSession session = new DigSession(Release.V1_21_11);

    @BeforeEach
    void holdTheSpear() {
        session.hotbar(SPEAR, new ItemType(Identifier.withDefaultNamespace("iron_spear")));
        ticks(CHARGE_TICKS * 2);
    }

    @Test
    void isChargedAfterFiveTicks() {
        assertThat(chargedStab(16, CHARGE_TICKS)).isTrue();
    }

    @Test
    void isChargedAfterTheLastPearl() {
        assertThat(chargedStab(1, CHARGE_TICKS)).isTrue();
    }

    @Test
    void isNotChargedSooner() {
        assertThat(chargedStab(16, CHARGE_TICKS - 2)).isFalse();
    }

    private boolean chargedStab(int pearls, int ticks) {
        pearls(pearls);
        session.select(PEARL);
        session.session().send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.rotation(new Rotation(0.0F, 0.0F));
            use.sequence(1);
        });
        session.swing();
        ticks(3);
        pearls(pearls - 1);
        ticks(ticks - 2);

        session.select(SPEAR);
        session.session().send(Play.Serverbound.PLAYER_ACTION, stab -> {
            stab.action(PlayerAction.Action.STAB);
            stab.position(new BlockPosition(0, 0, 0));
            stab.direction(Direction.DOWN);
        });
        return session.player().attackStrength().chargedAsSent();
    }

    private void pearls(int count) {
        ItemStack stack =
                count == 0 ? ItemStack.EMPTY : session.player().user().data().itemStack(ItemType.ENDER_PEARL, count);
        session.world().confirmed(() -> session.world().setSlot(0, FIRST_HOTBAR_SLOT + PEARL, stack));
    }

    private void ticks(int count) {
        for (int tick = 0; tick < count; tick++) {
            session.tickEnd();
        }
    }
}
