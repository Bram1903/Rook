/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.tick;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.player.connection.transaction.id.PingIds;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;
import lombok.Getter;

public final class TickTransactions {

    public static final String IDS_NOTE = "ping-ids";
    public static final String YIELDS_NOTE = "yields-pings";

    private static final int AHEAD = 40;

    private final RookPlayer player;
    private final Ping ping;
    private final TransactionRateLimiter rateLimiter = new TransactionRateLimiter();
    private final ExternalPings externalPings = new ExternalPings();

    @Getter
    private final PingIds ids;

    private final boolean yields;
    private long pingsSent;

    // the server tick that sent Rook's last ping, which times it as a replay is handed the tick as it was recorded.
    // While another plugin pings in its place, when that one did
    @Getter
    private long lastPingNanos;

    @Getter
    private boolean joined;

    private boolean open;

    public TickTransactions(RookPlayer player, RookProtocol rookProtocol, PingIdSource source) {
        this.player = player;
        this.ping = rookProtocol.packet(Play.Clientbound.PING);
        this.ids = source.current();
        this.yields = source.yields();
    }

    public void serverTickStart(long nanos) {
        externalPings.serverTickStart();
        if (!playing()) {
            open = false;
        } else if (!open && !surroundTick() && !rateLimiter.overLimit(nanos)) {
            send(nanos);
            rateLimiter.acquire(nanos);
            open = true;
        }
        externalPings.lastBeforeTick(lastSerial());
    }

    private long lastSerial() {
        return player.user().lastSerial(PacketFlow.CLIENTBOUND);
    }

    private boolean playing() {
        return joined && Phase.PLAY.equals(player.user().clientboundPhase());
    }

    private void send(long nanos) {
        lastPingNanos = nanos;
        ping.id(ids.id(++pingsSent));
        player.user().send(ping, Position.CLIENT);
        player.user().flush();
    }

    public void serverTickEnd(long nanos) {
        boolean yielded = surroundTick();
        externalPings.serverTickEnd(lastSerial());
        boolean pings = open || yielded && externalPings.leftOpen();
        open = false;
        if (pings && playing()) {
            send(nanos);
        }
    }

    // a vanilla client sends no pong for a ping that reached it ahead of the login packet, which starts each play phase
    public void login(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        joined = true;
        if (yields) {
            player.recording().note(YIELDS_NOTE, "true", context.nanos());
        }
        if (!ids.equals(PingIds.STANDARD)) {
            player.recording().note(IDS_NOTE, ids.text(), context.nanos());
        }
    }

    public void startConfiguration(AfterContext context) {
        if (!context.cancelled()) {
            joined = false;
        }
    }

    public void externalPing(long serial, long nanos) {
        externalPings.ping(serial);
        if (surroundTick()) {
            lastPingNanos = nanos;
        }
    }

    public boolean surroundTick() {
        return yields && externalPings.surroundTick();
    }

    // a proxy may ping too, so only an id Rook counts to says the client made the pong up
    public boolean isOwn(int id) {
        return pingsSent > 0 && ids.sentBy(pingsSent + AHEAD, id);
    }
}
