/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.Outcome;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.recording.ConnectionRecording;
import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.StageListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.table.PacketRow;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.packet.Packet;
import org.jspecify.annotations.Nullable;

import java.util.logging.Level;

public final class PacketPath {
    private final PathDepths depths;
    private final ConnectionRecording recording;
    private final ConnectionState state;
    private final LimitedLogger failures;
    private final CheckedPacket checked = new CheckedPacket();

    public PacketPath(PathDepths depths, ConnectionRecording recording, ConnectionState state, LimitedLogger failures) {
        this.depths = depths;
        this.recording = recording;
        this.state = state;
        this.failures = failures;
    }

    public CurrentPacket next() {
        return depths.next();
    }

    public void run(ReadPosition at, @Nullable PacketRow row, CurrentPacket packet) {
        PathDepth depth = depths.enter();
        try {
            if (row != null && packet.origin() == Origin.CLIENT) {
                handleClient(at, row, packet, depth);
            } else if (row != null) {
                handle(at, row, packet, depth);
            } else if (packet.type() != null) {
                recording.packet(at, packet);
            } else {
                recording.unreadable(at, packet);
            }
        } finally {
            depths.leave();
        }
    }

    // read by the server alone, it would leave the client's state here behind the one there
    private void handleClient(ReadPosition at, PacketRow row, CurrentPacket packet, PathDepth depth) {
        try {
            handle(at, row, packet, depth);
        } catch (RuntimeException thrown) {
            failures.log(Level.WARNING, thrown, () -> "Failed to read " + row.type());
            packet.outcome(Outcome.UNREADABLE);
        }
    }

    private void handle(ReadPosition at, PacketRow row, CurrentPacket packet, PathDepth depth) {
        Packet decoded = depth.packets(at.position()).of(packet);
        FieldValues values = decoded.values();
        values.read(packet.bytes(), packet.fieldsStart(), packet.end());
        values.open(false);
        if (packet.origin() == Origin.CLIENT && !checked.valid(decoded, packet)) {
            values.close();
            packet.outcome(Outcome.UNREADABLE);
            recording.unreadable(at, packet);
            return;
        }
        row.changes().prepare(decoded, state);
        if (packet.origin() != Origin.ROOK && row.listeners().listen().length > 0) {
            values.open(true);
            depth.listen().open(at);
            listen(row.listeners().listen(), decoded, depth.listen(), packet);
            depth.listen().close();
            if (!packet.cancelled() && values.changed()) {
                encode(values, packet);
            }
        }
        values.open(false);
        after(row.listeners().after(), decoded, depth.after());
        recording.packet(at, packet);
        if (!packet.cancelled()) {
            row.changes().apply(decoded, at.phases(), state);
            recording.snapshot(row.changes().snapshot(), packet);
        }
        values.close();
    }

    private static void listen(
            RegisteredListener<StageListener<Packet, ListenContext>>[] listeners,
            Packet packet,
            ListenStageContext context,
            CurrentPacket current) {
        for (RegisteredListener<StageListener<Packet, ListenContext>> listener : listeners) {
            try {
                listener.listener().handle(packet, context);
            } catch (Exception thrown) {
                failed(listener, packet, thrown);
            }
            if (current.cancelled()) {
                return;
            }
        }
    }

    private static void after(
            RegisteredListener<StageListener<Packet, AfterContext>>[] listeners,
            Packet packet,
            AfterStageContext context) {
        for (RegisteredListener<StageListener<Packet, AfterContext>> listener : listeners) {
            try {
                listener.listener().handle(packet, context);
            } catch (Exception thrown) {
                failed(listener, packet, thrown);
            }
        }
    }

    private static void failed(RegisteredListener<?> listener, Packet packet, Exception thrown) {
        listener.failures().log(Level.WARNING, thrown, () -> "Failed to handle " + packet.type());
    }

    // the id goes on as it came, and a change that cannot be written leaves the packet as it was
    private void encode(FieldValues values, CurrentPacket packet) {
        int idLength = packet.fieldsStart() - packet.start();
        Buffer out = packet.replacement();
        try {
            out.putBytes(0, packet.bytes(), packet.start(), idLength);
            packet.change(values.encode(out, idLength));
        } catch (RuntimeException thrown) {
            failures.log(Level.WARNING, thrown, () -> "Failed to encode the changed " + values.type());
        }
    }
}
