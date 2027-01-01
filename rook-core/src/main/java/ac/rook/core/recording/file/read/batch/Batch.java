/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read.batch;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.BatchLayout;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.container.record.StoredRecord;
import ac.rook.core.recording.file.schema.Schema;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// the events of a batch in their order. The getters are of the event next() moved to
public final class Batch {

    private final Map<Integer, Schema> schemas;
    private final Map<Integer, StoredColumn> columns = new HashMap<>();
    private final ByteReader schemaNumbers;
    private final ByteReader clientboundTimes;
    private final ByteReader otherTimes;
    private final ByteReader serials;
    private final ByteReader payloads;
    private int left;
    private long nextPayload;
    private long clientboundSerial;
    private long serverboundSerial;

    @Getter
    private Schema schema = new Schema.Unknown();

    @Getter
    private long time;

    @Getter
    private long serial;

    // null where payload() is the number of an earlier one
    @Getter
    private @Nullable ByteReader values;

    @Getter
    private long payload;

    private Batch(BatchHeader header, byte[] raw, Map<Integer, Schema> schemas) {
        ByteReader in = new ByteReader(raw);
        long[] lengths = new long[BatchLayout.STREAMS];
        for (int index = 0; index < lengths.length; index++) {
            lengths[index] = in.varLong();
        }
        int count = in.count(Schema.MAX_SCHEMAS, "columns");
        List<StoredColumn.Head> heads = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            heads.add(StoredColumn.Head.read(in, header.events()));
        }

        this.schemas = schemas;
        this.schemaNumbers = in.part(lengths[0]);
        this.clientboundTimes = in.part(lengths[1]);
        this.otherTimes = in.part(lengths[2]);
        this.serials = in.part(lengths[3]);
        this.payloads = in.part(lengths[4]);
        this.left = header.events();
        this.nextPayload = header.firstPayload();
        this.time = header.firstTime();

        for (StoredColumn.Head column : heads) {
            columns.put(column.schema(), column.read(in));
        }
    }

    static Batch read(StoredRecord batch, Codecs codecs, Map<Integer, Schema> schemas) throws IOException {
        ByteReader in = new ByteReader(batch.body());
        long codec = in.varLong();
        int rawLength = in.count(BatchHeader.MAX_RAW_BYTES, "bytes in a batch");
        BatchHeader header = BatchHeader.read(in);
        return new Batch(header, codecs.reading(codec).decompress(in, rawLength), schemas);
    }

    static int rawLength(StoredRecord batch) {
        ByteReader in = new ByteReader(batch.body());
        in.varLong();
        return in.count(BatchHeader.MAX_RAW_BYTES, "bytes in a batch");
    }

    public static BatchHeader header(StoredRecord batch) {
        ByteReader in = new ByteReader(batch.body());
        in.varLong();
        in.varLong();
        return BatchHeader.read(in);
    }

    boolean next() {
        if (left == 0) {
            return false;
        }
        left--;
        int number = (int) schemaNumbers.varLong();
        Schema next = schemas.get(number);
        StoredColumn column = columns.get(number);
        if (next == null || column == null) {
            throw new IllegalStateException("No schema " + number);
        }
        schema = next;
        time += (clientbound(next) ? clientboundTimes : otherTimes).signed();
        serial = next instanceof Schema.Packet packet ? serial(packet.clientbound()) : 0;
        values = column.next();
        if (values == null) {
            payload = payloads.varLong() - 1;
        } else if (values.left() >= BatchLayout.MIN_PAYLOAD_BYTES) {
            payloads.varLong();
            payload = nextPayload++;
        }
        return true;
    }

    boolean hasNewPayload() {
        return values != null && values.left() >= BatchLayout.MIN_PAYLOAD_BYTES;
    }

    private long serial(boolean clientbound) {
        if (clientbound) {
            clientboundSerial += serials.signed() + 1;
            return clientboundSerial;
        }
        serverboundSerial += serials.signed() + 1;
        return serverboundSerial;
    }

    private static boolean clientbound(Schema schema) {
        return schema instanceof Schema.Packet packet && packet.clientbound();
    }
}
