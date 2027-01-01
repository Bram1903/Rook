/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.recording.chat.ChatReader;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.limit.LargePacketLimit;
import ac.rook.core.recording.session.redaction.Redaction;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.event.recording.Recorder;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.world.level.light.LightData;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class SessionRecorder implements Recorder {

    private static final byte[] CLIENT = text("client");
    private static final byte[] SERVER = text("server");
    private static final byte[] ROOK = text("Rook");
    private static final byte[] EXTERNAL = text("external");
    private static final byte[] NOTHING = new byte[0];

    private final Supplier<RecordingSession> sessions;
    private final BooleanSupplier keepsChat;
    private final Redaction redaction = new Redaction();
    private final LargePacketLimit largePackets = new LargePacketLimit();
    private @Nullable RecordingSession session;
    private @Nullable ChatReader chat;
    private @Nullable Phase phase;
    private byte[] phaseName = new byte[0];

    SessionRecorder(Supplier<RecordingSession> sessions, BooleanSupplier keepsChat) {
        this.sessions = sessions;
        this.keepsChat = keepsChat;
    }

    @Override
    public void packet(RecordedPacket packet) {
        RecordingSession recording = session();
        if (!recording.recording()) {
            return;
        }
        PacketType<?> type = packet.type();
        Phase packetPhase = type.phase();
        int flags = flags(packet, type);
        leaveOutLight(packet, type);
        Redaction.Copied copied = redaction.apply(packet, type);
        if (copied != Redaction.Copied.NOTHING && !fits(type.flow(), packet.length(), packet.nanos())) {
            copied = Redaction.Copied.NOTHING;
        }
        if (copied == Redaction.Copied.NOTHING) {
            flags |= FileRecord.Packet.REDACTED;
        }
        recording.packet(packet, phaseName(packetPhase), origin(packet.origin()), flags);
        if (packet.changedLength() >= 0 && copied == Redaction.Copied.WHOLE) {
            recording.changed(packet, phaseName(packetPhase), ROOK, flags);
        }
        if (Redaction.isChat(type) && keepsChat.getAsBoolean()) {
            chat(recording).read(packet).ifPresent(line -> recording.event(ChatLine.TYPE, line, packet.nanos()));
        }
    }

    private ChatReader chat(RecordingSession recording) {
        ChatReader reader = chat;
        if (reader == null) {
            reader = new ChatReader(recording.user().name());
            chat = reader;
        }
        return reader;
    }

    @Override
    public void unreadable(UnreadablePacket packet) {
        RecordingSession recording = session();
        if (!recording.recording()) {
            return;
        }
        byte[] bytes = redaction.leavesOutUnreadable(packet) ? NOTHING : packet.bytes();
        if (fits(packet.flow(), bytes.length, packet.nanos())) {
            recording.unreadable(packet, bytes, phaseName(packet.phase()), origin(packet.origin()));
        }
    }

    @Override
    public void event(UserEvent<?> event, long nanos) {
        session().event(event, nanos);
    }

    @Override
    public void closed(Origin origin, @Nullable String reason, long nanos) {
        String by = "closed by " + new String(origin(origin), StandardCharsets.UTF_8);
        session().end(reason != null ? by + ": " + reason : by, nanos);
    }

    private RecordingSession session() {
        RecordingSession found = session;
        if (found == null) {
            found = sessions.get();
            found.start();
            session = found;
        }
        return found;
    }

    private boolean fits(PacketFlow flow, int length, long nanos) {
        return flow == PacketFlow.CLIENTBOUND || largePackets.takes(length, nanos);
    }

    private int flags(RecordedPacket packet, PacketType<?> type) {
        int flags = type.flow() == PacketFlow.CLIENTBOUND ? FileRecord.Packet.CLIENTBOUND : 0;
        if (packet.cancelled()) {
            flags |= FileRecord.Packet.CANCELLED;
        }
        if (packet.origin() == Origin.ROOK) {
            flags |= FileRecord.Packet.OWN;
        }
        return flags;
    }

    private static void leaveOutLight(RecordedPacket packet, PacketType<?> type) {
        if (type.equals(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT)) {
            packet.read(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT).light(LightData.EMPTY);
        } else if (type.equals(Play.Clientbound.LIGHT_UPDATE)) {
            packet.read(Play.Clientbound.LIGHT_UPDATE).light(LightData.EMPTY);
        }
    }

    private byte[] phaseName(Phase packetPhase) {
        if (!packetPhase.equals(phase)) {
            phase = packetPhase;
            phaseName = text(packetPhase.id());
        }
        return phaseName;
    }

    private static byte[] origin(Origin origin) {
        return switch (origin) {
            case CLIENT -> CLIENT;
            case SERVER -> SERVER;
            case ROOK -> ROOK;
            case EXTERNAL -> EXTERNAL;
        };
    }

    private static byte[] text(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
