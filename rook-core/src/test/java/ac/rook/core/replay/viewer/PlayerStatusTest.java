/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.status.PlayerStatus;
import ac.rook.core.replay.scene.status.effect.EffectTime;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.world.player.inventory.RecordedItem;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerStatusTest {

    private static final int INVENTORY_SIZE = 46;
    private static final int FIRST_HOTBAR_SLOT = 36;

    @TempDir
    private Path folder;

    // a client describes what it clicked by hashes, which name no value
    @Test
    void showsWhatOfAnItemIsUnknown() throws IOException {
        RecordedConnection viewer = new RecordedConnection(folder, Release.V1_21_11);
        viewer.loginIntoPlay(Release.V1_21_11);

        PlayerStatus status = status(TestReplay.open(folder, viewer, PlayerStatusTest::clickAnItemNobodySaw));

        assertThat(status.vitals()).isEmpty();
        assertThat(status.inventory().slot(1)).isEqualTo(RecordedItem.NONE);
        RecordedItem clicked = status.inventory().slot(0);
        assertThat(clicked.whole()).isFalse();
        assertThat(clicked.stack().type()).isEqualTo(ItemType.DIAMOND_SWORD);
        assertThat(status.inventory().slot(InventoryIndex.OFF_HAND)).isEqualTo(RecordedItem.NONE);
    }

    @Test
    void countsAnEffectAtTheRecordedTickRate() throws IOException {
        RecordedConnection viewer = new RecordedConnection(folder, Release.V1_21_11);
        viewer.loginIntoPlay(Release.V1_21_11);

        PlayerStatus status = status(TestReplay.open(folder, viewer, PlayerStatusTest::speedAtHalfTheTickRate));

        assertThat(status.effects().tickRate().ticksPerSecond()).isEqualTo(10.0F);
        EffectTime left = status.effects().active().getFirst().left();
        assertThat(left)
                .isInstanceOfSatisfying(
                        EffectTime.Left.class,
                        speed -> assertThat(speed.time()).isBetween(Duration.ofSeconds(15), Duration.ofSeconds(20)));
    }

    private static PlayerStatus status(ShownReplay replay) throws IOException {
        CompletableFuture<PlayerStatus> status = replay.playerStatus();
        replay.replay().advance(0);
        return status.join();
    }

    private static void speedAtHalfTheTickRate(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.TICKING_STATE, state -> state.tickRate(10.0F));
        recorded.clientbound(Play.Clientbound.UPDATE_MOB_EFFECT, effect -> {
            effect.entityId(recorded.player().user().entityId());
            effect.effect(MobEffect.SPEED);
            effect.duration(200);
        });
    }

    private static void clickAnItemNobodySaw(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.CONTAINER_SET_CONTENT, content -> {
            content.containerId(0);
            content.items(Collections.nCopies(INVENTORY_SIZE, ItemStack.EMPTY));
            content.carriedItem(ItemStack.EMPTY);
        });
        recorded.clientbound(Play.Clientbound.PING, ping -> ping.id(1));
        recorded.serverbound(Play.Serverbound.PONG, pong -> pong.id(1));
        recorded.serverbound(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.containerId(0);
            click.slot(FIRST_HOTBAR_SLOT);
            click.containerInput(ContainerInput.PICKUP);
            click.changedSlots(Map.of(
                    FIRST_HOTBAR_SLOT,
                    HashedStack.of(ItemType.DIAMOND_SWORD, 1)
                            .withAddedComponents(Map.of(DataComponentType.CUSTOM_NAME, 12345))));
            click.carriedItem(HashedStack.EMPTY);
        });
    }
}
