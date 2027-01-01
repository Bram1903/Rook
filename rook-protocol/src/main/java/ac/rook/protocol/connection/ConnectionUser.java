/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.connection.state.UserState;
import ac.rook.protocol.connection.thread.UserThread;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.attachment.ConnectionAttachments;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;

public final class ConnectionUser implements ProtocolUser {
    private final Connection connection;
    private final Release release;
    private final UserState state;
    private final UserThread thread;
    private final ConnectionAttachments attachments;

    ConnectionUser(Connection connection, Release release, UserState state, UserThread thread) {
        this.connection = connection;
        this.release = release;
        this.state = state;
        this.thread = thread;
        this.attachments = new ConnectionAttachments(this, thread.users().attachments());
    }

    public Connection connection() {
        return connection;
    }

    public UserState state() {
        return state;
    }

    public UserThread thread() {
        return thread;
    }

    public ConnectionAttachments attachments() {
        return attachments;
    }

    @Override
    public boolean loggedIn() {
        return state.name() != null;
    }

    @Override
    public String name() {
        return ofLogin(state.name(), "name");
    }

    @Override
    public UUID uniqueId() {
        return ofLogin(state.uniqueId(), "unique id");
    }

    private <T> T ofLogin(@Nullable T value, String what) {
        if (value == null) {
            throw new IllegalStateException("No " + what + " for " + this + " before login");
        }
        return value;
    }

    @Override
    public boolean bedrock() {
        return state.bedrock();
    }

    @Override
    public Phase phase() {
        return connection.phase(PacketFlow.SERVERBOUND);
    }

    @Override
    public Phase clientboundPhase() {
        return connection.phase(PacketFlow.CLIENTBOUND);
    }

    @Override
    public Protocol protocol() {
        return state.protocol();
    }

    @Override
    public @Nullable String clientBrand() {
        return state.clientBrand();
    }

    @Override
    public Pipeline pipeline() {
        return connection.transport().pipeline();
    }

    @Override
    public int entityId() {
        return state.entityId();
    }

    @Override
    public boolean bundleOpen() {
        return state.bundleOpen();
    }

    @Override
    public @Nullable EntityType entityType(int entityId) {
        requireThread("read an entity type");
        return state.entityTypes().entityType(entityId);
    }

    @Override
    public GameData data() {
        return state.gameData();
    }

    @Override
    public <T> @Nullable T get(Attachment<T> attachment) {
        return attachments.find(attachment, thread.onThread());
    }

    @Override
    public <T> T require(Attachment<T> attachment) {
        return attachments.require(attachment, thread.onThread());
    }

    @Override
    public <T> void execute(Attachment<T> attachment, Consumer<? super T> task) {
        execute(() -> {
            T attached = attachments.get(attachment);
            if (attached != null) {
                task.accept(attached);
            }
        });
    }

    public void execute(Runnable task) {
        thread.execute(() -> guarded(task));
    }

    public void run(Consumer<ConnectionUser> task) {
        thread.run(() -> {
            try {
                task.accept(this);
            } catch (RuntimeException thrown) {
                failed(thrown);
            }
        });
    }

    // a task that throws must not end the thread, which other connections share
    private void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException thrown) {
            failed(thrown);
        }
    }

    private void failed(RuntimeException thrown) {
        connection.log().tasks().log(Level.WARNING, thrown, () -> "Failed to run a task of " + this);
    }

    @Override
    public void send(ClientboundPacket packet, Position position) {
        connection.sends().send(connection.writers().write(packet, position));
    }

    public void sendAhead(ClientboundPacket packet, Position position, Origin origin) {
        connection.sends().sendNow(connection.writers().write(packet, position).withOrigin(origin));
    }

    public void sendBehind(ClientboundPacket packet, Position position, Origin origin) {
        connection.sends().send(connection.writers().write(packet, position).withOrigin(origin));
    }

    @Override
    public void receive(ServerboundPacket packet, Position position) {
        connection.sends().send(connection.writers().write(packet, position));
    }

    public byte[] encode(Packet packet, Position position) {
        requireThread("encode a packet");
        return connection.writers().encode(packet, position);
    }

    public <P extends Packet> P decode(PacketType<P> type, byte[] packet, Position position) {
        requireThread("decode a packet");
        return connection.writers().decode(type, packet, position);
    }

    private void requireThread(String action) {
        if (!thread.onThread()) {
            throw new IllegalStateException("Failed to " + action + " for " + this + " on the thread "
                    + Thread.currentThread().getName() + ", use user.execute");
        }
    }

    @Override
    public void flush() {
        connection.transport().flush();
    }

    @Override
    public boolean writable() {
        return connection.transport().writable();
    }

    @Override
    public long lastSerial(PacketFlow flow) {
        return connection.serials(flow).last();
    }

    @Override
    public long readNanos() {
        return connection.transport().readNanos();
    }

    @Override
    public @Nullable String closedFor() {
        return connection.closedFor();
    }

    @Override
    public String toString() {
        return (loggedIn() ? name() + " " + state.uniqueId() : "connection " + connection.number()) + " on "
                + release.name();
    }
}
