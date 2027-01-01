/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;
import java.util.Random;
import java.util.zip.Inflater;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CodecsTest {

    private static final byte[] ZSTD_FRAME = {0x28, (byte) 0xB5, 0x2F, (byte) 0xFD}; // the zstd frame's magic

    private final byte[] raw = raw();

    @Test
    void aSystemWithNoZstdWritesDeflateAndReadsNoZstdBlock() {
        Codecs codecs = new Codecs(Optional.empty());

        assertThat(codecs.writing()).isInstanceOf(DeflateCodec.class);
        assertThatThrownBy(() -> codecs.reading(SystemZstdCodec.ID))
                .isInstanceOf(IOException.class)
                .hasMessage("zstd is needed to read this recording, but it is not installed");
    }

    @Test
    void deflateWritesWhatTheJdksInflaterOfAnyMachineReads() throws Exception {
        Codec deflate = new Codecs(Optional.empty()).writing();
        byte[] compressed = compressed(deflate);

        Inflater inflater = new Inflater(true);
        inflater.setInput(compressed);
        byte[] read = new byte[raw.length];
        assertThat(inflater.inflate(read)).isEqualTo(raw.length);
        assertThat(read).isEqualTo(raw);
        assertThat(roundTrip(deflate, deflate)).isEqualTo(raw);
    }

    @Test
    void zstdWritesTheStandardFrameAndASystemWithZstdReadsBoth() throws IOException {
        Optional<SystemZstd> zstd = SystemZstd.find();
        assumeTrue(zstd.isPresent(), "this system has no zstd");
        Codecs writer = new Codecs(zstd);
        Codecs reader = new Codecs(SystemZstd.find());
        Codecs deflateOnly = new Codecs(Optional.empty());

        assertThat(writer.writing()).isInstanceOf(SystemZstdCodec.class);
        assertThat(Arrays.copyOf(compressed(writer.writing()), 4)).isEqualTo(ZSTD_FRAME);
        assertThat(roundTrip(writer.writing(), reader.reading(SystemZstdCodec.ID)))
                .isEqualTo(raw);
        assertThat(roundTrip(deflateOnly.writing(), reader.reading(DeflateCodec.ID)))
                .isEqualTo(raw);
    }

    private byte[] roundTrip(Codec writing, Codec reading) {
        return reading.decompress(new ByteReader(compressed(writing)), raw.length);
    }

    private byte[] compressed(Codec codec) {
        ByteWriter out = new ByteWriter();
        codec.compress(raw, raw.length, out);
        return out.toArray();
    }

    private static byte[] raw() {
        byte[] raw = new byte[100_000];
        Random random = new Random(7);
        for (int index = 0; index < raw.length; index++) {
            raw[index] = index % 2 == 0 ? (byte) (index / 64) : (byte) random.nextInt();
        }
        return raw;
    }
}
