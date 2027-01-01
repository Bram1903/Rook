/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BlockAcksTest {

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void aClickWithNothingOlderIsAcknowledgedAtOnce() {
        click(1);
        cancel(1);
        assertThat(unacked(1)).isFalse();
    }

    // ServerGamePacketListenerImpl.tick acknowledges a click of the tick before
    @Test
    void anOlderClickTheServerRunsInTheNextTickStaysUnacked() {
        click(1);
        click(2);
        cancel(2);
        world.serverTick(() -> {});
        assertThat(unacked(1)).isTrue();
        world.serverTick(() -> {});
        assertThat(unacked(2)).isFalse();
    }

    @Test
    void aClickIsAcknowledgedInTheTickInWhichTheServerAcknowledgesTheOlderOnes() {
        click(1);
        click(2);
        cancel(2);
        world.serverTick(
                () -> world.session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, ack -> ack.sequence(1)));
        assertThat(unacked(2)).isFalse();
    }

    @Test
    void cancellingEveryTickHoldsNoAckBack() {
        click(1);
        for (int sequence = 2; sequence <= 6; sequence++) {
            click(sequence);
            cancel(sequence);
            world.serverTick(() -> {});
        }
        assertThat(unacked(5)).isFalse();
        assertThat(unacked(6)).isTrue();
    }

    private void click(int sequence) {
        world.session().onPlayerThread(player -> player.world().predictions().destroyBlock(sequence, 64, 0, sequence));
    }

    private void cancel(int sequence) {
        world.session()
                .onPlayerThread(player -> player.trackers().world().acks().ackUpTo(sequence));
    }

    private boolean unacked(int sequence) {
        Predictions predictions = world.world().predictions();
        return predictions.unacked(sequence);
    }
}
