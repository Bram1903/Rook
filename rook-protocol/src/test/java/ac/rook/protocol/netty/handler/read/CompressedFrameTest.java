/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.zip.Deflater;

import static org.assertj.core.api.Assertions.assertThat;

class CompressedFrameTest {
    private static final byte[] PACKET = "a packet of some length, a packet of some length".getBytes();

    @Test
    void readsWhatIsInside() {
        assertThat(bytes(new CompressedFrame(deflated(PACKET.length)).packet())).isEqualTo(PACKET);
        assertThat(bytes(packet(0, 3))).containsExactly(3);
    }

    @Test
    void readsALengthOfUpToFiveBytes() {
        assertThat(bytes(packet(0x80, 0x80, 0x80, 0x80, 0, 3))).containsExactly(3);
        assertThat(packet(0x80, 0x80, 0x80, 0x80, 0x80, 0, 3)).isNull();
    }

    @Test
    void readsNoLengthTheBytesCannotHave() {
        assertThat(new CompressedFrame(deflated(PACKET.length + 1)).packet()).isNull();
        assertThat(packet(0xFF, 0xFF, 0xFF, 3, 1)).isNull();
        assertThat(packet(0xFF, 0xFF, 0xFF, 0xFF, 0x0F, 1)).isNull();
        assertThat(packet(3)).isNull();
        assertThat(packet()).isNull();
    }

    @Test
    void readsNoDamagedStream() {
        ByteBuf damaged = deflated(PACKET.length);
        damaged.setByte(3, ~damaged.getByte(3));

        assertThat(new CompressedFrame(damaged).packet()).isNull();
    }

    @Test
    void goesOnAsItCameUnlessItWasChanged() {
        ByteBuf arrived = deflated(PACKET.length);
        CompressedFrame frame = new CompressedFrame(arrived);
        ByteBuf packet = frame.packet();
        List<Object> out = new ArrayList<>(List.of(packet, Unpooled.wrappedBuffer(new byte[] {7, 8})));

        frame.replace(packet, out, 0);

        assertThat(out.getFirst()).isSameAs(arrived);
        assertThat(bytes((ByteBuf) out.getLast())).containsExactly(0, 7, 8);
    }

    private static @Nullable ByteBuf packet(int... frame) {
        ByteBuf bytes = Unpooled.buffer();
        for (int each : frame) {
            bytes.writeByte(each);
        }
        return new CompressedFrame(bytes).packet();
    }

    private static ByteBuf deflated(int length) {
        Deflater deflater = new Deflater();
        deflater.setInput(PACKET);
        deflater.finish();
        byte[] deflated = new byte[100];
        int size = deflater.deflate(deflated);
        return Unpooled.buffer().writeByte(length).writeBytes(deflated, 0, size);
    }

    private static byte[] bytes(ByteBuf packet) {
        return ByteBufUtil.getBytes(packet);
    }
}
