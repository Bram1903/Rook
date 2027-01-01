/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

// google.protobuf.Any, which every message on the channel of Lunar Client is wrapped in
record ApolloMessage(String type, ProtobufReader value) {
    private static final String TYPES = "type.googleapis.com/";
    private static final int TYPE_URL = 1;
    private static final int VALUE = 2;

    static ApolloMessage read(byte[] payload) {
        ProtobufReader any = new ProtobufReader(payload);
        String type = "";
        ProtobufReader value = any.message();
        while (any.next()) {
            if (any.field() == TYPE_URL) {
                type = any.text();
            } else if (any.field() == VALUE) {
                value = any.message();
            }
        }
        return new ApolloMessage(type.substring(type.lastIndexOf('/') + 1), value);
    }

    static byte[] write(String type, ProtobufWriter value) {
        return new ProtobufWriter()
                .text(TYPE_URL, TYPES + type)
                .message(VALUE, value)
                .toArray();
    }
}
