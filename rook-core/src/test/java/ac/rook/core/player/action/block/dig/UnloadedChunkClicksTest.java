/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.check.impl.block.breaking.aim.BreakRaycast;
import ac.rook.core.check.impl.block.place.PlaceRaycast;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static ac.rook.core.player.action.block.dig.DigSession.Y;
import static org.assertj.core.api.Assertions.assertThat;

class UnloadedChunkClicksTest {

    private static final int X = -1;
    private static final int Z = 0;
    private static final int DIRT_TICKS = 16;
    private static final Rotation AT_BLOCK = new Rotation(90.0F, 65.0F);

    private final DigSession session = new DigSession(Release.V26_4);
    private int before;

    @BeforeEach
    void lookAtTheBlock() {
        session.look(AT_BLOCK);
        tick();
        before = flags();
    }

    @Test
    void aUseNeverReachesTheServerAndFlagsNothing() {
        assertThat(reaching(Play.Serverbound.USE_ITEM_ON, this::use)).isZero();
        assertThat(flags()).isEqualTo(before);
    }

    @Test
    void neitherDoesAnyPartOfABreak() {
        assertThat(reaching(Play.Serverbound.PLAYER_ACTION, () -> breakIn(DIRT_TICKS)))
                .isZero();
        assertThat(flags()).isEqualTo(before);
    }

    @Test
    void norTheFinishOnceTheChunkIsThere() {
        long reaching = reaching(Play.Serverbound.PLAYER_ACTION, () -> {
            start();
            send();
            session.finish(X, Y, Z, Direction.EAST);
            tick();
        });
        assertThat(reaching).isZero();
    }

    @Test
    void theNextBreakReachesTheServer() {
        start();
        send();

        assertThat(reaching(Play.Serverbound.PLAYER_ACTION, () -> breakIn(DIRT_TICKS)))
                .isEqualTo(2);
    }

    @Test
    void aClickFarAwayFlags() {
        session.start(4 << 4, Y, Z, Direction.WEST);
        tick();
        assertThat(session.level(BreakRaycast.INFO)).isPositive();
    }

    @Test
    void aUseThatIsNotCancelledFlags() {
        Exemption exemption =
                new Exemption(() -> "Test", "", null, ExemptionScope.of(Limit.UNLOADED_CHUNK), Set.of(Exempt.CHECK));
        session.player().exemptions().start(exemption, session.session().nanos());

        use();

        assertThat(session.level(PlaceRaycast.INFO)).isPositive();
    }

    private void send() {
        session.world().confirmed(() -> {
            session.world().groundChunk(-1, 0);
            session.world().block(X, Y, Z, BlockType.DIRT);
        });
    }

    private void use() {
        session.use(X, Y, Z, Direction.EAST);
        tick();
    }

    private void start() {
        session.start(X, Y, Z, Direction.EAST);
        session.swing();
        tick();
    }

    private void breakIn(int ticks) {
        start();
        for (int tick = 1; tick < ticks; tick++) {
            if (tick == ticks - 1) {
                session.finish(X, Y, Z, Direction.EAST);
            }
            session.swing();
            tick();
        }
    }

    private void tick() {
        session.tickEnd();
        session.world().confirmed(() -> {});
    }

    private int flags() {
        return session.player().violations().flags();
    }

    private long reaching(PacketType<?> type, Runnable clicks) {
        int id = session.player().user().data().packetId(type);
        int sent = session.session().toServer().size();
        clicks.run();
        return session.session().toServer().stream()
                .skip(sent)
                .filter(packet -> packet[0] == id)
                .count();
    }
}
