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
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.recording.Recording;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

// one client taken into play on the headless platform, with Rook registered at the position RookRuntime uses
public final class PlaySession implements TestConnection {

    private static final CheckRegistry STANDARD = CheckRegistry.standard();

    private final HeadlessProtocol platform = HeadlessProtocol.start(Logger.getLogger(PlaySession.class.getName()));
    private final RookProtocol rook = platform.protocol();
    private final SessionOutput output = new SessionOutput();
    private final Attachment<RookPlayer> players;
    private final HeadlessConnection connection;
    private Consumer<RookPlayer> whileSent = _ -> {};
    private long nanos;

    public PlaySession(Release release) {
        this(
                release,
                STANDARD,
                new ConfigHolder(RookConfig.of(
                        STANDARD, Map.of("checks.max-flags", "0", "connection.disconnect-out-of-order", "false"))),
                ViolationListener.none());
    }

    // the checks of registry, each flag of which goes to listener
    public PlaySession(Release release, CheckRegistry registry, ConfigHolder config, ViolationListener listener) {
        this(release, registry, config, listener, MitigationListener.none(), MitigationActions.none(), true);
    }

    public PlaySession(
            Release release,
            CheckRegistry registry,
            ConfigHolder config,
            ViolationListener listener,
            MitigationListener mitigations,
            boolean join) {
        this(release, registry, config, listener, mitigations, Recording.none(), join);
    }

    public PlaySession(
            Release release,
            CheckRegistry registry,
            ConfigHolder config,
            ViolationListener listener,
            MitigationListener mitigations,
            MitigationActions actions,
            boolean join) {
        this(
                release,
                registry,
                config,
                new RookCore.Platform(_ -> Recording.none(), listener, mitigations, actions, PingIdSource.standard()),
                join);
    }

    public PlaySession(
            Release release,
            CheckRegistry registry,
            ConfigHolder config,
            ViolationListener listener,
            MitigationListener mitigations,
            Recording recording,
            boolean join) {
        this(release, registry, config, new RookCore.Platform(_ -> recording, listener, mitigations), join);
    }

    public PlaySession(
            Release release,
            CheckRegistry registry,
            ConfigHolder config,
            RookCore.Platform rookPlatform,
            boolean join) {
        players = RookCore.start(rook, registry, config, rookPlatform);
        ListenerRegistry client = rook.events(Position.CLIENT);
        client.listen(players, Play.Clientbound.SET_HEALTH, (_, player, _) -> whileSent.accept(player));
        connection = platform.connect(release, output);
        configure(release);
        if (join) {
            join();
        }
        output.play(
                onThread(user -> rook.codec().encode(user, rook.packet(Play.Clientbound.PING), Position.DEFAULT)[0]),
                onThread(user -> rook.codec().encode(user, rook.packet(Play.Serverbound.PONG), Position.DEFAULT)[0]));
    }

    // who closed the connection and why, null while it is open
    public @Nullable String closed() {
        return output.closed();
    }

    public @Nullable RookPlayer player() {
        return onThread(user -> {
            try {
                return user.require(players);
            } catch (IllegalStateException none) {
                return null;
            }
        });
    }

    public <P extends Packet> P packet(PacketType<P> type) {
        return rook.packet(type);
    }

    public long nanos() {
        return nanos;
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
    }

    // a packet the server sends, and what a subject does while it handles it
    public void sendToClient(Consumer<RookPlayer> subject) {
        whileSent = subject;
        sendToClient(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        whileSent = _ -> {};
    }

    public void sendPlayerInfo(UUID id, GameMode mode, Action... actions) {
        sendToClient(Play.Clientbound.PLAYER_INFO_UPDATE, info -> {
            info.actions(Set.of(actions));
            info.entries(List.of(PlayerInfoUpdate.Entry.of(id)
                    .withProfile(new GameProfile(id, "Player", List.of()))
                    .withGameMode(mode)));
        });
    }

    public void sendToClient() {
        sendToClient(_ -> {});
    }

    // on the player's thread at the time of the last advanceTo, and a throw there fails the test. A connection that has
    // not joined has no player, and a server tick passes it by as TickDispatcher does
    public void serverTickStart() {
        onThread(user -> {
            RookPlayer player = user.get(players);
            if (player != null) {
                player.serverTicks().serverTickStart(nanos);
            }
            return true;
        });
    }

    public void serverTickEnd() {
        onThread(user -> {
            RookPlayer player = user.get(players);
            if (player != null) {
                player.serverTicks().serverTickEnd(nanos);
            }
            return true;
        });
    }

    // what a subject does on the player's thread outside any packet, as a mitigation does
    public void onPlayerThread(Consumer<RookPlayer> subject) {
        onThread(user -> {
            subject.accept(user.require(players));
            return true;
        });
    }

    // a server tick in which the server sends one packet, and what a subject does while it handles it
    public void serverTick(Consumer<RookPlayer> subject) {
        serverTickStart();
        sendToClient(subject);
        serverTickEnd();
    }

    public void serverTick() {
        serverTick(_ -> {});
    }

    // a ping the server itself sends, which is external to Rook as another plugin's is
    public void externalPing(int id) {
        sendToClient(Play.Clientbound.PING, ping -> ping.id(id));
    }

    public byte[] pong(int id) {
        return send(Play.Serverbound.PONG, pong -> pong.id(id));
    }

    public void tickEnd() {
        send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }

    public List<Integer> pings() {
        return output.pings();
    }

    public List<String> toClient() {
        return output.toClient();
    }

    // every packet of play that reached the client, as written
    public List<byte[]> packetsToClient() {
        return output.packetsToClient();
    }

    public long pongsToServer() {
        return output.pongsToServer().size();
    }

    public byte[] lastPongToServer() {
        return output.pongsToServer().getLast();
    }

    // every packet of play that reached the server, as written
    public List<byte[]> toServer() {
        return output.toServer();
    }

    // a packet with these fields, handed to a subject directly rather than sent
    public <P extends Packet> P packet(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        return packet;
    }

    @Override
    public <P extends Packet> byte[] send(PacketType<P> type, Consumer<P> fields) {
        byte[] bytes = written(type, fields);
        connection.serverbound(bytes.clone(), nanos);
        return bytes;
    }

    // whether the bytes are a packet of the type
    public boolean reads(GameData data, PacketType<?> type, byte[] bytes) {
        try {
            rook.codec().decode(data, type, bytes);
            return true;
        } catch (IllegalArgumentException rejected) {
            return false;
        }
    }

    // the bytes of a packet as a client wrote them
    public void send(byte[] bytes) {
        connection.serverbound(bytes, nanos);
    }

    public <P extends Packet> byte[] written(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        return onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT));
    }

    @Override
    public <P extends Packet> void sendToClient(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        connection.clientbound(onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT)), nanos);
    }

    private <T> T onThread(Function<ProtocolUser, T> task) {
        List<T> result = new ArrayList<>(1);
        rook.execute(connection.user(), () -> result.add(task.apply(connection.user())));
        if (result.isEmpty()) {
            throw new AssertionError("The task did not run on the user's thread, closed by " + output.closed());
        }
        return result.getFirst();
    }
}
