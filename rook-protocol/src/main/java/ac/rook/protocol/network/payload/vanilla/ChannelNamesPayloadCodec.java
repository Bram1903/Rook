/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.vanilla;

import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// a name ends at a zero byte, an empty one is passed over, and each is ASCII, as Paper reads them
final class ChannelNamesPayloadCodec implements PayloadCodec<List<String>> {
    private static final int MAX_BYTES = 1_048_576;
    private static final char LAST_ASCII = 0x7f;

    @Override
    public List<String> decode(PayloadReader in) {
        byte[] bytes = in.readRemaining(MAX_BYTES);
        List<String> names = new ArrayList<>();
        int start = 0;
        for (int at = 0; at <= bytes.length; at++) {
            if (at == bytes.length || bytes[at] == 0) {
                if (at > start) {
                    names.add(new String(bytes, start, at - start, StandardCharsets.US_ASCII));
                }
                start = at + 1;
            }
        }
        return List.copyOf(names);
    }

    @Override
    public void encode(PayloadWriter out, List<String> names) {
        for (String name : names) {
            check(name);
            out.writeBytes(name.getBytes(StandardCharsets.US_ASCII));
            out.writeByte(0);
        }
    }

    private static void check(String name) {
        for (int at = 0; at < name.length(); at++) {
            char next = name.charAt(at);
            if (next == 0 || next > LAST_ASCII) {
                throw new IllegalArgumentException("Expected one ASCII name as a channel but got " + name);
            }
        }
    }
}
