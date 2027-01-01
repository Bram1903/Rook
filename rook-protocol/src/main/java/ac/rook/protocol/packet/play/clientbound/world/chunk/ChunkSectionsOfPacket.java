/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.ChunkSectionSink;
import ac.rook.protocol.world.level.chunk.column.ColumnHeight;
import ac.rook.protocol.world.level.chunk.column.ColumnSections;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.column.SectionWalker;

import java.util.List;

public final class ChunkSectionsOfPacket {
    private static final ColumnHeight HEIGHT = new ColumnHeight();

    private final SectionWalker walker = new SectionWalker();

    public void walk(
            FieldValues values, NullableField<Object> field, DimensionTypeDefinition dimension, ChunkSectionSink sink) {
        if (!(values.fieldCodec(field) instanceof SectionBlobFieldCodec codec)) {
            return;
        }
        int count = HEIGHT.sections(dimension);
        if (values.sent(field)) {
            Buffer buffer = values.sentBuffer();
            int start = SectionBlobFieldCodec.dataStart(buffer, values.sentStart(field));
            walker.walk(codec.format(), buffer, start, values.sentEnd(field), count, sink);
            return;
        }
        Object stored = values.objectOrNull(field.index());
        if (stored instanceof SectionBlob blob) {
            walker.walk(codec.format(), blob.buffer(), 0, blob.buffer().length(), count, sink);
        } else if (stored instanceof ColumnSections sections) {
            List<ChunkSection> list = sections.list();
            for (int index = 0; index < list.size(); index++) {
                sink.section(index, list.get(index));
            }
        }
    }

    public List<ChunkSection> list(FieldValues values, NullableField<Object> field, DimensionTypeDefinition dimension) {
        if (!(values.fieldCodec(field) instanceof SectionBlobFieldCodec codec)) {
            return List.of();
        }
        int count = HEIGHT.sections(dimension);
        Object stored = values.objectOrNull(field.index());
        if (stored instanceof ColumnSections sections) {
            if (sections.count() != count) {
                throw new IllegalArgumentException(
                        "Expected " + count + " sections but the packet holds " + sections.count());
            }
            return sections.list();
        }
        Runnable changed = () -> values.set(field, values.objectOrNull(field.index()));
        ColumnSections sections = stored instanceof SectionBlob blob
                ? ColumnSections.read(
                        codec.format(), blob.buffer(), blob.buffer().length(), count, changed)
                : ColumnSections.empty(values.created() ? codec.format().stored() : codec.format(), count, changed);
        values.storeDerived(field, sections);
        return sections.list();
    }
}
