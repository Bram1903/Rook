/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PendingSlotLimitTest {

    private static final ItemType APPLE = new ItemType(Identifier.withDefaultNamespace("apple"));
    private static final int HOTBAR = 36;
    private static final int SERVER_SLOT = 3;

    private final LimitLog log = new LimitLog();
    private final WorldSession world = session();
    private final PlaySession session = world.session();

    @Test
    void aUseOfAnotherSlotThanTheServerSelectedIsCancelled() {
        world.serverTick(this::selectOnServer);

        assertThat(useReachesTheServer(InteractionHand.MAIN_HAND)).isFalse();
        assertThat(log.alerted()).containsExactly("SLOT_DESYNC ITEM_USE the server changed the slot");
    }

    @Test
    void theOffHandDoesNotDependOnTheSlot() {
        world.serverTick(this::selectOnServer);

        assertThat(useReachesTheServer(InteractionHand.OFF_HAND)).isTrue();
        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aClientThatReceivedTheSlotUsesIt() {
        world.confirmed(this::selectOnServer);
        session.send(Play.Serverbound.SET_CARRIED_ITEM, packet -> packet.slot(SERVER_SLOT));

        assertThat(useReachesTheServer(InteractionHand.MAIN_HAND)).isTrue();
        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aBlockIsOnlyCancelledWhereTheServerWouldEat() {
        world.serverTick(this::selectOnServer);
        assertThat(placementReachesTheServer()).isTrue();
        session.tickEnd();

        world.serverTick(() -> setItem(SERVER_SLOT, APPLE));
        assertThat(placementReachesTheServer()).isFalse();
        assertThat(log.alerted()).containsExactly("SLOT_DESYNC BLOCK_PLACE the server changed the slot");
    }

    private void selectOnServer() {
        session.sendToClient(Play.Clientbound.SET_HELD_SLOT, packet -> packet.slot(SERVER_SLOT));
    }

    private void setItem(int slot, ItemType type) {
        world.setSlot(0, HOTBAR + slot, session.player().user().data().itemStack(type, 1));
    }

    private boolean useReachesTheServer(InteractionHand hand) {
        return reachesTheServer(() -> session.send(Play.Serverbound.USE_ITEM, packet -> {
            packet.hand(hand);
            packet.sequence(1);
            packet.rotation(new Rotation(0.0F, 0.0F));
        }));
    }

    private boolean placementReachesTheServer() {
        return reachesTheServer(() -> session.send(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(
                    BlockHitResult.of(new BlockPosition(1, 64, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
            packet.sequence(1);
        }));
    }

    private boolean reachesTheServer(Runnable sent) {
        int before = session.toServer().size();
        sent.run();
        session.tickEnd();
        return session.toServer().size() == before + 2;
    }

    private WorldSession session() {
        CheckRegistry registry = new CheckRegistry(List.of());
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        return new WorldSession(
                new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true));
    }
}
