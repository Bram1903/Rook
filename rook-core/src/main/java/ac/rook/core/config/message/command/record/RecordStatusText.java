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

public record RecordStatusText(
        Message recorded,
        Message everyPlayer,
        Message ended,
        Message savedAs,
        Message deletedUnless,
        Message waiting,
        Message shadowWaiting,
        Message count,
        Message nothing,
        Message uploading,
        Message notStored) {

    public static final RecordStatusText DEFAULT = new RecordStatusText(
            LABEL.line(
                    "Recording <rk_player> as <rk_label>: <rk_size> of <rk_bound> MiB, <rk_hours> of <rk_hour_bound> hours"),
            LABEL.line(
                    "Recording <rk_player>: <rk_size> of <rk_bound> MiB, <rk_hours> of <rk_hour_bound> hours, <rk_saved>",
                    "label",
                    "all_open",
                    "all_open_bound"),
            LABEL.line("The recording of <rk_player> ended: <rk_reason>"),
            Message.of("saved as <rk_reason>"),
            Message.of("only saved if <rk_reasons>"),
            LABEL.line("<rk_player> will be recorded as <rk_label> if they join within <rk_left>"),
            LABEL.line("<rk_player> will be recorded as <rk_label> after they rejoin"),
            LABEL.line("<rk_count> automatic recording(s) running"),
            LABEL.line("No recordings are running or waiting"),
            LABEL.line("<rk_count> recording(s) on this server still have to be stored"),
            OFF.line("Recordings have not been stored since <rk_time>: <rk_cause>"));
}
