/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.send;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketDecoder;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class PacketWriters {
    private final Release release;
    private final ConnectionUser user;
    private final ConnectionProtocols protocols;
    private final Transport transport;

    public PacketWriters(Release release, ConnectionUser user, ConnectionProtocols protocols, Transport transport) {
        this.release = release;
        this.user = user;
        this.protocols = protocols;
        this.transport = transport;
    }

    public SentPacket write(Packet packet, Position position) {
        if (position == Position.CLIENT && !transport.distinct(Position.CLIENT)) {
            return write(packet, Position.DEFAULT);
        }
        ProtocolCodecs codecs = codecs(position);
        if (codecs == null) {
            throw new IllegalArgumentException("Failed to send " + packet.type() + unknownProtocol());
        }
        return new PacketWriter(release(codecs), codecs).write(packet, position);
    }

    public byte[] encode(Packet packet, Position position) {
        Buffer bytes = write(packet, position).bytes();
        return bytes.copy(0, bytes.length());
    }

    public <P extends Packet> P decode(PacketType<P> type, byte[] packet, Position position) {
        ProtocolCodecs codecs = codecs(position);
        if (codecs == null) {
            throw new IllegalArgumentException("Failed to decode " + type + unknownProtocol());
        }
        return new PacketDecoder(codecs).decode(type, packet, user);
    }

    private String unknownProtocol() {
        return " at Position.CLIENT for " + user + ": its protocol "
                + user.protocol().number() + " is unknown";
    }

    private Release release(ProtocolCodecs codecs) {
        Protocol protocol = codecs.ids().protocol();
        return protocol.equals(release.protocol()) ? release : Objects.requireNonNull(protocol.newest());
    }

    private @Nullable ProtocolCodecs codecs(Position position) {
        if (position != Position.CLIENT || !transport.distinct(Position.CLIENT)) {
            return protocols.server().codecs();
        }
        ProtocolInUse client = protocols.client();
        if (client != null) {
            return client.codecs();
        }
        Protocol protocol = user.protocol();
        return protocol.supported() ? protocols.of(protocol) : null;
    }
}
