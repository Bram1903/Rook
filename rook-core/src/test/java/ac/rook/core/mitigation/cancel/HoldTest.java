/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

// the hold where every position stands at one place, as on the headless platform and in a replay
class HoldTest {

    private static final long MILLISECOND = 1_000_000L;

    private final MitigationTrigger trigger = new MitigationTrigger();
    private final CheckRegistry registry = trigger.registry();
    private final PlaySession session = new PlaySession(
            Release.V26_4,
            registry,
            new ConfigHolder(RookConfig.defaults(registry)),
            ViolationListener.none(),
            trigger,
            trigger,
            true);
    private final LabelledClient client = new LabelledClient(session);

    @Test
    void anAttackUnderAnActiveAttackNeverReachesTheServerAndTheRestOfItsTickGoesOnInOrder() {
        client.move(0);
        client.attack(5);
        client.move(1);
        assertThat(toServer()).containsExactly("move 0");

        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();
        assertThat(toServer()).containsExactly("move 0", "move 1", "tick end");

        session.advanceTo(50 * MILLISECOND);
        client.attack(6);
        client.move(2);
        client.tickEnd();
        assertThat(toServer()).containsExactly("move 0", "move 1", "tick end", "move 2", "tick end");
    }

    @Test
    void cancelsAnAttackBefore261WhichIsAnInteraction() {
        PlaySession old = new PlaySession(
                Release.V1_21_4,
                registry,
                new ConfigHolder(RookConfig.defaults(registry)),
                ViolationListener.none(),
                trigger,
                trigger,
                true);
        LabelledClient oldClient = new LabelledClient(old);
        oldClient.label("attack 5", old.send(Play.Serverbound.INTERACT, interact -> {
            interact.entityId(5);
            interact.action(Interact.Action.ATTACK);
        }));
        oldClient.move(1);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        oldClient.tickEnd();

        assertThat(oldClient.named(old.toServer())).containsExactly("move 1", "tick end");
    }

    @Test
    void aTickThatStartsNoHoldIsPassedOnAtOncePacketByPacket() {
        client.move(0);
        assertThat(toServer()).containsExactly("move 0");
        client.click(1);
        assertThat(toServer()).containsExactly("move 0", "click 1");
        client.move(1);
        assertThat(toServer()).containsExactly("move 0", "click 1", "move 1");
        client.tickEnd();
        assertThat(toServer()).containsExactly("move 0", "click 1", "move 1", "tick end");
    }

    @Test
    void closesAtTheTickEnd() {
        client.swing();
        client.attack(5);
        client.move(1);
        assertThat(toServer()).isEmpty();

        client.tickEnd();
        client.move(2);

        assertThat(toServer()).containsExactly("swing", "attack 5", "move 1", "tick end", "move 2");
    }

    @Test
    void closesAheadOfLeavingPlayAndDropsWhatItCancels() {
        client.attack(5);
        trigger.atNext(Play.Serverbound.PUNCH, Mitigation.ATTACK_SHORT);
        client.swing();
        client.move(1);
        assertThat(toServer()).isEmpty();

        client.leavePlay();

        assertThat(toServer()).containsExactly("swing", "move 1", "leave play");
    }

