/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

// what a cancelled clientbound packet becomes, which every handler of the server's passes on as it is not a ByteBuf
public final class CancelledWrite {}
