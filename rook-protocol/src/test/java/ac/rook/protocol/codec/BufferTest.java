/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BufferTest {

    private static final int BEFORE = 7;
    private static final int LENGTH = 1_300;

    private final Random random = new Random(1);
    private final byte[] bytes = new byte[LENGTH];

    @Test
    void readsTheSameFromAnArrayAndFromNetty() {
        random.nextBytes(bytes);
        ByteBuffer expected = ByteBuffer.wrap(bytes);
        for (Buffer buffer : buffers()) {
            assertThat(buffer.length()).isEqualTo(LENGTH);
            for (int index = 0; index <= LENGTH - Long.BYTES; index++) {
                assertThat(buffer.byteAt(index)).isEqualTo(expected.get(index));
                assertThat(buffer.shortAt(index)).isEqualTo(expected.getShort(index));
                assertThat(buffer.intAt(index)).isEqualTo(expected.getInt(index));
                assertThat(buffer.longAt(index)).isEqualTo(expected.getLong(index));
            }
            for (int length = 0; length < LENGTH; length += 1 + random.nextInt(40)) {
                int start = random.nextInt(LENGTH - length);
                byte[] copied = Arrays.copyOfRange(bytes, start, start + length);
                assertThat(buffer.copy(start, length)).isEqualTo(copied);
                long[] longs = new long[length / Long.BYTES];
                ByteBuffer.wrap(copied).asLongBuffer().get(longs);
                long[] read = new long[longs.length];
                buffer.longsAt(start, read, read.length);
                assertThat(read).isEqualTo(longs);
                ByteBuf written = Unpooled.buffer();
                buffer.writeInto(written, start, length);
                assertThat(ByteBufUtil.getBytes(written)).isEqualTo(copied);
            }
        }
    }

    // the bytes in front of a packet and behind it belong to others, so no index or length reaches them
    @Test
    void neverReadsOutsideThePacket() {
        for (Buffer buffer : buffers()) {
            for (int index : new int[] {-1, -BEFORE, Integer.MIN_VALUE, LENGTH, LENGTH + 1, Integer.MAX_VALUE}) {
                assertThatThrownBy(() -> buffer.byteAt(index)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.shortAt(index)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.intAt(index)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.longAt(index)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.copy(index, 1)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.longsAt(index, new long[1], 1))
                        .isInstanceOf(IndexOutOfBoundsException.class);
            }
            assertThatThrownBy(() -> buffer.shortAt(LENGTH - 1)).isInstanceOf(IndexOutOfBoundsException.class);
            assertThatThrownBy(() -> buffer.intAt(LENGTH - 3)).isInstanceOf(IndexOutOfBoundsException.class);
            assertThatThrownBy(() -> buffer.longAt(LENGTH - 7)).isInstanceOf(IndexOutOfBoundsException.class);
            for (int length : new int[] {-1, LENGTH, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
                assertThatThrownBy(() -> buffer.copy(1, length)).isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> buffer.writeInto(Unpooled.buffer(), 1, length))
                        .isInstanceOf(IndexOutOfBoundsException.class);
                assertThatThrownBy(() -> new Buffer().putBytes(0, buffer, 1, length))
                        .isInstanceOf(IndexOutOfBoundsException.class);
            }
        }
    }

    @Test
    void writesNothingIntoAPacketThatCameIn() {
        Buffer packet = Buffer.ofPackets();
        packet.point(Unpooled.wrappedBuffer(bytes));

        assertThatThrownBy(() -> packet.putByte(0, 1)).isInstanceOf(UnsupportedOperationException.class);
    }

    private List<Buffer> buffers() {
        return List.of(Buffer.wrap(bytes), packet(Unpooled.buffer()), packet(Unpooled.directBuffer()));
    }

    private Buffer packet(ByteBuf within) {
        within.writeZero(BEFORE).writeBytes(bytes).writeZero(BEFORE);
        within.readerIndex(BEFORE).writerIndex(BEFORE + LENGTH);
        Buffer packet = Buffer.ofPackets();
        packet.point(within);
        return packet;
    }

    @Test
    void findsBytesOnlyInsideTheRangeGiven() {
        Buffer buffer = Buffer.wrap("a book_content b".getBytes(StandardCharsets.US_ASCII));
        byte[] name = "book_content".getBytes(StandardCharsets.US_ASCII);

        assertThat(buffer.contains(name, 0, buffer.length())).isTrue();
        assertThat(buffer.contains(name, 2, 14)).isTrue();
        assertThat(buffer.contains(name, 3, buffer.length())).isFalse();
        assertThat(buffer.contains(name, 0, 13)).isFalse();
        assertThat(buffer.contains(name, 5, 5)).isFalse();
    }
}
