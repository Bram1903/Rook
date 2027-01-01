/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.recording.snapshot.SnapshotPacket;
import ac.rook.protocol.connection.recording.snapshot.SnapshotRule;
import ac.rook.protocol.connection.recording.snapshot.StateSnapshot;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.Recorder;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public final class ConnectionRecording {
    private static final Position[] POSITIONS = {Position.DEFAULT, Position.CLIENT, Position.SERVER};
    private static final @Nullable Recording[] NONE = new Recording[0];

    private final ConnectionUser user;
    private final ConnectionProtocols protocols;
    private final Listeners listeners;
    private final LimitedLogger failures;
    private final StateSnapshot snapshot = new StateSnapshot();
    private final List<RegisteredListener<?>> called = new ArrayList<>(0);
    private @Nullable Recording[] recordings = NONE;

    public ConnectionRecording(
            ConnectionUser user, ConnectionProtocols protocols, Listeners listeners, LimitedLogger failures) {
        this.user = user;
        this.protocols = protocols;
        this.listeners = listeners;
        this.failures = failures;
    }

    public void start() {
        for (Position position : POSITIONS) {
            for (RegisteredListener<RecorderFactory> factory :
                    listeners.tables().recorders(position)) {
                start(position, factory, List.of());
            }
        }
    }

    public void startLate() {
        for (RegisteredListener<RecorderFactory> factory : listeners.tables().recorders(Position.DEFAULT)) {
            startLate(factory);
        }
    }

    public void startLate(RegisteredListener<RecorderFactory> factory) {
        start(Position.DEFAULT, factory, snapshot.packets());
    }

    // a registration and a new connection can both reach a factory first
    private void start(Position position, RegisteredListener<RecorderFactory> factory, List<SnapshotPacket> packets) {
        if (called.contains(factory)) {
            return;
        }
        called.add(factory);
        Recorder recorder = create(factory);
        if (recorder == null) {
            return;
        }
        if (recordings == NONE) {
            recordings = new Recording[POSITIONS.length];
        }
        Recording recording = recordings[position.ordinal()];
        if (recording == null) {
            recording = new Recording(user, protocols, position);
            recordings[position.ordinal()] = recording;
        }
        recording.start(factory, recorder, packets);
    }

    private @Nullable Recorder create(RegisteredListener<RecorderFactory> factory) {
        try {
            return factory.listener().create(user);
        } catch (RuntimeException thrown) {
            failures.log(Level.WARNING, thrown, () -> "Failed to start a recorder for " + user);
            return null;
        }
    }

    public void end(RegisteredListener<?> factory) {
        for (int index = 0; index < recordings.length; index++) {
            Recording recording = recordings[index];
            if (recording != null && recording.end(factory)) {
                recordings[index] = null;
            }
        }
        called.remove(factory);
    }

    public boolean recording(ReadPosition at) {
        if (recordings == NONE) {
            return false;
        }
        for (Position position : POSITIONS) {
            if (recordings[position.ordinal()] != null && at.group().contains(position)) {
                return true;
            }
        }
        return false;
    }

    public void packet(ReadPosition at, CurrentPacket packet) {
        if (recordings == NONE) {
            return;
        }
        for (Position position : POSITIONS) {
            Recording recording = at.group().contains(position) ? active(position) : null;
            if (recording != null) {
                recording.packet(packet);
            }
        }
    }

    public void unreadable(ReadPosition at, CurrentPacket packet) {
        if (!recording(at)) {
            return;
        }
        UnreadBytes unread = new UnreadBytes(at.phases().phase(packet.flow()), packet);
        for (Position position : POSITIONS) {
            Recording recording = at.group().contains(position) ? active(position) : null;
            if (recording != null) {
                recording.unreadable(unread);
            }
        }
    }

    public void snapshot(@Nullable SnapshotRule rule, CurrentPacket packet) {
        if (rule != null) {
            snapshot.add(rule, packet);
        }
    }

    public void event(UserEvent<?> event, long nanos) {
        for (int index = 0; index < recordings.length; index++) {
            Recording recording = active(POSITIONS[index]);
            if (recording != null) {
                recording.event(event, nanos);
            }
        }
    }

    public void closed(Origin by, @Nullable String reason, long nanos) {
        for (int index = 0; index < recordings.length; index++) {
            Recording recording = active(POSITIONS[index]);
            if (recording != null) {
                recording.closed(by, reason, nanos);
            }
        }
        recordings = NONE;
    }

    private @Nullable Recording active(Position position) {
        Recording recording = recordings[position.ordinal()];
        if (recording != null && !recording.update(listeners.tables().recorders(position))) {
            recordings[position.ordinal()] = null;
            return null;
        }
        return recording;
    }
}
