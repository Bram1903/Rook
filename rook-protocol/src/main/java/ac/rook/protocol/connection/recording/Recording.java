/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.path.ConnectionPackets;
import ac.rook.protocol.connection.recording.snapshot.SnapshotPacket;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.Recorder;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;

final class Recording {
    private static final RecorderPacket[] NO_DEPTHS = new RecorderPacket[0];

    private final List<StartedRecorder> started = new ArrayList<>();
    private final ConnectionUser user;
    private final ConnectionProtocols protocols;
    private final Position position;
    private ProtocolInUse protocol;
    // a recorder that sends is called again inside its own call, so each depth has a packet of its own
    private RecorderPacket[] depths = NO_DEPTHS;
    private int depth;
    private RegisteredListener<?> @Nullable [] seen;

    Recording(ConnectionUser user, ConnectionProtocols protocols, Position position) {
        this.user = user;
        this.protocols = protocols;
        this.position = position;
        this.protocol = protocols.at(position);
    }

    // a recorder that starts late reads the snapshot of the connection before anything that travels
    void start(RegisteredListener<?> registration, Recorder recorder, List<SnapshotPacket> snapshot) {
        StartedRecorder each = new StartedRecorder(registration, recorder);
        started.add(each);
        for (SnapshotPacket packet : snapshot) {
            RecorderPacket recorded = point(packet.current());
            depth++;
            try {
                call(each, recorded);
            } finally {
                depth--;
            }
        }
    }

    boolean end(RegisteredListener<?> registration) {
        started.removeIf(each -> each.registration().equals(registration));
        return started.isEmpty();
    }

    boolean update(RegisteredListener<?>[] registered) {
        if (registered != seen) {
            seen = registered;
            started.removeIf(each -> !registered(registered, each.registration()));
        }
        return !started.isEmpty();
    }

    private static boolean registered(RegisteredListener<?>[] registered, RegisteredListener<?> registration) {
        for (RegisteredListener<?> recorders : registered) {
            if (recorders.equals(registration)) {
                return true;
            }
        }
        return false;
    }

    void packet(CurrentPacket packet) {
        RecorderPacket recorded = point(packet);
        depth++;
        try {
            // by index, as this runs for every packet and an iterator would be allocated
            for (int index = 0; index < started.size(); index++) {
                call(started.get(index), recorded);
            }
        } finally {
            depth--;
        }
    }

    void unreadable(UnreadablePacket packet) {
        for (StartedRecorder each : started) {
            try {
                each.recorder().unreadable(packet);
            } catch (Exception thrown) {
                failed(each, thrown, () -> "Failed to record an unreadable packet");
            }
        }
    }

    void event(UserEvent<?> event, long nanos) {
        for (StartedRecorder each : started) {
            try {
                each.recorder().event(event, nanos);
            } catch (Exception thrown) {
                failed(each, thrown, () -> "Failed to record " + event);
            }
        }
    }

    void closed(Origin origin, @Nullable String reason, long nanos) {
        for (StartedRecorder each : started) {
            try {
                each.recorder().closed(origin, reason, nanos);
            } catch (Exception thrown) {
                failed(each, thrown, () -> "Failed to record the end of a connection");
            }
        }
        started.clear();
    }

    // nearest the client the protocol is read from the handshake, after the recorders there started
    private RecorderPacket point(CurrentPacket packet) {
        ProtocolInUse now = protocols.at(position);
        if (now != protocol) {
            protocol = now;
            depths = NO_DEPTHS;
        }
        if (depth >= depths.length) {
            RecorderPacket[] grown = Arrays.copyOf(depths, depth + 1);
            for (int index = depths.length; index < grown.length; index++) {
                grown[index] =
                        new RecorderPacket(new ConnectionPackets(now.codecs().table(), user), user);
            }
            depths = grown;
        }
        RecorderPacket recorded = depths[depth];
        recorded.point(packet);
        return recorded;
    }

    private static void call(StartedRecorder each, RecorderPacket recorded) {
        recorded.open();
        try {
            each.recorder().packet(recorded);
        } catch (Exception thrown) {
            failed(each, thrown, () -> "Failed to record " + recorded.packetType());
        } finally {
            recorded.close();
        }
    }

    private static void failed(StartedRecorder each, Exception thrown, Supplier<String> message) {
        each.registration().failures().log(Level.WARNING, thrown, message);
    }

    private record StartedRecorder(RegisteredListener<?> registration, Recorder recorder) {}
}
