/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;

import java.util.List;
import java.util.function.Consumer;

public final class PacketSession {

    private static final CheckRegistry STANDARD = CheckRegistry.standard();

    private final ViolationLog log = new ViolationLog();
    private final PlaySession session;
    private int pingsReceived;

    public PacketSession(Release release) {
        this.session = new PlaySession(release, STANDARD, new ConfigHolder(RookConfig.defaults(STANDARD)), log);
        serverTick(() -> {});
        receivePings();
    }

    public RookPlayer player() {
        return session.player();
    }

    public PlaySession session() {
        return session;
    }

    public long flags(CheckInfo check) {
        return log.lines().stream()
                .filter(line -> line.startsWith("flag " + check.name() + " "))
                .count();
    }

    public <P extends Packet> void send(PacketType<P> type, Consumer<P> fields) {
        session.send(type, fields);
    }

    public void tickEnd() {
        session.tickEnd();
    }

    public void position(double x, double y, double z) {
        send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, z));
            move.onGround(true);
        });
    }

    public void serverTick(Runnable sent) {
        session.serverTickStart();
        sent.run();
        session.serverTickEnd();
    }

    public void receivePings() {
        List<Integer> pings = session.pings();
        while (pingsReceived < pings.size()) {
            session.pong(pings.get(pingsReceived++));
        }
    }
}
