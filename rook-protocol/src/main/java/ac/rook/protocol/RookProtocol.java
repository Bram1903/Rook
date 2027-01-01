/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.Connections;
import ac.rook.protocol.connection.Environment;
import ac.rook.protocol.connection.thread.Users;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.NewestPackets;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.time.TimeSource;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.attachment.Attachments;
import ac.rook.protocol.user.bedrock.BedrockPlugins;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

public final class RookProtocol {
    private final Connections connections;
    private final NewestPackets newest;
    private final PacketCodec codec;
    private final Map<Position, ListenerRegistry> events = new EnumMap<>(Position.class);

    private RookProtocol(Protocols protocols, Connections connections) {
        this.connections = connections;
        this.newest = new NewestPackets(protocols, connections.listeners());
        this.codec = new PacketCodec(protocols, connections.gameData());

        for (Position position : Position.values()) {
            events.put(position, new ListenerRegistry(connections.listeners(), position));
        }
    }

    public static RookProtocol load(Logger logger, TimeSource time) {
        ProtocolLog log = ProtocolLog.of(logger);
        ClassLoader loader = RookProtocol.class.getClassLoader();
        Protocols protocols = Protocols.load(loader);
        GameDataByProtocol gameData = new GameDataByProtocol(protocols, log.definitions());
        Users users = new Users(new Attachments(log.tasks()));
        Listeners listeners = new Listeners(protocols, gameData, users, logger);
        Environment environment = new Environment(time, log, new BedrockPlugins(loader));
        return new RookProtocol(protocols, new Connections(listeners, gameData, users, environment));
    }

    public Connections connections() {
        return connections;
    }

    public ListenerRegistry events() {
        return events(Position.DEFAULT);
    }

    public ListenerRegistry events(Position position) {
        return events.get(position);
    }

    @SuppressWarnings("unchecked")
    public <P extends Packet> P packet(PacketType<P> type) {
        return (P) newest.constructor(type).create();
    }

    public PacketCodec codec() {
        return codec;
    }

    public void execute(ProtocolUser user, Runnable task) {
        ((ConnectionUser) user).execute(task);
    }

    public <T> void executeAll(Attachment<T> attachment, Consumer<? super T> task) {
        connections.users().executeAll(user -> {
            T attached = user.attachments().get(attachment);
            if (attached != null) {
                task.accept(attached);
            }
        });
    }

    // reads what the first connection of a protocol otherwise waits for
    public GameData prepare(Protocol protocol) {
        connections.listeners().use(protocol);
        return connections.gameData().of(protocol);
    }

    public <T> Attachment<T> attach(Function<? super ProtocolUser, ? extends @Nullable T> factory) {
        return attach(UserEvent.LOGIN, factory, false);
    }

    public <T> Attachment<T> attachAt(
            UserEvent<?> event, Function<? super ProtocolUser, ? extends @Nullable T> factory) {
        return attach(event, factory, false);
    }

    public <T> Attachment<T> attachConcurrentAt(
            UserEvent<?> event, Function<? super ProtocolUser, ? extends @Nullable T> factory) {
        return attach(event, factory, true);
    }

    private <T> Attachment<T> attach(
            UserEvent<?> event, Function<? super ProtocolUser, ? extends @Nullable T> factory, boolean concurrent) {
        Attachment<T> attached = connections.users().attachments().attach(event, factory, concurrent);
        connections.users().forEach(connection -> connection.attachLate(attached));
        return attached;
    }

    public void disconnect(ProtocolUser user, Text reason) {
        ((ConnectionUser) user).connection().disconnect(reason);
    }

    public long nanos() {
        return connections.time().nanos();
    }

    // before the handlers are taken out, since a connection that ends drops what still waits
    public void stop() {
        connections.listeners().removeAll();
        connections.users().forEach(Connection::releaseHolds);
    }
}
