/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline;

import java.util.List;

public final class HandlerNames {
    public static final String DECODER = "rook_decoder";
    public static final String ENCODER = "rook_encoder";
    public static final String SERVER_DECODER = "rook_server_decoder";
    public static final String SERVER_ENCODER = "rook_server_encoder";
    public static final String CLIENT_DECODER = "rook_client_decoder";
    public static final String CLIENT_ENCODER = "rook_client_encoder";
    public static final String POSITION = "rook_position";
    public static final String CANCELLED = "rook_cancelled";
    public static final List<String> ALL = List.of(
            DECODER, ENCODER, SERVER_DECODER, SERVER_ENCODER, CLIENT_DECODER, CLIENT_ENCODER, POSITION, CANCELLED);

    private HandlerNames() {}
}
