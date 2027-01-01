/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.record;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record RecordText(
        Message kick,
        Message started,
        Message startedMitigated,
        Message shadowed,
        Message promoted,
        Message running,
        Message stopped,
        Message notRecording,
        Message dropped,
        Message notWaiting,
        Message noted,
        Message cancelled,
        RecordStatusText status,
        RecordListText list,
        RecordExportText export) {

    public static final RecordText DEFAULT = new RecordText(
            Message.of("<label><rk_callsign> will record your next session. Please rejoin"),
            ON.line("<rk_player> will be recorded as <rk_label> when they rejoin"),
            ON.line("<rk_player> will be recorded as <rk_label> when they rejoin, with mitigations on"),
            ON.line("<rk_player> will be recorded if they rejoin within a minute"),
            ON.line("Recording <rk_player>, including everything since they joined"),
            LABEL.line("Recording <rk_player> as <rk_label>"),
            ON.line("Saved the recording of <rk_player>", "file"),
            LABEL.line("<rk_player> is not being recorded"),
            ON.line("Cancelled the recording of <rk_player>"),
            LABEL.line("No recording is waiting for <rk_player>"),
            ON.line("Added a note to the recording of <rk_player>"),
            OFF.line("Failed to record <rk_player>: cancelled by another plugin"),
            RecordStatusText.DEFAULT,
            RecordListText.DEFAULT,
            RecordExportText.DEFAULT);
}