    @Test
    void whateverACheckCancelsNeverReachesTheServer() {
        neverReachesTheServer(Mitigation.ATTACK_CANCELLED, Play.Serverbound.PLAYER_ACTION, HoldTest::stab);
        neverReachesTheServer(Mitigation.ITEM_USE_SHORT, Play.Serverbound.PLAYER_ACTION, HoldTest::letGo);
        neverReachesTheServer(
                Mitigation.INVENTORY_CLICK_SHORT,
                Play.Serverbound.PICK_ITEM_FROM_BLOCK,
                pick -> pick.position(new BlockPosition(0, 0, 0)));
        neverReachesTheServer(
                Mitigation.INVENTORY_CLICK_SHORT, Play.Serverbound.CONTAINER_BUTTON_CLICK, click -> click.buttonId(1));
        neverReachesTheServer(Mitigation.INVENTORY_CLICK_SHORT, Play.Serverbound.CONTAINER_CLICK, click -> {
            click.slot(9);
            click.containerInput(ContainerInput.PICKUP);
            click.carriedItem(HashedStack.EMPTY);
            click.changedSlots(Map.of());
        });
        neverReachesTheServer(Mitigation.MOVE_CANCELLED, Play.Serverbound.MOVE_VEHICLE, move -> {
            move.position(Vector3d.of(1.0, 2.0, 3.0));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    private <P extends ServerboundPacket> void neverReachesTheServer(
            Mitigation mitigation, PacketType<P> type, Consumer<P> action) {
        PlaySession fresh = new PlaySession(
                Release.V26_4,
                registry,
                new ConfigHolder(RookConfig.defaults(registry)),
                ViolationListener.none(),
                trigger,
                trigger,
                true);
        LabelledClient sender = new LabelledClient(fresh);
        sender.label("allowed", fresh.send(type, action));
        sender.tickEnd();
        trigger.atNext(type, mitigation);
        fresh.send(type, action);
        sender.tickEnd();

        assertThat(sender.named(fresh.toServer())).containsExactly("allowed", "tick end", "tick end");
    }

    @Test
    void aFlagClosesAMenuTheServerOpenedAsIfThePlayerHadAndNeverTheirOwnInventory() {
        trigger.atNext(Play.Serverbound.PICK_ITEM_FROM_BLOCK, Mitigation.INVENTORY_CLICK_SHORT);
        pickBlock();
        client.tickEnd();
        assertThat(closes()).isZero();

        new WorldSession(session).openChest(4);
        session.serverTick();
        trigger.atNext(Play.Serverbound.PICK_ITEM_FROM_BLOCK, Mitigation.INVENTORY_CLICK_SHORT);
        pickBlock();
        client.tickEnd();

        assertThat(closes()).isEqualTo(1);
        assertThat(session.player().inventory().menus().newest()).isNull();
    }

    private void pickBlock() {
        session.send(Play.Serverbound.PICK_ITEM_FROM_BLOCK, pick -> pick.position(new BlockPosition(0, 0, 0)));
    }

    private long closes() {
        return session.toServer().stream()
                .filter(packet ->
                        session.reads(session.player().user().data(), Play.Serverbound.CONTAINER_CLOSE, packet))
                .count();
    }

    private static void stab(PlayerAction action) {
        action.action(PlayerAction.Action.STAB);
        action.position(new BlockPosition(0, 0, 0));
        action.direction(Direction.DOWN);
    }

    private static void letGo(PlayerAction action) {
        action.action(PlayerAction.Action.RELEASE_USE_ITEM);
        action.position(new BlockPosition(0, 0, 0));
        action.direction(Direction.DOWN);
    }

    // LocalPlayer.drop takes the stack before the server hears of it
    @Test
    void aCancelledDropNeverReachesTheServerAndIsResynced() {
        trigger.atNext(Play.Serverbound.PLAYER_ACTION, Mitigation.INVENTORY_CLICK_SHORT);
        session.send(Play.Serverbound.PLAYER_ACTION, action -> {
            action.action(PlayerAction.Action.DROP_ALL_ITEMS);
            action.position(new BlockPosition(0, 0, 0));
            action.direction(Direction.DOWN);
        });
        client.tickEnd();

        assertThat(toServer()).containsExactly("tick end");
        assertThat(trigger.calls()).contains("resync inventory");
    }

    @Test
    void aMoveACheckCancelsNeverReachesTheServer() {
        trigger.atNext(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, Mitigation.MOVE_CANCELLED);
        client.move(0);
        client.move(1);
        client.tickEnd();

        assertThat(toServer()).containsExactly("move 1", "tick end");
    }

    // the labels of a move are its flags, on the ground at 1 and in the air at 0
    @Test
    void aMoveWithNoGroundBelowItReachesTheServerInTheAir() {
        client.move(0);
        client.tickEnd();
        trigger.atNext(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, Mitigation.GROUND_CLEARED);
        client.move(1);
        client.move(1);
        client.tickEnd();

        assertThat(toServer()).containsExactly("move 0", "tick end", "move 0", "move 1", "tick end");
    }

    @Test
    void aCancelledMoveTakesTheAttacksMadeFromItAndNothingElse() {
        client.attack(5);
        client.move(1);
        client.attack(6);
        client.label("let go", session.send(Play.Serverbound.PLAYER_ACTION, HoldTest::letGo));
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.MOVE_CANCELLED);
        client.tickEnd();
        assertThat(toServer()).containsExactly("attack 5", "let go", "tick end");

        client.attack(7);
        client.move(2);
        client.tickEnd();
        assertThat(toServer()).containsExactly("attack 5", "let go", "tick end", "attack 7", "move 2", "tick end");
    }

    @Test
    void whileTheTicksAreMitigatedATickWaitsForItsEndAndGoesOn() {
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.TICK_SHORT);
        client.tickEnd();
        client.move(0);
        assertThat(toServer()).containsExactly("tick end");

        client.tickEnd();

        assertThat(toServer()).containsExactly("tick end", "move 0", "tick end");
    }

    @Test
    void aTickPastTheClockNeverReachesTheServerWhileItsPongDoes() {
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.TICK_SHORT);
        client.tickEnd();
        session.externalPing(7);
        client.pong(7);
        client.move(0);
        client.attack(5);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.TICK_SHORT);
        client.tickEnd();

        assertThat(toServer()).containsExactly("tick end", "pong 7", "tick end");
    }

    private List<String> toServer() {
        return client.named(session.toServer());
    }
}
