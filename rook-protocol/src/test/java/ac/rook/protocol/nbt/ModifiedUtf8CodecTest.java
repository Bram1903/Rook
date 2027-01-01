/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.Buffer;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class ModifiedUtf8CodecTest {

    private static final int STRINGS = 200_000;
    private static final int LONGEST = 40;
    // first bytes of one, two and three, a continuation, and bytes no sequence starts with
    private static final int[] BYTES = {'a', 'z', 0, 0x7F, 0xC3, 0xDF, 0xE2, 0xEF, 0x80, 0xBF, 0xA9, 0xF0, 0xFF, 0xC0};

    private final ModifiedUtf8Codec codec = new ModifiedUtf8Codec();
    private final Random random = new Random(20261227);

    // the walk that takes eight bytes at a time rejects what the walk byte by byte rejects, and counts the same
    @Test
    void checksAndCountsInOneWalkAsInTwo() {
        Buffer pointed = Buffer.ofPackets();
        int rejected = 0;
        for (int string = 0; string < STRINGS; string++) {
            byte[] bytes = string();
            int declared = (bytes[0] & 0xFF) << 8 | bytes[1] & 0xFF;
            int end = random.nextInt(4) == 0 ? random.nextInt(bytes.length + 1) : bytes.length;
            Buffer wrapped = Buffer.wrap(bytes);
            int next = codec.skip(wrapped, 0, end);
            int expected = next < 0 ? -1 : codec.characters(wrapped, 0);
            rejected += next < 0 ? 1 : 0;

            assertThat(codec.checkedCharacters(wrapped, 0, end))
                    .as("%s", (Object) bytes)
                    .isEqualTo(expected);
            ByteBuf direct = Unpooled.directBuffer(bytes.length).writeBytes(bytes);
            pointed.point(direct);
            assertThat(codec.checkedCharacters(pointed, 0, end))
                    .as("%s", (Object) bytes)
                    .isEqualTo(expected);
            direct.release();
            if (next >= 0) {
                assertThat(codec.end(wrapped, 0)).isEqualTo(next).isEqualTo(2 + declared);
            }
        }
        // both answers must come up often, or the test shows nothing
        assertThat(rejected).isBetween(STRINGS / 10, STRINGS * 9 / 10);
    }

    private byte[] string() {
        int length = random.nextInt(LONGEST);
        byte[] bytes = new byte[2 + length + random.nextInt(3)];
        bytes[1] = (byte) (random.nextInt(8) == 0 ? length + 1 + random.nextInt(4) : length);
        int at = 2;
        while (at < bytes.length) {
            int kind = random.nextInt(10);
            if (kind < 5) {
                bytes[at++] = (byte) ('a' + random.nextInt(26));
            } else if (kind < 7 && at + 1 < bytes.length) {
                bytes[at++] = (byte) (0xC0 | random.nextInt(32));
                bytes[at++] = (byte) (0x80 | random.nextInt(64));
            } else if (kind < 9 && at + 2 < bytes.length) {
                bytes[at++] = (byte) (0xE0 | random.nextInt(16));
                bytes[at++] = (byte) (0x80 | random.nextInt(64));
                bytes[at++] = (byte) (0x80 | random.nextInt(64));
            } else {
                bytes[at++] = (byte) BYTES[random.nextInt(BYTES.length)];
            }
        }
        if (random.nextInt(3) == 0 && bytes.length > 2) {
            bytes[2 + random.nextInt(bytes.length - 2)] = (byte) BYTES[random.nextInt(BYTES.length)];
        }
        return bytes;
    }
}
