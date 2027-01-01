/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// an end is only known for the bytes it was found in, to the codec that found it
class CheckedEndsTest {

    private static final int LONG = 1000;
    private static final Object CODEC = new Object();

    @Test
    void forgetsWhenTheBufferPointsAtTheNextPacket() {
        ByteBuf first = Unpooled.buffer().writeZero(2 * LONG);
        Buffer buffer = Buffer.ofPackets();
        buffer.point(first);
        check(buffer, 10, 10 + LONG);
        assertThat(buffer.checkedEnds().end(10, CODEC)).isEqualTo(10 + LONG);

        buffer.point(Unpooled.buffer().writeZero(2 * LONG));

        assertThat(buffer.checkedEnds().end(10, CODEC)).isEqualTo(-1);
    }

    @Test
    void forgetsWhenABytesIsWritten() {
        Buffer buffer = Buffer.wrap(new byte[2 * LONG]);
        check(buffer, 10, 10 + LONG);

        buffer.putByte(500, 1);

        assertThat(buffer.checkedEnds().end(10, CODEC)).isEqualTo(-1);
    }

    @Test
    void knowsNoEndForAnotherCodecOrAFailedOrShortPart() {
        Buffer buffer = Buffer.wrap(new byte[4 * LONG]);
        check(buffer, 10, 10 + LONG);
        check(buffer, 20 + LONG, -1);
        check(buffer, 30 + LONG, 40 + LONG);

        assertThat(buffer.checkedEnds().end(10, new Object())).isEqualTo(-1);
        assertThat(buffer.checkedEnds().end(20 + LONG, CODEC)).isEqualTo(-1);
        assertThat(buffer.checkedEnds().end(30 + LONG, CODEC)).isEqualTo(-1);
        assertThat(buffer.checkedEnds().end(11, CODEC)).isEqualTo(-1);
    }

    @Test
    void movesWithACopyThatTakesNoNewParts() {
        Buffer buffer = Buffer.wrap(new byte[4 * LONG]);
        check(buffer, 10, 10 + LONG);
        check(buffer, 20 + LONG, 20 + 2 * LONG);

        Buffer copy = Buffer.copyOf(buffer, 15 + LONG, 30 + 2 * LONG);
        check(copy, 10 + LONG, 10 + 2 * LONG);

        assertThat(copy.checkedEnds().end(5, CODEC)).isEqualTo(5 + LONG);
        assertThat(copy.checkedEnds().end(10, CODEC)).isEqualTo(-1);
        assertThat(copy.checkedEnds().end(10 + LONG, CODEC)).isEqualTo(-1);
        // a part that ends past the copy is not whole in it
        assertThat(Buffer.copyOf(buffer, 0, LONG).checkedEnds().end(10, CODEC)).isEqualTo(-1);
    }

    private static void check(Buffer buffer, int start, int end) {
        CheckedEnds ends = buffer.checkedEnds();
        ends.close(ends.open(start), end, CODEC);
    }
}
