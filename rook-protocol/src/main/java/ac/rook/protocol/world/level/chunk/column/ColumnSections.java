/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.column;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.section.MutableSection;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;
import ac.rook.protocol.world.level.chunk.section.SectionView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ColumnSections {
    private final SectionFormat format;
    private final List<MutableSection> sections;
    private final byte[] rest;

    private ColumnSections(SectionFormat format, List<MutableSection> sections, byte[] rest) {
        this.format = format;
        this.sections = sections;
        this.rest = rest;
    }

    public static ColumnSections read(SectionFormat format, Buffer buffer, int end, int count, Runnable changed) {
        SectionView view = new SectionView(format, buffer);
        List<MutableSection> sections = new ArrayList<>(count);
        int at = 0;
        for (int index = 0; index < count; index++) {
            at = view.point(buffer, at, end);
            if (at < 0) {
                throw new IllegalStateException("Cannot read section " + index + " of " + count);
            }
            sections.add(MutableSection.copyOf(view, changed));
        }
        return new ColumnSections(format, sections, new ByteSpan(buffer, at, end).copy());
    }

    public static ColumnSections empty(SectionFormat format, int count, Runnable changed) {
        List<MutableSection> sections = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            sections.add(MutableSection.empty(format, changed));
        }
        return new ColumnSections(format, sections, new byte[0]);
    }

    // a chunk Rook made holds values of any release, and is written in the format of the release it goes to
    public ColumnSections in(SectionFormat target) {
        if (target.equals(format)) {
            return this;
        }
        List<MutableSection> written = new ArrayList<>(sections.size());
        for (MutableSection section : sections) {
            written.add(section.in(target));
        }
        return new ColumnSections(target, written, new byte[0]);
    }

    public int count() {
        return sections.size();
    }

    public List<ChunkSection> list() {
        return Collections.unmodifiableList(sections);
    }

    public int encode(Buffer buffer) {
        int at = 0;
        for (MutableSection section : sections) {
            at = section.encode(buffer, at);
        }
        for (byte next : rest) {
            buffer.putByte(at++, next);
        }
        return at;
    }
}
