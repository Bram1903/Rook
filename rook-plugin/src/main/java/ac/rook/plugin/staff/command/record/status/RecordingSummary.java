/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record.status;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.record.RecordText;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.session.RecordingSession;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.staff.command.CommandCall;

import java.util.concurrent.TimeUnit;

final class RecordingSummary {

    private final Recordings recordings;
    private final ConfigHolder config;

    RecordingSummary(Recordings recordings, ConfigHolder config) {
        this.recordings = recordings;
        this.config = config;
    }

    void reply(CommandCall call) {
        RecordText text = config.current().messages().command().record();
        long now = call.nanos();
        int automatic = 0;
        int lines = 0;
        for (RecordingSession session : recordings.open()) {
            if (!session.reasons().manual()) {
                automatic++;
                continue;
            }
            running(call, text, session);
            lines++;
        }
        for (WaitingRecordings.Waiting waiting : recordings.waiting().waiting(now)) {
            waiting(call, text, waiting, now);
            lines++;
        }
        for (WaitingRecordings.Waiting shadow : recordings.waiting().shadows()) {
            shadow(call, text, shadow);
            lines++;
        }
        if (automatic > 0) {
            call.reply(text.status().count(), "count", Integer.toString(automatic));
        } else if (lines == 0) {
            call.reply(text.status().nothing());
        }
    }

    static void waiting(CommandCall call, RecordText text, WaitingRecordings.Waiting waiting, long now) {
        String left = TimeUnit.NANOSECONDS.toSeconds(waiting.nanosLeft(now)) + " s";
        String label = waiting.request().label().word();
        call.reply(text.status().waiting(), "player", waiting.name(), "label", label, "left", left);
    }

    private static void running(CommandCall call, RecordText text, RecordingSession session) {
        String label = session.reasons().label().word();
        call.reply(text.running(), "player", session.user().name(), "label", label);
    }

    private static void shadow(CommandCall call, RecordText text, WaitingRecordings.Waiting shadow) {
        String label = shadow.request().label().word();
        call.reply(text.status().shadowWaiting(), "player", shadow.name(), "label", label);
    }
}
