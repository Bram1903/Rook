/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;

public record RecordingsText(
        Message playersTitle,
        Message name,
        Message players,
        Message player,
        Message count,
        Message manualCount,
        Message newest,
        Message none,
        Message title,
        Message noneShown,
        Message kind,
        Message reason,
        Message all,
        Message manual,
        Message automatic) {

    public static final RecordingsText DEFAULT = new RecordingsText(
            Message.of("<heading>Recordings"),
            Message.of("<name>Recordings"),
            Message.of("<body>Players: <name><rk_count>"),
            Message.of("<name><rk_player>"),
            Message.of("<body>Recordings: <name><rk_count>"),
            Message.of("<body>Manual: <name><rk_count>"),
            Message.of("<body>Newest: <name><rk_time>"),
            Message.of("<body>No recordings saved yet"),
            Message.of("<heading>Recordings of <rk_player>"),
            Message.of("<body>No matching recordings"),
            Message.of("<name>Type"),
            Message.of("<name>Reason"),
            Message.of("all"),
            Message.of("manual"),
            Message.of("automatic"));
}
