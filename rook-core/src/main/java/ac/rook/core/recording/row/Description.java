/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.row;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.file.schema.Schema;

import java.util.Arrays;

sealed interface Description {

    byte[] bytes();

    record Event(EventType<?> type) implements Description {

        @Override
        public byte[] bytes() {
            return type.description();
        }

        boolean matches(EventType<?> other) {
            return type == other || Arrays.equals(type.description(), other.description());
        }
    }

    record Packet(int flags, byte[] phase, byte[] origin, byte[] bytes) implements Description {

        static Packet of(int flags, byte[] phase, byte[] origin) {
            ByteWriter out = new ByteWriter();
            out.unsignedByte(Schema.PACKET);
            out.varLong(flags);
            out.varLong(phase.length);
            out.bytes(phase);
            out.varLong(origin.length);
            out.bytes(origin);
            return new Packet(flags, phase, origin, out.toArray());
        }

        // most rows bring the same arrays, which saves comparing their bytes
        boolean matches(int flags, byte[] phase, byte[] origin) {
            return this.flags == flags
                    && (this.phase == phase || Arrays.equals(this.phase, phase))
                    && (this.origin == origin || Arrays.equals(this.origin, origin));
        }
    }
}
