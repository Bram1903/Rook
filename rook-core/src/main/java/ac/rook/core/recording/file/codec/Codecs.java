/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.Optional;

public final class Codecs {

    private static final int LEVEL = 3;
    private static final int FAST_LEVEL = 1;

    private final @Nullable SystemZstd zstd;
    private final DeflateCodec readingDeflate = new DeflateCodec();
    private final @Nullable Codec readingZstd;

    public Codecs(Optional<SystemZstd> zstd) {
        this.zstd = zstd.orElse(null);
        this.readingZstd =
                zstd.map(system -> new SystemZstdCodec(system, LEVEL)).orElse(null);
    }

    public static Codecs ofSystem() {
        return new Codecs(SystemZstd.find());
    }

    // for one thread
    public Codec writing() {
        return atLevel(LEVEL);
    }

    public Codec fast() {
        return atLevel(FAST_LEVEL);
    }

    // only to decompress, on any thread
    public Codec reading(long id) throws IOException {
        if (id == DeflateCodec.ID) {
            return readingDeflate;
        }
        if (id == SystemZstdCodec.ID && readingZstd != null) {
            return readingZstd;
        }
        if (id == SystemZstdCodec.ID) {
            throw new IOException("zstd is needed to read this recording, but it is not installed");
        }
        throw new IOException("Unknown codec " + id);
    }

    private Codec atLevel(int level) {
        return zstd != null ? new SystemZstdCodec(zstd, level) : new DeflateCodec();
    }
}
