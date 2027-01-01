/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.PlaySession;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.player.action.attack.AttackSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static ac.rook.core.player.action.attack.AttackSession.EAST;
import static ac.rook.core.player.action.attack.AttackSession.TARGET;
import static org.assertj.core.api.Assertions.assertThat;

class HitLimitTest {

    private static final long MILLISECOND = 1_000_000L;
    private static final int WITHOUT_THE_HIT = 3; // the punch, the rotation and the tick end

    private final AttackSession session = new AttackSession(Release.V26_4);

    @Test
    void aHitOnATargetThatLeftLongAgoNeverReachesTheServer() {
        assertThat(hitWithThePongsHeldFor(1_000, 0.2)).isEqualTo(WITHOUT_THE_HIT);
    }

    @Test
    void aHitWithinTheCompensationReachesTheServer() {
        assertThat(hitWithThePongsHeldFor(300, 0.3)).isEqualTo(WITHOUT_THE_HIT + 1);
    }

    @Test
    void aHitOnATargetFarOutOfReachOnTheServerNeverReachesIt() {
        assertThat(hitWithThePongsHeldFor(300, 1.0)).isEqualTo(WITHOUT_THE_HIT);
        assertThat(flags()).isZero();
    }

    @Test
    void aHitThroughABlockTheClientDoesNotHaveNeverReachesTheServer() {
        assertThat(landsWhile(() -> wall(BlockType.STONE))).isFalse();
        assertThat(flags()).isZero();
    }

    @Test
    void aHitWhileABlockIsPlacedBesideItReachesTheServer() {
        assertThat(landsWhile(() -> session.world().block(1, 64, 3, BlockType.STONE)))
                .isTrue();
    }

    // nobody saw the player come closer
    @Test
    void aHitFromWhereThreeTicksAtOnceBroughtThePlayerNeverReachesTheServer() {
        assertThat(limitsAfterWalking(0.9, 3, true))
                .containsExactly("SERVER_REACH ATTACK 3.7 blocks away, reach is 3.0");
    }

    @Test
    void aHitAfterASlowFrameOrAnOrdinaryWalkReachesTheServer() {
        assertThat(limitsAfterWalking(0.9, 2, true)).isEmpty();
        assertThat(limitsAfterWalking(0.9, 3, false)).isEmpty();
    }

    private int flags() {
        CheckRegistry registry = CheckRegistry.standard();
        int flags = 0;
        for (int check = 0; check < registry.infos().size(); check++) {
            if (registry.info(check).category() == CheckCategory.COMBAT) {
                flags += session.player()
                        .violations()
                        .level(check, session.player().checks().nanos());
            }
        }
        return flags;
    }

    private boolean landsWhile(Runnable sentPending) {
        session.world().confirmed(() -> session.world().groundChunk(0, 0));
        session.addPlayer(TARGET, 2.8, 64.0, 0.5);
        session.standAt(0.5, 64.0, 0.5);
        session.world().serverTick(sentPending);
        return lands(session);
    }

    // with no check that could cancel the hit first
    private static List<String> limitsAfterWalking(double blocks, int ticks, boolean burst) {
        LimitLog log = new LimitLog();
        CheckRegistry registry = new CheckRegistry(List.of());
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        AttackSession session = new AttackSession(
                Release.V26_4,
                new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true));
        session.world().confirmed(() -> session.world().groundChunk(0, 0));
        session.addPlayer(TARGET, 4.5, 64.0, 0.5);
        for (int tick = 0; tick < 5; tick++) {
            session.world().confirmed(() -> {});
            session.standAt(0.5, 64.0, 0.5);
        }
        session.world().confirmed(() -> {});
        for (int tick = 1; tick <= ticks; tick++) {
            if (!burst) {
                session.world().confirmed(() -> {});
            }
            session.standAt(0.5 + blocks * tick / ticks, 64.0, 0.5);
        }
        assertThat(lands(session)).isEqualTo(log.alerted().isEmpty());
        return log.alerted();
    }

    private static boolean lands(AttackSession session) {
        byte attack = session.session().written(Play.Serverbound.ATTACK, hit -> hit.entityId(TARGET))[0];
        int before = session.session().toServer().size();
        session.attackLooking(EAST);
        List<byte[]> toServer = session.session().toServer();
        return toServer.subList(before, toServer.size()).stream().anyMatch(packet -> packet[0] == attack);
    }

    private void wall(BlockType type) {
        for (int y = 64; y <= 65; y++) {
            session.world().block(1, y, 0, type);
        }
    }

    private int hitWithThePongsHeldFor(int millis, double blocksPerTick) {
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        for (int passed = 50; passed <= millis; passed += 50) {
            session.session().advanceTo(passed * MILLISECOND);
            session.entities().sync(TARGET, 2.0 + passed / 50 * blocksPerTick, 64.0, 0.0);
        }
        int before = session.session().toServer().size();
        session.attackLooking(EAST);
        return session.session().toServer().size() - before;
    }
}
