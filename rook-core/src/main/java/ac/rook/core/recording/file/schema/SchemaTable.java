/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.schema;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.row.Rows;

public final class SchemaTable {

    private final PacketNames names;
    private final SchemaIndex index = new SchemaIndex();
    private final ByteWriter all = new ByteWriter();
    private int count;
    private int written;
    private int writtenBytes;

    public SchemaTable(PacketNames names) {
        this.names = names;
    }

    public WrittenSchema of(Rows row) {
        int id = row.packet() ? id(row) : Schema.Packet.NO_ID;
        WrittenSchema known = index.find(row.number(), id);
        if (known != null) {
            return known;
        }
        return row.packet() ? packet(row, id) : add(row, id, row.description(), 0);
    }

    public boolean hasNew() {
        return written < count;
    }

    public ByteWriter takeNew() {
        ByteWriter body = body(written, writtenBytes);
        written = count;
        writtenBytes = all.length();
        return body;
    }

    public ByteWriter all() {
        return body(0, 0);
    }

    // an id without a name shares one schema with every other, since the client picks what it sends
    private WrittenSchema packet(Rows row, int id) {
        String name = name(row, id);
        if (!name.isEmpty()) {
            return add(row, id, schemaOf(row, id, name), ByteWriter.varLongSize(id));
        }
        WrittenSchema known = index.find(row.number(), Schema.Packet.NO_ID);
        return known != null ? known : add(row, Schema.Packet.NO_ID, schemaOf(row, Schema.Packet.NO_ID, name), 0);
    }

    private String name(Rows row, int id) {
        if (id == Schema.Packet.NO_ID) {
            return PacketNames.UNKNOWN;
        }
        Schema.Description description = Schema.Description.read(row.description());
        return names.name(description.phase(), description.clientbound(), id);
    }

    private WrittenSchema add(Rows row, int id, byte[] schema, int idBytes) {
        if (count == Schema.MAX_SCHEMAS) {
            throw new IllegalStateException("More than " + Schema.MAX_SCHEMAS + " schemas");
        }
        all.varLong(schema.length);
        all.bytes(schema);
        WrittenSchema added = WrittenSchema.of(count, Schema.read(new ByteReader(schema)), idBytes);
        index.put(row.number(), id, added);
        count++;
        return added;
    }

    private ByteWriter body(int first, int from) {
        ByteWriter body = new ByteWriter();
        body.varLong(first);
        body.varLong(count - first);
        body.bytes(all.array(), from, all.length() - from);
        return body;
    }

    private static byte[] schemaOf(Rows row, int id, String name) {
        ByteWriter schema = new ByteWriter();
        schema.bytes(row.description());
        schema.varLong(id - Schema.Packet.NO_ID);
        schema.text(name);
        return schema.toArray();
    }

    // NO_ID where the client wrote it with more bytes than needed, so the packet keeps its bytes
    private static int id(Rows row) {
        ByteReader values = new ByteReader(row.bytes(), row.valuesStart(), row.valuesLength());
        long id = 0;
        for (int shift = 0; shift < Integer.SIZE && values.left() > 0; shift += 7) {
            int next = values.unsignedByte();
            id |= (long) (next & 0x7F) << shift;
            if ((next & 0x80) == 0) {
                boolean shortest = ByteWriter.varLongSize(id) == values.position() - row.valuesStart();
                return shortest && id < Integer.MAX_VALUE ? (int) id : Schema.Packet.NO_ID;
            }
        }
        return Schema.Packet.NO_ID;
    }
}
