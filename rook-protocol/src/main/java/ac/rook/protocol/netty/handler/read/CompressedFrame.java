/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import io.netty.buffer.ByteBuf;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

// a packet as vanilla's CompressionEncoder writes it: its length and the deflated bytes, or 0 and the bytes as they are
final class CompressedFrame {
    private static final int MAX_LENGTH = 8_388_608;
    private static final int MAX_LENGTH_BYTES = 5;
    // deflate makes nothing smaller than that
    private static final long BEST_RATIO = 1032;

    private final ByteBuf frame;

    CompressedFrame(ByteBuf frame) {
        this.frame = frame;
    }

    @Nullable
    ByteBuf packet() {
        ByteBuf bytes = frame.duplicate();
        int length = length(bytes);
        if (length < 0 || length > MAX_LENGTH || length > bytes.readableBytes() * BEST_RATIO) {
            return null;
        }
        if (length == 0) {
            return frame.alloc().buffer(bytes.readableBytes()).writeBytes(bytes);
        }
        byte[] packet = inflate(bytes, length);
        return packet == null ? null : frame.alloc().buffer(length).writeBytes(packet);
    }

    // vanilla's client reads a packet of any length that is not deflated
    @SuppressWarnings("ReferenceEquality")
    void replace(ByteBuf packet, List<Object> out, int from) {
        for (int index = from; index < out.size(); index++) {
            if (!(out.get(index) instanceof ByteBuf forwarded)) {
                continue;
            }
            out.set(
                    index,
                    forwarded == packet
                            ? frame.retain()
                            : frame.alloc()
                                    .buffer(forwarded.readableBytes() + 1)
                                    .writeByte(0)
                                    .writeBytes(forwarded));
            forwarded.release();
        }
    }

    private static int length(ByteBuf bytes) {
        int length = 0;
        for (int index = 0; index < MAX_LENGTH_BYTES && bytes.isReadable(); index++) {
            byte next = bytes.readByte();
            length |= (next & 0x7F) << (7 * index);
            if ((next & 0x80) == 0) {
                return length;
            }
        }
        return -1;
    }

    private static byte @Nullable [] inflate(ByteBuf deflated, int length) {
        byte[] input = new byte[deflated.readableBytes()];
        deflated.readBytes(input);
        byte[] packet = new byte[length];
        try (Inflater inflater = new Inflater()) {
            inflater.setInput(input);
            return inflater.inflate(packet) == length ? packet : null;
        } catch (DataFormatException damaged) {
            return null;
        }
    }
}
