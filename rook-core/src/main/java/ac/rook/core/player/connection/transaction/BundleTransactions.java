/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import ac.rook.core.player.connection.transaction.id.PingIds;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.BundleDelimiter;

// the pings of one packet, in a bundle with it. A client handles a bundle at once, so it ends no tick between the pongs
final class BundleTransactions {

    private static final int MAX_PER_TICK = 4;
    private static final int PINGS = 2;

    private final Ping ping;
    private final BundleDelimiter delimiter;
    private final PingIds ids;
    private final boolean bundles;
    private int bundlesThisTick;
    private long pingsSent;
    private long lastNotBundled; // the newest ping the client may have received without the other of its bundle
    private long firstPong;
    private long ticksAtFirstPong;

    BundleTransactions(RookProtocol rookProtocol, PingIds ids, boolean bundles) {
        this.ping = rookProtocol.packet(Play.Clientbound.PING);
        this.delimiter = rookProtocol.packet(Play.Clientbound.BUNDLE_DELIMITER);
        this.ids = ids;
        this.bundles = bundles;
    }

    void serverTickStart() {
        bundlesThisTick = 0;
    }

    void surround(ListenContext context) {
        if (!bundles || bundlesThisTick == MAX_PER_TICK) {
            return;
        }
        bundlesThisTick++;
        boolean open = context.user().bundleOpen();
        if (!open) {
            context.sendAhead(delimiter);
        }
        long first = nextBundle();
        context.sendAhead(ping(first));
        context.sendBehind(ping(first + 1));
        if (!open) {
            context.sendBehind(delimiter);
        }
    }

    // the first ping of a bundle has an odd number, also behind a bundle that lost one
    private long nextBundle() {
        return pingsSent + pingsSent % PINGS + 1;
    }

    private Ping ping(long number) {
        ping.id(ids.bundledId(number));
        return ping;
    }

    // counted as it leaves, since another plugin may cancel it
    boolean sent(Ping packet, boolean inBundle) {
        long number = ids.bundledNumber(packet.id());
        if (number == 0 || number >= nextBundle() + PINGS) {
            return false;
        }
        pingsSent = Math.max(pingsSent, number);
        if (!inBundle) {
            lastNotBundled = nextBundle() - 1;
        }
        return true;
    }

    void delimiter() {
        if (pingsSent % PINGS == 1) {
            lastNotBundled = pingsSent + 1;
        }
    }

    // whether the client ended a tick since the first pong of the same bundle
    boolean tickSinceFirstPong(int id, long ticksEnded) {
        if (!isOwn(id)) {
            return false;
        }
        long number = ids.bundledNumber(id);
        if (number % PINGS == 1) {
            firstPong = number;
            ticksAtFirstPong = ticksEnded;
            return false;
        }
        return number > lastNotBundled && number == firstPong + 1 && ticksEnded != ticksAtFirstPong;
    }

    boolean isOwn(int id) {
        long number = ids.bundledNumber(id);
        return number > 0 && number <= pingsSent;
    }
}
