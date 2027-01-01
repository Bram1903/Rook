/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.schema;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.FileRecord;

import java.util.ArrayList;
import java.util.List;

public sealed interface Schema {

    int PACKET = 1;
    int EVENT = 2;
    int MAX_SCHEMAS = 4096;
    int MAX_FIELDS = 256;

    // NO_ID where every packet has its id among its bytes
    record Packet(Description description, int id, String name) implements Schema {

        public static final int NO_ID = -1;

        public boolean clientbound() {
            return description.clientbound();
        }
    }

    record Description(int flags, String phase, String origin) {

        public static Description read(byte[] described) {
            ByteReader in = new ByteReader(described);
            in.skip(1);
            return read(in);
        }

        static Description read(ByteReader in) {
            return new Description((int) in.varLong(), in.text(), in.text());
        }

        public boolean clientbound() {
            return (flags & FileRecord.Packet.CLIENTBOUND) != 0;
        }
    }

    record Event(String name, List<FieldSchema> fields) implements Schema {

        public void write(ByteWriter out) {
            out.unsignedByte(EVENT);
            out.text(name);
            out.varLong(fields.size());
            for (FieldSchema field : fields) {
                out.text(field.name());
                out.unsignedByte(field.type());
            }
        }
    }

    record Unknown() implements Schema {}

    static Schema read(ByteReader in) {
        return switch (in.unsignedByte()) {
            case PACKET -> new Packet(Description.read(in), (int) in.varLong() + Packet.NO_ID, in.text());
            case EVENT -> new Event(in.text(), fields(in));
            default -> new Unknown();
        };
    }

    private static List<FieldSchema> fields(ByteReader in) {
        int count = in.count(MAX_FIELDS, "fields");
        List<FieldSchema> fields = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            fields.add(new FieldSchema(in.text(), in.unsignedByte()));
        }
        return fields;
    }
}
