/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write.batch;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.BatchLayout;
import ac.rook.core.recording.file.codec.Codec;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.schema.Schema;
import ac.rook.core.recording.file.schema.WrittenSchema;
import ac.rook.core.recording.row.Rows;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// writes the rows of a block as a batch of columns. One is enough for every file a thread writes
public final class BatchWriter {

    @Getter
    private final Codec codec;

    private final Codec fast;

    @Getter
    private final DeflateCodec deflate = new DeflateCodec();

    private final ByteWriter schemas = new ByteWriter();
    private final ByteWriter clientboundTimes = new ByteWriter();
    private final ByteWriter otherTimes = new ByteWriter();
    private final ByteWriter serials = new ByteWriter();
    private final ByteWriter payloads = new ByteWriter();
    private final List<ByteWriter> streams = List.of(schemas, clientboundTimes, otherTimes, serials, payloads);
    private final Column[] bySchema = new Column[Schema.MAX_SCHEMAS];
    private final List<Column> used = new ArrayList<>();
    private final List<Column> free = new ArrayList<>();
    private final ByteWriter bodies = new ByteWriter();
    private final ByteWriter raw = new ByteWriter();

    @Getter
    private final ByteWriter body = new ByteWriter();

    public BatchWriter(Codec codec, Codec fast) {
        this.codec = codec;
        this.fast = fast;
    }

    public BatchHeader write(Rows rows, FileState file) {
        clear();
        long firstPayload = file.payloads().count();
        long firstTime = 0;
        long previousTime = 0;
        long latest = 0;
        long clientboundSerial = 0;
        long serverboundSerial = 0;
        int events = 0;
        int marks = 0;
        while (rows.next()) {
            WrittenSchema schema = file.schemas().of(rows);
            long time = file.clock().steps(rows.nanos());
            if (events == 0) {
                firstTime = time;
                previousTime = time;
                latest = time;
            }
            (schema.clientbound() ? clientboundTimes : otherTimes).signed(time - previousTime);
            previousTime = time;
            latest = Math.max(latest, time);
            if (schema.packet() && schema.clientbound()) {
                serials.signed(rows.serial() - clientboundSerial - 1);
                clientboundSerial = rows.serial();
            } else if (schema.packet()) {
                serials.signed(rows.serial() - serverboundSerial - 1);
                serverboundSerial = rows.serial();
            }
            schemas.varLong(schema.number());
            value(rows, schema, file.payloads());
            marks |= schema.marks();
            events++;
        }
        BatchHeader header = new BatchHeader(marks, events, file.events(), firstPayload, firstTime, latest - firstTime);
        compress(header, file.encodings());
        return header;
    }

    private void clear() {
        streams.forEach(ByteWriter::clear);
        bodies.clear();
        raw.clear();
        body.clear();
        for (Column column : used) {
            bySchema[column.schema()] = null;
        }
        free.addAll(used);
        used.clear();
    }

    private void value(Rows rows, WrittenSchema schema, PayloadTable payloadTable) {
        Column column = column(schema.number());
        int from = rows.valuesStart() + schema.idBytes();
        int length = rows.valuesLength() - schema.idBytes();
        if (length >= BatchLayout.MIN_PAYLOAD_BYTES) {
            int number = payloadTable.find(rows.bytes(), from, length);
            payloads.varLong(number + 1L);
            if (number != PayloadTable.NEW) {
                column.addRepeated();
                return;
            }
        }
        column.add(rows.bytes(), from, length);
    }

    private Column column(int schema) {
        Column column = bySchema[schema];
        if (column == null) {
            column = free.isEmpty() ? new Column() : free.removeLast();
            column.start(schema);
            bySchema[schema] = column;
            used.add(column);
        }
        return column;
    }

    private void compress(BatchHeader header, ColumnEncodings encodings) {
        used.sort(Comparator.comparingInt(Column::schema));
        for (ByteWriter stream : streams) {
            raw.varLong(stream.length());
        }
        raw.varLong(used.size());
        streams.forEach(bodies::bytes);
        for (Column column : used) {
            column.write(raw, bodies, fast, encodings);
        }
        raw.bytes(bodies);
        if (raw.length() > BatchHeader.MAX_RAW_BYTES) {
            throw new IllegalStateException("A batch of " + raw.length() + " bytes");
        }
        body.varLong(codec.id());
        body.varLong(raw.length());
        header.write(body);
        codec.compress(raw.array(), raw.length(), body);
    }
}
