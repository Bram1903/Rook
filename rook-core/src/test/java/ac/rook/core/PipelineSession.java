/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.Recording;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.pipeline.PipelineConnection;
import ac.rook.protocol.headless.pipeline.PipelineOutput;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

// one client in play on the headless platform with the server's position apart from the client's, where the test is the
// plugin between them: each packet to the server is handed to between, which passes it on when it likes
public final class PipelineSession implements TestConnection, PipelineOutput {

    private final HeadlessProtocol platform = HeadlessProtocol.start(Logger.getLogger(PipelineSession.class.getName()));
    private final RookProtocol rook = platform.protocol();
    private final Attachment<RookPlayer> players;
    private final PipelineConnection pipeline;
    private final ArrayDeque<byte[]> arriving = new ArrayDeque<>();
    private final List<byte[]> betweenSaw = new ArrayList<>();
    private final List<byte[]> toServer = new ArrayList<>();
    private final List<byte[]> toClient = new ArrayList<>();
    private Between between = (packet, session) -> session.passToServer(packet);
    private long nanos;
    private boolean playing;

    // a plugin between the two positions, which may pass a packet now, later, never, or with one of its own
    public interface Between {
        void arrived(byte[] packet, PipelineSession session);
    }

    public PipelineSession(Release release, CheckRegistry registry, ConfigHolder config, MitigationListener listener) {
        players = RookCore.start(
                rook,
                registry,
                config,
                new RookCore.Platform(_ -> Recording.none(), ViolationListener.none(), listener));
        pipeline = platform.connect(release, null, this);
        login(release);
        playing = true;
    }

    public PipelineSession(Release release, CheckRegistry registry) {
        this(release, registry, new ConfigHolder(RookConfig.defaults(registry)), MitigationListener.none());
    }

    public RookProtocol rook() {
        return rook;
    }

    public RookPlayer player() {
        return onThread(user -> user.require(players));
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
        platform.advanceTo(nanos);
    }

    public void between(Between between) {
        this.between = between;
    }

    public List<byte[]> betweenSaw() {
        return betweenSaw;
    }

    public List<byte[]> toServer() {
        return toServer;
    }

    // as the plugin between saw it
    public List<byte[]> toClient() {
        return toClient;
    }

    public void serverTickStart() {
        execute(player -> player.serverTicks().serverTickStart(nanos));
    }

    public void serverTickEnd() {
        execute(player -> player.serverTicks().serverTickEnd(nanos));
    }

    private void execute(Consumer<RookPlayer> task) {
        onThread(user -> {
            task.accept(user.require(players));
            return true;
        });
    }

    // the same array is the same packet, and a new one a packet of the plugin's own
    public void passToServer(byte[] packet) {
        pipeline.serverbound(Position.SERVER, packet, nanos);
    }

    public <P extends Packet> byte[] encode(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        return onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT));
    }

    @Override
    public <P extends Packet> byte[] send(PacketType<P> type, Consumer<P> fields) {
        byte[] bytes = encode(type, fields);
        pipeline.serverbound(bytes.clone(), nanos);
        while (!arriving.isEmpty()) {
            between.arrived(arriving.removeFirst(), this);
        }
        return bytes;
    }

    @Override
    public <P extends Packet> void sendToClient(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        pipeline.clientbound(onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT)), nanos);
    }

    // by the plugin between, so it never passes the server's position
    public <P extends Packet> void sendToClientBetween(PacketType<P> type, Consumer<P> fields) {
        pipeline.clientbound(Position.DEFAULT, encode(type, fields), nanos);
    }

    // what passes the server's position toward the client goes on at the client's, which passes it to the client
    @Override
    public void clientbound(Position position, byte[] packet) {
        if (position.equals(Position.SERVER)) {
            if (playing) {
                toClient.add(packet.clone());
            }
            pipeline.clientbound(Position.DEFAULT, packet, nanos);
        }
    }

    // what the plugin between saw and what reached the server are counted from the play phase on
    @Override
    public void serverbound(Position position, byte[] packet) {
        if (position.equals(Position.SERVER)) {
            if (playing) {
                toServer.add(packet.clone());
            }
            return;
        }
        if (playing) {
            betweenSaw.add(packet.clone());
        }
        arriving.addLast(packet);
    }

    @Override
    public void closed(Origin by, @Nullable String reason) {
        throw new AssertionError("Closed by " + by + ": " + reason);
    }

    private <T> T onThread(Function<ProtocolUser, T> task) {
        List<T> result = new ArrayList<>(1);
        rook.execute(pipeline.user(), () -> result.add(task.apply(pipeline.user())));
        if (result.isEmpty()) {
            throw new AssertionError("The task did not run on the user's thread");
        }
        return result.getFirst();
    }
}
