/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.row;

import ac.rook.core.recording.session.row.QueuedRows.Sender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

// what a connection that has not joined can keep in memory
class QueuedRowsTest {

    private final QueuedRows pending = new QueuedRows();

    @ParameterizedTest
    @CsvSource({"CLIENT, 32767", "SERVER, 16384", "SERVER_TO_ALL, 4194304"})
    void takesAsManyBytesAsItsSenderMaySendAndNoneMore(Sender sender, int max) {
        assertThat(send(sender, max + 1)).isFalse();
        assertThat(send(sender, max - 40)).isTrue();
        assertThat(send(sender, 40)).isTrue();
        assertThat(send(sender, 1)).isFalse();

        assertThat(pending.rows()).hasSize(2);
        assertThat(pending.clientLeftOut() + pending.serverLeftOut()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"CLIENT, 128", "SERVER, 4096", "SERVER_TO_ALL, 4096"})
    void takesAsManyPacketsAsItsSenderMaySendAndNoneMore(Sender sender, int max) {
        for (int packet = 0; packet < max; packet++) {
            assertThat(send(sender, 1)).isTrue();
        }

        assertThat(send(sender, 1)).isFalse();
        assertThat(pending.rows()).hasSize(max);
    }

    @Test
    void aClientThatSentTooMuchTakesNoRoomOfTheServer() {
        assertThat(send(Sender.CLIENT, 32_767)).isTrue();
        assertThat(send(Sender.CLIENT, 1)).isFalse();

        assertThat(send(Sender.SERVER, 16_384)).isTrue();
        assertThat(pending.clientLeftOut()).isEqualTo(1);
        assertThat(pending.serverLeftOut()).isZero();
    }

    @ParameterizedTest
    @CsvSource({
        "false, true, 500, CLIENT",
        "true, true, 32, SERVER_TO_ALL",
        "true, true, 31, SERVER",
        "true, false, 500, SERVER"
    })
    void onlyALargePacketOfTheConfigurationIsShared(
            boolean clientbound, boolean configuration, int length, Sender sender) {
        assertThat(Sender.of(clientbound, configuration, length)).isEqualTo(sender);
    }

    private boolean send(Sender sender, int length) {
        if (!pending.takes(sender, length)) {
            return false;
        }
        pending.packet(sender, new QueuedRows.Packet(0, 0, new byte[0], 0, new byte[0], new byte[length]));
        return true;
    }
}
