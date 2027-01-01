/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

public interface ProtocolUser {
    boolean loggedIn();

    String name();

    UUID uniqueId();

    boolean bedrock();

    Phase phase();

    Phase clientboundPhase();

    Protocol protocol();

    @Nullable
    String clientBrand();

    Pipeline pipeline();

    int entityId();

    boolean bundleOpen();

    @Nullable
    EntityType entityType(int entityId);

    GameData data();

    <T> @Nullable T get(Attachment<T> attachment);

    <T> T require(Attachment<T> attachment);

    <T> void execute(Attachment<T> attachment, Consumer<? super T> task);

    void send(ClientboundPacket packet, Position position);

    void receive(ServerboundPacket packet, Position position);

    void flush();

    boolean writable();

    // the number of the last packet that entered in that direction, on its thread
    long lastSerial(PacketFlow flow);

    // how long its thread was busy with what the client sent since it connected, on that thread
    long readNanos();

    // what the client sent that no client sends, for which its connection was closed, such as an invalid
    // minecraft:swing
    @Nullable
    String closedFor();
}
