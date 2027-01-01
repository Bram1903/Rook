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
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;

final class ServerPosition {
    private final HandlerPositions defaults;
    private final EntryContexts entries;
    private final PacketReader reader;
    private final PositionCheckHandler checkHandler;
    private @Nullable HandlerPositions positions;

    ServerPosition(
            HandlerPositions defaults, EntryContexts entries, PacketReader reader, PositionCheckHandler checkHandler) {
        this.defaults = defaults;
        this.entries = entries;
        this.reader = reader;
        this.checkHandler = checkHandler;
    }

    // vanilla renames and swaps its codec, so it is found where the default position last checked it
    void inject() {
        if (positions != null
                || !defaults.decoder().check()
                || !defaults.encoder().check()) {
            return;
        }
        ChannelHandlerContext decoder = defaults.decoder().server();
        ChannelHandlerContext encoder = defaults.encoder().server();
        if (decoder == null || encoder == null) {
            return;
        }
        HandlerPositions added = defaults.at(Position.SERVER);
        PacketReader atServer = reader.atServer(added);
        Connection connection = reader.connection();
        connection.start(Position.SERVER);
        added.decoder().add(new PositionDecoder(atServer), decoder.name(), connection);
        added.encoder().add(new PositionEncoder(atServer), encoder.name(), connection);
        checkHandler.add(atServer);
        entries.server(added);
        positions = added;
    }

    void remove() {
        HandlerPositions positions = this.positions;
        if (positions != null) {
            entries.server(null);
            positions.remove();
        }
    }
}
