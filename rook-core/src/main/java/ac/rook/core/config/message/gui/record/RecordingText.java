/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.gui.record;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.Prefix;

public record RecordingText(
        Message title,
        Message name,
        Message length,
        Message cutOff,
        Message kind,
        Message reason,
        Message startedBy,
        Message savedBy,
        Message server,
        Message size,
        Message flags,
        Message checks,
        Message mitigations,
        Message punishments,
        Message notCounted,
        Message share,
        Message shareInfo,
        Message shareHint,
        Message shared,
        Message copy,
        Message watch,
        Message watchInfo,
        Message watchHint,
        Message export,
        Message exportInfo,
        Message exportUpload,
        Message exportHint,
        Message delete,
        Message deleteInfo,
        Message notDeleted) {

    public static final RecordingText DEFAULT = new RecordingText(
            Message.of("<heading>Recording"),
            Message.of("<name><rk_time>"),
            Message.of("<body>Length: <name><rk_length>"),
            Message.of("<body>Length: <off>unknown, the recording was cut off"),
            Message.of("<body>Type: <name><rk_kind>"),
            Message.of("<body>Reason: <name><rk_reason>"),
            Message.of("<body>Started by: <name><rk_staff>"),
            Message.of("<body>Saved by <name><rk_plugin><body>: <name><rk_reason>"),
            Message.of("<body>Server: <name><rk_server>"),
            Message.of("<body>Size: <name><rk_size> MiB"),
            Message.of("<body>Flags: <mark><rk_count>"),
            Message.of("<body>Checks: <name><rk_checks>"),
            Message.of("<body>Mitigations: <mark><rk_count>"),
            Message.of("<body>Punishments: <mark><rk_count>"),
            Message.of("<body>Flags: <off>unknown"),
            Message.of("<name>Share in chat"),
            Message.of("<body>Only visible to staff who can see recordings"),
            Message.of("<mark>» <body>Click to share"),
            Prefix.LABEL.line("<name><rk_staff> <body>shared a recording of <name><rk_player><body>: <mark><rk_file>"),
            Message.of("<mark>» <body>Click to copy the file name"),
            Message.of("<name>Watch"),
            Message.of("<body>Plays the recording around you"),
            Message.of("<mark>» <body>Click to watch"),
            Message.of("<name>Export"),
            Message.of("<body>Creates a copy without chat that you can send to others"),
            Message.of("<body>Uploading creates a link that anyone can open"),
            Message.of("<mark>» <body>Click to save a file, right click to upload"),
            Message.of("<off>Delete"),
            Message.of("<body>Deletes the file permanently"),
            Prefix.OFF.line("Failed to delete <rk_file>: <rk_cause>"));
}
