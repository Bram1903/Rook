/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.Executor;

public interface Transport {
    Buffer replacement();

    Object arrived();

    Object forward();

    Object replace(int length);

    void drop();

    @Nullable
    Object send(Position position, CurrentPacket packet);

    boolean distinct(Position position);

    boolean released(Object message);

    // from any thread, behind the packet in hand
    void flush();

    // from any thread, false while more waits to be written to the client than the server's limit
    default boolean writable() {
        return true;
    }

    // how long the thread was busy with what the client sent, on that thread
    default long readNanos() {
        return 0;
    }

    void close(Origin by, @Nullable String reason);

    // once the client received what was sent, such as why it is disconnected
    default void closeFlushed(Origin by, @Nullable String reason) {
        close(by, reason);
    }

    default void detach() {}

    Executor thread();

    // whether the caller is on that thread
    default boolean onThread() {
        return false;
    }

    default boolean bedrock() {
        return false;
    }

    default int clientProtocol() {
        return -1;
    }

    // the handlers of the connection now, from any thread
    default Pipeline pipeline() {
        return Pipeline.EMPTY;
    }

    default void watchPipeline() {}
}
