/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

import java.util.SequencedMap;

public sealed interface FileRecord {

    long nanos();

    record Header(long nanos, SequencedMap<String, String> entries) implements FileRecord {}

    // the name is Mojang's, empty where the client's release has none for the id
    record Packet(long nanos, String name, int flags, String phase, long serial, String origin, byte[] bytes)
            implements FileRecord {

        public static final int CLIENTBOUND = 1;
        public static final int CANCELLED = 1 << 1;
        public static final int OWN = 1 << 2;
        public static final int REDACTED = 1 << 3;
        public static final int UNREADABLE = 1 << 4;
        public static final int CHANGED = 1 << 5;

        public boolean clientbound() {
            return (flags & CLIENTBOUND) != 0;
        }

        public boolean cancelled() {
            return (flags & CANCELLED) != 0;
        }

        public boolean own() {
            return (flags & OWN) != 0;
        }

        public boolean redacted() {
            return (flags & REDACTED) != 0;
        }

        public boolean unreadable() {
            return (flags & UNREADABLE) != 0;
        }

        public boolean changed() {
            return (flags & CHANGED) != 0;
        }
    }

    record Event(long nanos, String name, EventFields fields) implements FileRecord {

        public boolean is(EventType<?> type) {
            return name.equals(type.name());
        }
    }

    record ServerTick(long nanos, boolean end) implements FileRecord {

        public static final EventType<ServerTick> TYPE = EventType.of("tick", Field.bool("end", ServerTick::end));
    }

    record Note(long nanos, SequencedMap<String, String> entries) implements FileRecord {

        public static final EventType<Note> TYPE = EventType.of("note", Field.entries("entries", Note::entries));
    }

    record End(long nanos, String reason, SequencedMap<String, String> summary) implements FileRecord {}
}
