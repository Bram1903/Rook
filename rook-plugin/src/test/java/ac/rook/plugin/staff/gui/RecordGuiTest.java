/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.recording.RecordedSession;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.command.TestServer;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.update.AvailableUpdate;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RecordGuiTest {

    private static final int SUBJECT = 4;
    private static final int CHEATING = 15;
    private static final int MITIGATIONS = 28;
    private static final int START = 30;
    private static final int NOTE = 34;
    private static final int END = 40;

    private final TestServer server = new TestServer();
    private final TestSender staff = TestSender.player("Staff", "rook.command.record");

    @TempDir
    Path folder;

    private ApiSession session;
    private GuiTester tester;
    private TestGuiWindow shown;
    private RookGuis guis;

    @BeforeEach
    void start() {
        session = new ApiSession(new RecordedSession(folder));
        tester = new GuiTester(session.config(), staff);
        shown = tester.shown();
        RecordingRequests requests =
                new RecordingRequests(session.rook().plugin(), session.recordings(), session.config());
        guis = new RookGuis(
                session.users(),
                session.viewers(),
                requests,
                null,
                new AvailableUpdate(),
                server.server(),
                session::nanos);
    }

    @AfterEach
    void stop() {
        session.quit();
    }

    @Test
    void aStartUsesTheLabelChosenAndCanBeCancelled() {
        session.join();
        tester.open(guis.record("Ghost"));
        assertThat(shown.lore(SUBJECT)).startsWith("Not recorded");

        tester.click(CHEATING, ClickType.LEFT);
        tester.click(MITIGATIONS, ClickType.LEFT);
        tester.click(START, ClickType.LEFT);
        assertThat(waiting().waiting(0)).isEmpty();
        tester.click(START, ClickType.SHIFT_LEFT);

        assertThat(staff.messages())
                .containsExactly("♜ Rook » Ghost will be recorded as cheating when they rejoin, with mitigations on");
        assertThat(waiting().waitingFor("Ghost", 0).request())
                .isEqualTo(new RecordingRequest(RecordingLabel.CHEATING, "Staff", true));
        assertThat(shown.isOpen()).isFalse();

        tester.open(guis.record("Ghost"));
        assertThat(shown.lore(SUBJECT)).startsWith("Will be recorded as cheating");
        tester.click(END, ClickType.SHIFT_LEFT);
        assertThat(waiting().waiting(0)).isEmpty();
    }

    @Test
    void aPlayerRecordedCanBeNotedAndStopped() {
        session.join();
        tester.open(guis.record("Steve"));

        assertThat(shown.lore(SUBJECT)).startsWith("Recorded automatically");
        assertThat(shown.name(NOTE)).isEqualTo("Add a note");
        assertThat(shown.name(END)).isEqualTo("Stop recording");
    }

    private WaitingRecordings waiting() {
        return session.recordings().recordings().waiting();
    }
}
