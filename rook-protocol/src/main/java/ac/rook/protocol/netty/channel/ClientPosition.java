/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.channel;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.handler.PositionCheckHandler;
import ac.rook.protocol.netty.handler.PositionDecoder;
import ac.rook.protocol.netty.handler.PositionEncoder;
import ac.rook.protocol.netty.handler.read.PacketReader;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.netty.transport.EntryContexts;
import ac.rook.protocol.netty.transport.ViaVersionClient;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

final class ClientPosition {
    private final HandlerPositions defaults;
    private final EntryContexts entries;
    private final PacketReader reader;
    private final PositionCheckHandler checkHandler;
    private @Nullable HandlerPositions positions;

    ClientPosition(
            HandlerPositions defaults, EntryContexts entries, PacketReader reader, PositionCheckHandler checkHandler) {
        this.defaults = defaults;
        this.entries = entries;
        this.reader = reader;
        this.checkHandler = checkHandler;
    }

    // with no translator the default position stands where this one would, and its listeners run there
    void inject() {
        ChannelPipeline pipeline = defaults.pipeline();
        if (positions != null
                || pipeline.context(ViaVersionClient.DECODER) == null
                || pipeline.context(ViaVersionClient.ENCODER) == null) {
            return;
        }
        HandlerPositions added = defaults.at(Position.CLIENT);
        PacketReader atClient = reader.atClient(added);
        Connection connection = reader.connection();
        connection.start(Position.CLIENT);
        added.decoder().add(new PositionDecoder(atClient), ViaVersionClient.DECODER, connection);
        added.encoder().add(new PositionEncoder(atClient), ViaVersionClient.ENCODER, connection);
        checkHandler.add(atClient);
        entries.client(added);
        positions = added;
    }

    void remove() {
        HandlerPositions positions = this.positions;
        if (positions != null) {
            entries.client(null);
            positions.remove();
        }
    }
}
