/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketConstructor;
import ac.rook.protocol.packet.common.clientbound.connection.Disconnect;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.login.clientbound.LoginDisconnect;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.table.PacketCodecTable;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

final class DisconnectPackets {
    private final PacketCodecTable codecs;

    DisconnectPackets(PacketCodecTable codecs) {
        this.codecs = codecs;
    }

    @Nullable
    Packet of(Phase phase, Text reason) {
        if (phase.equals(Phase.LOGIN)) {
            if (create(Login.Clientbound.LOGIN_DISCONNECT) instanceof LoginDisconnect login) {
                login.reason(reason);
                return login;
            }
            return null;
        }
        PacketType<Disconnect> type = common(phase);
        if (type != null && create(type) instanceof Disconnect disconnect) {
            disconnect.reason(reason);
            return disconnect;
        }
        return null;
    }

    private static @Nullable PacketType<Disconnect> common(Phase phase) {
        if (phase.equals(Phase.CONFIGURATION)) {
            return Configuration.Clientbound.DISCONNECT;
        }
        if (phase.equals(Phase.PLAY)) {
            return Play.Clientbound.DISCONNECT;
        }
        return null;
    }

    private @Nullable Packet create(PacketType<?> type) {
        PacketConstructor constructor = codecs.constructor(type);
        return constructor == null ? null : constructor.create();
    }
}
