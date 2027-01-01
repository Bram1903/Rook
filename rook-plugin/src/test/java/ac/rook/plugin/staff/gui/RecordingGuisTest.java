/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.RecordingCopy;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.export.RecordingExports;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.recording.open.DamagedRecordings;
import ac.rook.plugin.recording.open.RecordingSaver;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.recording.storage.TestStorageListener;
import ac.rook.plugin.recording.storage.local.LocalStorage;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.command.TestServer;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.recordings.RecordingActions;
import ac.rook.plugin.update.AvailableUpdate;
import org.bukkit.event.inventory.ClickType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingGuisTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final UUID ALEX = new UUID(2, 2);
    private static final int FIRST = 10;
    private static final int SECOND = 11;
    private static final int SHARE = 20;
    private static final int EXPORT = 21;
    private static final int WATCH = 22;
    private static final int DELETE = 24;
    private static final int KIND = 45;
    private static final int REASON = 53;

    private final ApiSession session = new ApiSession();
    private final TestServer server = new TestServer();
    private final TestSender staff = server.join(
            "Staff",
            "rook.gui.recordings",
            "rook.gui.recordings.delete",
            "rook.gui.recordings.download",
            "rook.command.replay");
    private final GuiTester tester = new GuiTester(session.config(), staff);
    private final TestGuiWindow shown = tester.shown();
    private final List<String> watched = new ArrayList<>();

    @TempDir
    Path root;

    @TempDir
    Path exports;

    private LocalStorage storage;
    private RookGuis guis;

    @BeforeEach
    void save() throws IOException {
        storage = new LocalStorage(
                root,
                new WorkFolder(root),
                session.config(),
                new RecordingReader(TestRecording.CODECS),
                new TestStorageListener());
        SessionSummary flagged = new SessionSummary(Map.of("Cheat", 3, "Timer", 1), 2, 1);
        save("20261219-100500-Steve", null, SaveReason.FLAGGED, flagged);
        save("20261220-101000-Steve", new RecordingRequest(RecordingLabel.LEGIT, "Mod"), null, null);
        SavedRecordings saved = new SavedRecordings(storage);
        RecordingExports files = new RecordingExports(saved, new RecordingCopy(TestRecording.CODECS), exports);
        StaffExports exporting = new StaffExports(
                session.config(), saved, files, file -> URI.create("https://files.test/" + file.getFileName()));
        guis = new RookGuis(
                session.users(),
                session.viewers(),
                null,
                new RecordingActions(
                        saved, exporting, (viewer, recording, _) -> watched.add(viewer.getName() + " " + recording)),
                new AvailableUpdate(),
                server.server(),
                session::nanos);
    }

    @Test
    void theRecordingsOfAPlayerShowWhatTheirEndsHold() {
        tester.open(guis.recordedPlayers());
        assertThat(shown.name(FIRST)).isEqualTo("Steve");
        assertThat(shown.lore(FIRST))
                .containsExactly(
                        "Recordings: 2",
                        "Manual: 1",
                        "Newest: " + shownTime("2026-12-20T10:10:00Z"),
                        "",
                        "» Click to open");

        tester.click(FIRST, ClickType.LEFT);
        assertThat(shown.title()).isEqualTo("Recordings of Steve");
        assertThat(shown.lore(FIRST))
                .containsExactly(
                        "Length: 1m30s",
                        "Size: 0.0 MiB",
                        "Type: manual",
                        "Reason: legit",
                        "Started by: Mod",
                        "",
                        "Flags: unknown",
                        "",
                        "» Click to open");
        assertThat(shown.lore(SECOND))
                .containsExactly(
                        "Length: 1m30s",
                        "Size: 0.0 MiB",
                        "Type: automatic",
                        "Reason: flagged",
                        "",
                        "Flags: 4",
                        "Checks: Cheat 3, Timer 1",
                        "Mitigations: 2",
                        "Punishments: 1",
                        "",
                        "» Click to open");
    }

    // somebody else may have the name by now
    @Test
    void aPlayerIsOpenedByTheirIdAndNotByTheirName() throws IOException {
        Path other = new TestRecording(ALEX, "Steve", Map.of()).closed(root.resolve("open/20261221-100000-Steve.rook"));
        new RecordingSaver(storage, new RecordingReader(TestRecording.CODECS), new DamagedRecordings(root))
                .save(new ClosedRecording(other, ALEX, "Steve", null, SaveReason.PUNISHED), (_, _) -> {});

        tester.open(guis.recordedPlayers());
        tester.click(SECOND, ClickType.LEFT);

        assertThat(shown.lore(FIRST)).contains("Reason: legit");
        assertThat(shown.lore(SECOND)).contains("Reason: flagged");
    }

    @Test
    void theWatchButtonPlaysTheRecording() {
        tester.open(guis.recordings("steve"));
        tester.click(SECOND, ClickType.LEFT);
        tester.click(WATCH, ClickType.LEFT);

        assertThat(watched).containsExactly("Staff 20261219-100500-Steve-flagged");
    }

    @Test
    void theExportButtonWritesAFileAndUploadsItOnARightClick() throws Exception {
        tester.open(guis.recordings("steve"));
        tester.click(SECOND, ClickType.LEFT);
        tester.click(EXPORT, ClickType.LEFT);
        awaitMessages(1);
        assertThat(staff.messages().getFirst())
                .startsWith("♜ Rook » Exported the recording to ")
                .endsWith("/20261219-100500-Steve-flagged.rook");
        assertThat(exports.resolve("20261219-100500-Steve-flagged.rook")).exists();

        tester.open(guis.recordings("steve"));
        tester.click(SECOND, ClickType.LEFT);
        tester.click(EXPORT, ClickType.RIGHT);
        awaitMessages(3);
        assertThat(staff.messages().getLast())
                .isEqualTo("♜ Rook » Click here to copy the link to 20261219-100500-Steve-flagged.rook."
                        + " It expires in 7 days");
    }

    private void awaitMessages(int messages) throws InterruptedException {
        for (int waited = 0; staff.messages().size() < messages && waited < 500; waited++) {
            Thread.sleep(10);
        }
        assertThat(staff.messages()).hasSize(messages);
    }

    @Test
    void theFiltersGoThroughTheKindsAndTheReasons() {
        tester.open(guis.recordings("steve"));

        tester.click(KIND, ClickType.LEFT);
        tester.click(KIND, ClickType.LEFT);
        assertThat(shown.lore(KIND)).startsWith("- all", "- manual", "» automatic");
        assertThat(shown.name(FIRST)).isEqualTo(shownTime("2026-12-19T10:05:00Z"));

        tester.click(REASON, ClickType.LEFT);
        assertThat(shown.lore(REASON)).startsWith("- all", "» flagged", "- legit");
        tester.click(REASON, ClickType.LEFT);
        assertThat(shown.lore(REASON)).startsWith("- all", "- flagged", "» legit");
        assertThat(shown.name(22)).isEqualTo("No matching recordings");
    }

    @Test
    void aShareReachesStaffAndADeleteNeedsAShiftClick() throws IOException {
        TestSender player = server.join("Alex");
        tester.open(guis.recordings("Steve"));
        tester.click(FIRST, ClickType.LEFT);
        tester.click(SHARE, ClickType.LEFT);
        assertThat(staff.messages())
                .containsExactly("♜ Rook » Staff shared a recording of Steve: 20261220-101000-Steve-legit.rook");
        assertThat(player.messages()).isEmpty();

        tester.open(guis.recordings("Steve"));
        tester.click(FIRST, ClickType.LEFT);
        tester.click(DELETE, ClickType.LEFT);
        assertThat(root.resolve("manual/players")).isNotEmptyDirectory();
        tester.click(DELETE, ClickType.SHIFT_LEFT);

        assertThat(root.resolve("manual/players/" + STEVE + "/20261220-101000-Steve-legit.rook"))
                .doesNotExist();
        assertThat(shown.title()).isEqualTo("Recordings of Steve");
        assertThat(shown.name(FIRST)).isEqualTo(shownTime("2026-12-19T10:05:00Z"));
    }

    private static String shownTime(String time) {
        return DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.parse(time));
    }

    private void save(
            String name,
            @Nullable RecordingRequest request,
            @Nullable SaveReason reason,
            @Nullable SessionSummary summary)
            throws IOException {
        Map<String, String> more = request == null ? Map.of() : Map.of("recording.started-by", request.startedBy());
        TestRecording recording = new TestRecording(STEVE, "Steve", more);
        Path open = root.resolve("open/" + name + ".rook");
        Path file = summary == null ? recording.closed(open) : recording.closed(open, summary);
        new RecordingSaver(storage, new RecordingReader(TestRecording.CODECS), new DamagedRecordings(root))
                .save(new ClosedRecording(file, STEVE, "Steve", request, reason), (_, _) -> {});
    }
}
