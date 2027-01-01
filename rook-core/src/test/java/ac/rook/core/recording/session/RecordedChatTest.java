/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.recording.chat.ChatRedaction;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.RecordingCopy;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.signature.LastSeenMessages;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

class RecordedChatTest {

    private final Codecs codecs = new Codecs(Optional.empty());

    @TempDir
    Path folder;

    private RecordedConnection connection;
    private String player;

    @BeforeEach
    void join() throws Exception {
        connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        player = connection.player().user().name();
    }

    @Test
    void keepsWhatThePlayerTypedAndSaw() throws Exception {
        chat();

        assertThat(lines(connection.close()))
                .containsExactly("TYPED " + player + ": you noob", "SHOWN : [VIP] Alex: hello");
    }

    @Test
    void aNoticeOfTheServerAndALineAboveTheHotbarAreNoChat() throws Exception {
        connection.clientbound(Play.Clientbound.SYSTEM_CHAT, chat -> {
            chat.content(Text.literal("10 mana"));
            chat.overlay(true);
        });
        connection.clientbound(
                Play.Clientbound.SYSTEM_CHAT,
                chat -> chat.content(Text.translatable("multiplayer.player.joined", Text.literal("Alex"))));

        assertThat(lines(connection.close())).isEmpty();
    }

    @Test
    void aCopyWithoutChatHasEverythingElse() throws Exception {
        chat();
        List<FileRecord> records = connection.close();

        List<FileRecord> copied = copy(new ChatRedaction());

        assertThat(lines(copied)).containsExactly("TYPED " + player + ": <REDACTED>", "SHOWN : <REDACTED>");
        assertThat(withoutChat(copied))
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(withoutChat(records));
        assertThat(copied).hasSameSizeAs(records);
    }

    @Test
    void aDamagedRecordingIsNotCopied() throws Exception {
        chat();
        connection.close();
        Path file = file();
        byte[] bytes = Files.readAllBytes(file);
        int batch = (int) new RecordingReader(codecs).index(file).getFirst().start();
        bytes[batch + 40] ^= 4;
        Files.write(file, bytes);

        assertThatIOException().isThrownBy(() -> copy(UnaryOperator.identity())).withMessageContaining("damaged");
    }

    // a modified client sends more than the server accepts
    @Test
    void aMessageThatIsTooLongLeavesNoText() throws Exception {
        byte[] packet = connection.encoded(Play.Serverbound.CHAT, chat -> {
            chat.message("n".repeat(256));
            chat.timeStamp(Instant.EPOCH);
            chat.lastSeenMessages(LastSeenMessages.EMPTY);
        });
        byte[] tooLong = new byte[packet.length + 1];
        System.arraycopy(packet, 0, tooLong, 0, 3);
        tooLong[1]++; // the length of the message, after the id
        tooLong[3] = 'n';
        System.arraycopy(packet, 3, tooLong, 4, packet.length - 3);

        connection.serverbound(tooLong);

        assertThat(connection.close())
                .filteredOn(record -> record instanceof FileRecord.Packet sent && sent.unreadable())
                .singleElement()
                .satisfies(record -> {
                    FileRecord.Packet sent = (FileRecord.Packet) record;
                    assertThat(sent.redacted()).isTrue();
                    assertThat(sent.bytes()).isEmpty();
                });
    }

    private void chat() {
        connection.serverbound(Play.Serverbound.CHAT, chat -> {
            chat.message("you noob");
            chat.timeStamp(Instant.EPOCH);
            chat.lastSeenMessages(LastSeenMessages.EMPTY);
        });
        connection.clientbound(
                Play.Clientbound.SYSTEM_CHAT,
                chat -> chat.content(Text.literal("[VIP] ").append(Text.literal("Alex: hello"))));
    }

    private List<FileRecord> copy(UnaryOperator<FileRecord> change) throws IOException {
        Path copy = folder.resolve("copy");
        new RecordingCopy(codecs).write(file(), copy, change);
        List<FileRecord> records = new ArrayList<>();
        new RecordingReader(codecs).read(copy, records::add);
        return records;
    }

    private Path file() throws IOException {
        try (var files = Files.walk(folder)) {
            return files.filter(each -> each.toString().endsWith(".rook"))
                    .findFirst()
                    .orElseThrow();
        }
    }

    private static List<FileRecord> withoutChat(List<FileRecord> records) {
        return records.stream()
                .filter(record -> !(record instanceof FileRecord.Event event && event.is(ChatLine.TYPE)))
                .toList();
    }

    private static List<String> lines(List<FileRecord> records) {
        return records.stream()
                .filter(FileRecord.Event.class::isInstance)
                .map(FileRecord.Event.class::cast)
                .filter(event -> event.is(ChatLine.TYPE))
                .map(FileRecord.Event::fields)
                .map(line -> line.text("kind") + " " + line.text("sender") + ": " + line.text("message"))
                .toList();
    }
}
