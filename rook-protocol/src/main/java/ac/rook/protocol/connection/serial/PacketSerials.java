/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.serial;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

public final class PacketSerials {
    private final PacketFlow flow;
    private final Transport transport;
    private final Position ringed;
    private final Position beforeTranslator;
    private final Position afterTranslator;
    private final CurrentPacket unread;
    private EnteringPacket entering = new EnteringPacket(null);
    private @Nullable PacketRing ring;
    private @Nullable TranslatorQueue translator;
    private long last;

    PacketSerials(PacketFlow flow, Transport transport) {
        boolean clientbound = flow == PacketFlow.CLIENTBOUND;

        this.flow = flow;
        this.transport = transport;
        this.ringed = clientbound ? Position.SERVER : Position.DEFAULT;
        this.beforeTranslator = clientbound ? Position.DEFAULT : Position.CLIENT;
        this.afterTranslator = clientbound ? Position.CLIENT : Position.DEFAULT;
        this.unread = new CurrentPacket(transport.replacement());
    }

    void follow(Position position) {
        if (position == Position.SERVER && ring == null) {
            ring = new PacketRing(transport);
        } else if (position == Position.CLIENT && translator == null) {
            translator = new TranslatorQueue();
        }
    }

    public boolean follows(Position position) {
        return ring != null && position == ringed
                || translator != null && (position == beforeTranslator || position == afterTranslator);
    }

    public boolean sending() {
        return entering.sent() != null;
    }

    public long last() {
        return last;
    }

    public long next() {
        return ++last;
    }

    // the next packet is one more that a translator made of the last
    public void repeatLast() {
        last--;
    }

    public void number(Position position, CurrentPacket packet) {
        number(position, packet, null);
    }

    // the transport's own object identifies a packet best, and is looked up only where a ring looks for it
    private void number(Position position, CurrentPacket packet, @Nullable Object message) {
        TranslatorQueue translator = this.translator;
        if (translator != null && position == afterTranslator) {
            numberTranslated(translator, packet);
            return;
        }
        if (translator != null && position == beforeTranslator && !entering.entered()) {
            translator.start();
        }
        PacketRing ring = this.ring;
        if (ring == null || position == first()) {
            numberFirst(packet);
        } else if (!ring.findMessage(message != null ? message : transport.arrived(), packet)) {
            if (entering.entered()) {
                entering.number(packet);
            } else if (!ring.findBytes(packet)) {
                packet.number(next(), Origin.EXTERNAL, null);
            }
        }
    }

    private Position first() {
        if (flow == PacketFlow.CLIENTBOUND) {
            return Position.SERVER;
        }
        return translator != null ? Position.CLIENT : Position.DEFAULT;
    }

    private void numberFirst(CurrentPacket packet) {
        if (entering.entered()) {
            entering.number(packet);
        } else {
            packet.number(next(), flow == PacketFlow.CLIENTBOUND ? Origin.SERVER : Origin.CLIENT, null);
        }
    }

    private void numberTranslated(TranslatorQueue translator, CurrentPacket packet) {
        if (entering.entered()) {
            entering.number(packet);
            packet.number(packet.serial(), packet.origin(), null);
        } else if (!translator.number(packet)) {
            numberFirst(packet);
        }
    }

    public void passed(Position position, CurrentPacket packet, Object message) {
        if (ring != null && position == ringed) {
            ring.add(message, packet);
        }
        if (translator != null && position == beforeTranslator) {
            translator.add(packet);
        }
    }

    public void passedUnread(Position position, Object message, Buffer bytes, int id) {
        unread.pointUnread(flow, bytes, id);
        number(position, unread, message);
        passed(position, unread, message);
    }

    public void send(Position position, CurrentPacket packet) {
        entering = entering.enter(packet);
        Object later;
        try {
            later = transport.send(position, packet);
        } finally {
            entering = entering.leave();
        }
        if (later != null) {
            passed(position, packet, later);
        }
    }
}
