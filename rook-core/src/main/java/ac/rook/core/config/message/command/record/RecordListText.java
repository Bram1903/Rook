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

public record RecordListText(Message none, Message count, Message entry, Message failed) {

    public static final RecordListText DEFAULT = new RecordListText(
            LABEL.line("No recordings saved yet"),
            LABEL.line("<rk_count> saved recording(s). The newest are:"),
            Message.of("<label>  <rk_file>"),
            OFF.line("Failed to list recordings: <rk_cause>"));
}
