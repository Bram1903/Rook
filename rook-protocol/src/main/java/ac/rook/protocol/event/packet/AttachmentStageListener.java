/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.packet;

import ac.rook.protocol.packet.Packet;

@FunctionalInterface
public interface AttachmentStageListener<P extends Packet, T, C> {

    void handle(P packet, T attached, C context);
}
