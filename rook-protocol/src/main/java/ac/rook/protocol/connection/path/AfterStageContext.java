/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.user.ProtocolUser;

final class AfterStageContext implements AfterContext {
    private final ProtocolUser user;
    private final CurrentPacket packet;

    AfterStageContext(ProtocolUser user, CurrentPacket packet) {
        this.user = user;
        this.packet = packet;
    }

    @Override
    public ProtocolUser user() {
        return user;
    }

    @Override
    public Origin origin() {
        return packet.origin();
    }

    @Override
    public long serial() {
        return packet.serial();
    }

    @Override
    public long nanos() {
        return packet.nanos();
    }

    @Override
    public boolean cancelled() {
        return packet.cancelled();
    }
}
