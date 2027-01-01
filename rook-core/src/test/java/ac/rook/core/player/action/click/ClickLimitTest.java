/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ClickLimitTest {

    private static final int TEN_SECONDS = 200;
    private static final String LEFT = "CLICKS ATTACK left button, more than 6 per tick or 40 per second";

    private final LimitLog log = new LimitLog();
    private PlaySession session = session(Map.of());
    private LabelledClient client = new LabelledClient(session);
    private int sequence;

    @Test
    void sixAttacksInOneTickReachTheServerAndTheSeventhDoesNot() {
        attack(7);

        assertThat(client.named(session.toServer()))
                .containsExactly("attack 0", "attack 1", "attack 2", "attack 3", "attack 4", "attack 5", "tick end");
        assertThat(log.alerted()).containsExactly(LEFT);
    }

    @Test
    void fortyAttacksASecondAllReachTheServer() {
        for (int tick = 0; tick < TEN_SECONDS; tick++) {
            attack(2);
        }

        assertThat(log.alerted()).isEmpty();
        assertThat(session.toServer()).hasSize(3 * TEN_SECONDS);
    }

    @Test
    void pastFortyASecondOnlyFortyReachTheServer() {
        for (int tick = 0; tick < TEN_SECONDS; tick++) {
            attack(3);
        }

        assertThat(log.alerted()).isNotEmpty().allMatch(LEFT::equals);
        assertThat(session.toServer()).hasSizeBetween(3 * TEN_SECONDS, 3 * TEN_SECONDS + 6);
    }

    // Minecraft.startUseItem tries the block and the item with each hand
    @Test
    void aUseWithBothHandsIsOneClick() {
        for (int click = 0; click < 6; click++) {
            useWithBothHands();
        }
        client.tickEnd();
        assertThat(log.alerted()).isEmpty();
        assertThat(session.toServer()).hasSize(6 * 4 + 1);

        for (int tick = 0; tick < 20; tick++) {
            client.tickEnd();
        }
        int before = session.toServer().size();
        for (int click = 0; click < 7; click++) {
            useWithBothHands();
        }
        client.tickEnd();
        assertThat(session.toServer()).hasSize(before + 6 * 4 + 1);
    }

    @Test
    void aButtonHeldOnBlocksThatBreakAtOnceIsNoClicking() {
        for (int tick = 0; tick < TEN_SECONDS; tick++) {
            session.send(Play.Serverbound.PLAYER_ACTION, packet -> {
                packet.action(PlayerAction.Action.START_DESTROY_BLOCK);
                packet.position(new BlockPosition(1, 64, 2));
                packet.direction(Direction.NORTH);
                packet.sequence(++sequence);
            });
            client.tickEnd();
        }

        assertThat(log.alerted()).isEmpty();
        assertThat(session.player().clickLimit().leftPerSecond()).isLessThanOrEqualTo(1);
    }

    @Test
    void zeroLiftsTheLimit() {
        session = session(Map.of("clicks.left-cps", "0", "clicks.left-per-tick", "0"));
        client = new LabelledClient(session);

        attack(50);

        assertThat(log.alerted()).isEmpty();
        assertThat(session.toServer()).hasSize(51);
    }

    private void attack(int times) {
        for (int attack = 0; attack < times; attack++) {
            client.attack(attack);
        }
        client.tickEnd();
    }

    private void useWithBothHands() {
        for (InteractionHand hand : List.of(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND)) {
            session.send(Play.Serverbound.USE_ITEM_ON, packet -> {
                packet.hand(hand);
                packet.hitResult(
                        BlockHitResult.of(new BlockPosition(1, 64, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
                packet.sequence(++sequence);
            });
            session.send(Play.Serverbound.USE_ITEM, packet -> {
                packet.hand(hand);
                packet.sequence(++sequence);
                packet.rotation(new Rotation(0.0F, 0.0F));
            });
        }
    }

    private PlaySession session(Map<String, String> settings) {
        CheckRegistry registry = new CheckRegistry(List.of());
        ConfigHolder config = new ConfigHolder(RookConfig.of(registry, settings));
        return new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true);
    }
}
