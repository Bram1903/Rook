/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.connection.path.Forwarder;
import ac.rook.protocol.connection.path.PacketPath;
import ac.rook.protocol.connection.path.PathDepths;
import ac.rook.protocol.connection.position.ConnectionPositions;
import ac.rook.protocol.connection.position.UserPhases;
import ac.rook.protocol.connection.read.ConnectionReader;
import ac.rook.protocol.connection.read.ItemLimit;
import ac.rook.protocol.connection.read.PacketHandler;
import ac.rook.protocol.connection.read.PositionReader;
import ac.rook.protocol.connection.read.ReadFilter;
import ac.rook.protocol.connection.recording.ConnectionRecording;
import ac.rook.protocol.connection.send.PacketSender;
import ac.rook.protocol.connection.send.PacketWriters;
import ac.rook.protocol.connection.send.SendQueue;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.connection.serial.PacketSerials;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.thread.UserThread;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

public final class Connection {
    private final long number;
    private final ProtocolLog log;
    private final ConnectionUser user;
    private final Transport transport;
    private final ConnectionSerials serials;
    private final ConnectionProtocols protocols;
    private final PacketStack stack;
    private final ConnectionEnd ending;
    private final ConnectionRecording recording;
    private final ConnectionEvents events;
    private final ConnectionPositions positions;
    private final ConnectionHolds holds;
    private final PacketWriters writers;
    private final ConnectionCloser closer;
    private final ReadFilter filter;
    private final SendQueue sends;
    private final ConnectionReader reader;

    Connection(long number, Release release, Transport transport, Connections shared) {
        Listeners listeners = shared.listeners();
        UserThread thread = new UserThread(shared.users().thread(transport.thread()), transport);

        this.number = number;
        this.log = shared.log();
        this.user = new ConnectionUser(this, release, shared.state(release, transport), thread);
        this.transport = transport;
        this.serials = new ConnectionSerials(transport);
        this.protocols = new ConnectionProtocols(release.protocol(), listeners, shared.gameData());
        this.stack = new PacketStack(transport.replacement(), shared.time());
        this.ending = new ConnectionEnd(stack);
        this.recording = new ConnectionRecording(user, protocols, listeners, log.tasks());
        this.events = new ConnectionEvents(user, listeners, recording, stack);
        this.positions = new ConnectionPositions(
                new UserPhases(transport, user.state(), events), transport, listeners, protocols);
        this.closer = new ConnectionCloser(this, transport, ending, log);
        this.holds = new ConnectionHolds(serials, stack, thread, ending, closer);
        this.writers = new PacketWriters(release, user, protocols, transport);
        this.filter = new ReadFilter(positions, recording, holds, serials);

        PathDepths depths = new PathDepths(user, protocols, holds, stack);
        ConnectionState state = new ConnectionState(user, events, protocols, ending);
        PacketPath path = new PacketPath(depths, recording, state, log.encoding());
        Forwarder forwarder = new Forwarder(transport, serials, holds, ending);

        this.sends = new SendQueue(user, stack, new PacketSender(positions, serials, path, forwarder), log.tasks());
        this.reader = new ConnectionReader(
                user,
                transport,
                ending,
                new PositionReader(
                        positions,
                        protocols,
                        new PacketHandler(serials, path, forwarder, sends),
                        closer,
                        new ItemLimit(user.state())));
    }

    void start() {
        Thread outer = user.thread().enter();
        try {
            recording.start();
            watchPipeline();
            events.dispatch(UserEvent.CONNECT);
        } finally {
            user.thread().exit(outer);
        }
    }

    public void start(Position position) {
        if (positions.at(position) != null) {
            return;
        }
        serials.follow(position);
        positions.start(position);
        if (position == Position.CLIENT
                && phase(PacketFlow.SERVERBOUND) != Phase.HANDSHAKE
                && user.protocol().supported()) {
            protocols.client(user.protocol());
        }
    }

    public boolean shouldRead(Position position, PacketFlow flow, int id) {
        return ending.stopped() || filter.shouldRead(position, flow, id);
    }

    public void close() {
        ending.transportClosed();
        end(ending.endedBy(), null);
    }

    public void close(String reason) {
        closer.close(reason);
    }

    public void closeUnreadable(PacketType<?> type) {
        closer.closeUnreadable(type);
    }

    public void disconnect(Text reason) {
        closer.disconnect(reason);
    }

    @Nullable
    String closedFor() {
        return ending.closedFor();
    }

    boolean end(Origin by, @Nullable String reason) {
        if (!ending.end()) {
            return false;
        }
        UserThread thread = user.thread();
        Thread outer = thread.enter();
        try {
            events.ended();
            recording.closed(by, reason, stack.nanos());
        } finally {
            thread.close();
            thread.exit(outer);
        }
        if (user.loggedIn()) {
            thread.users().remove(this);
        }
        thread.users().connectionClosed();
        holds.end();
        user.attachments().releaseAll();
        return true;
    }

    public void loggedIn() {
        user.thread().users().add(this);
        user.attachments().attachLate();
        user.thread().execute(recording::startLate);
        watchPipeline();
    }

    public void playerAvailable() {
        if (ending.ended()) {
            throw new IllegalStateException("Player of " + user + " cannot be available after the connection closed");
        }
        if (!user.loggedIn()) {
            throw new IllegalStateException("Player of " + user + " cannot be available before login");
        }
        user.thread().execute(() -> events.dispatch(UserEvent.PLAYER_AVAILABLE));
    }

    public void recordLate(RegisteredListener<RecorderFactory> recorders) {
        user.thread().execute(() -> recording.startLate(recorders));
    }

    public void endRecording(RegisteredListener<RecorderFactory> recorders) {
        user.thread().execute(() -> recording.end(recorders));
    }

    public void attachLate(Attachment<?> attachment) {
        user.thread().execute(() -> user.attachments().attachLate(attachment));
    }

    public void releaseHolds() {
        user.execute(holds::releaseAll);
    }

    public void watchPipeline() {
        if (pipelineWatched()) {
            transport.watchPipeline();
        }
    }

    public boolean pipelineWatched() {
        return !ending.ended() && events.listened(UserEvent.PIPELINE_CHANGED);
    }

    public void pipelineChanged(Pipeline now) {
        if (!ending.ended()) {
            events.pipelineChanged(now);
        }
    }

    long number() {
        return number;
    }

    public ConnectionUser user() {
        return user;
    }

    public ConnectionReader reader() {
        return reader;
    }

    public Phase phase(PacketFlow flow) {
        return phase(Position.DEFAULT, flow);
    }

    public Phase phase(Position position, PacketFlow flow) {
        return positions.phase(position, flow);
    }

    public PacketSerials serials(PacketFlow flow) {
        return serials.of(flow);
    }

    ProtocolLog log() {
        return log;
    }

    Transport transport() {
        return transport;
    }

    ConnectionPositions positions() {
        return positions;
    }

    ConnectionProtocols protocols() {
        return protocols;
    }

    PacketWriters writers() {
        return writers;
    }

    SendQueue sends() {
        return sends;
    }

    @Override
    public String toString() {
        return user.toString();
    }
}
