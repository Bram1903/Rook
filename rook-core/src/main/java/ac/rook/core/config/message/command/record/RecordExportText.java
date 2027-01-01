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

public record RecordExportText(
        Message file, Message uploading, Message link, Message consoleLink, Message notUploaded, Message failed) {

    public static final RecordExportText DEFAULT = new RecordExportText(
            ON.line("Exported the recording to <rk_file>"),
            LABEL.line("Uploading <rk_file>"),
            LABEL.line(
                    "<name>Click here <body>to copy the link to <mark><rk_file><body>. It expires in <rk_days> days"),
            LABEL.line("Link to <rk_file>, expires in <rk_days> days: <rk_link>"),
            OFF.line("Failed to upload the recording: <rk_cause>. You can still send <rk_file> yourself"),
            OFF.line("Failed to export the recording: <rk_cause>"));
}
