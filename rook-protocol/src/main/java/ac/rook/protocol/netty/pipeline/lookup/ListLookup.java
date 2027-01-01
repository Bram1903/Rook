/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.lookup;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

import java.util.List;

// netty's public API gives the order of a pipeline only as a new list, so it is not read for every packet
public final class ListLookup implements PositionLookup {
    // one list in 256 packets costs a packet about what reading the links at every one does
    public static final int CHECK_INTERVAL = 256;

    private final Connection connection;
    private @Nullable Phase clientbound;
    private @Nullable Phase serverbound;
    private @Nullable String serverPrevious;
    private List<String> serverBehind = List.of();
    private boolean due = true;
    private int packets;

    ListLookup(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void walk(ChannelPipeline pipeline, HandlerVisitor visitor) {
        for (String name : pipeline.names()) {
            ChannelHandlerContext context = pipeline.context(name);
            if (context != null) {
                visitor.visit(context);
            }
        }
    }

    @Override
    public boolean unchanged(ChannelHandlerContext own, ChannelHandlerContext server) {
        boolean wasDue = due;
        due = false;
        return !wasDue;
    }

    @Override
    public void update(ChannelHandlerContext own, ChannelHandlerContext server) {
        List<String> names = server.pipeline().names();
        int at = names.indexOf(server.name());
        serverPrevious = at > 0 ? names.get(at - 1) : null;
        serverBehind = at >= 0 ? names.subList(at + 1, names.size()) : List.of();
    }

    @Override
    public @Nullable ChannelHandlerContext replacement(ChannelHandlerContext removed) {
        String before = serverPrevious;
        ChannelPipeline pipeline = removed.pipeline();
        List<String> names = pipeline.names();
        String after = standing(names);
        if (before == null || after == null) {
            return null;
        }
        int at = names.indexOf(before) + 1;
        if (at <= 0 || at + 1 >= names.size() || !names.get(at + 1).equals(after)) {
            return null;
        }
        return pipeline.context(names.get(at));
    }

    // read in vanilla 26.3: the unpacker of bundles behind the codec takes itself out on the packet that ends play,
    // just ahead of the codec
    private @Nullable String standing(List<String> names) {
        for (int index = 0; index < serverBehind.size(); index++) {
            if (names.contains(serverBehind.get(index))) {
                return serverBehind.get(index);
            }
        }
        return null;
    }

    @Override
    public @Nullable ChannelHandlerContext before(ChannelHandlerContext context) {
        List<String> names = context.pipeline().names();
        int at = names.indexOf(context.name());
        return at > 0 ? context.pipeline().context(names.get(at - 1)) : null;
    }

    // vanilla changes its pipeline only before play and at a change of phase
    @Override
    public void onPacket() {
        Phase nowClientbound = connection.phase(PacketFlow.CLIENTBOUND);
        Phase nowServerbound = connection.phase(PacketFlow.SERVERBOUND);
        due = !nowClientbound.equals(clientbound)
                || !nowServerbound.equals(serverbound)
                || !nowClientbound.equals(Phase.PLAY)
                || !nowServerbound.equals(Phase.PLAY)
                || ++packets == CHECK_INTERVAL;
        clientbound = nowClientbound;
        serverbound = nowServerbound;
        if (due) {
            packets = 0;
        }
    }

    @Override
    public boolean exact() {
        return false;
    }

    @Override
    public void beforeRead() {
        due = true;
    }
}
