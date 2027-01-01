/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.column;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.level.chunk.ChunkSectionSink;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;
import ac.rook.protocol.world.level.chunk.section.SectionView;
import org.jspecify.annotations.Nullable;

public final class SectionWalker {
    private @Nullable SectionView view;

    public SectionView view(SectionFormat format, Buffer buffer) {
        SectionView known = view;
        if (known == null || !known.format().equals(format)) {
            known = new SectionView(format, buffer);
            view = known;
        }
        return known;
    }

    public void walk(SectionFormat format, Buffer buffer, int start, int end, int count, ChunkSectionSink sink) {
        SectionView section = view(format, buffer);
        int at = start;
        for (int index = 0; index < count; index++) {
            at = section.point(buffer, at, end);
            if (at < 0) {
                throw new IllegalStateException("Cannot read section " + index + " of " + count);
            }
            sink.section(index, section);
        }
    }
}
