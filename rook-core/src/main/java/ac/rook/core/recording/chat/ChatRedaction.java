/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.chat;

import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.file.FileRecord;

import java.util.function.UnaryOperator;

public final class ChatRedaction implements UnaryOperator<FileRecord> {

    public static final String REDACTED = "<REDACTED>";

    @Override
    public FileRecord apply(FileRecord record) {
        return record instanceof FileRecord.Event event
                ? new FileRecord.Event(event.nanos(), event.name(), redacted(event))
                : record;
    }

    private static EventFields redacted(FileRecord.Event event) {
        EventFields fields = event.fields();
        if (event.is(ChatLine.TYPE)) {
            return fields.withText(ChatLine.MESSAGE, REDACTED);
        }
        if (event.is(PluginEntry.TYPE) && fields.text("type").equals(PluginEntry.Type.CHAT.name())) {
            return fields.withText(PluginEntry.DETAILS, REDACTED).withoutEntries(PluginEntry.DATA);
        }
        return fields;
    }
}
