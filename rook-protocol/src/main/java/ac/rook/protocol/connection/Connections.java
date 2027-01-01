/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.connection.state.UserState;
import ac.rook.protocol.connection.thread.Users;
import ac.rook.protocol.event.Listeners;
import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.time.TimeSource;
import ac.rook.protocol.user.pipeline.Position;

import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class Connections {
    private final Listeners listeners;
    private final GameDataByProtocol gameData;
    private final Users users;
    private final Environment environment;
    private final AtomicLong count = new AtomicLong();

    public Connections(Listeners listeners, GameDataByProtocol gameData, Users users, Environment environment) {
        this.listeners = listeners;
        this.gameData = gameData;
        this.users = users;
        this.environment = environment;
    }

    public Connection connect(Release release, Transport transport) {
        Connection connection = new Connection(count.incrementAndGet(), release, transport, this);
        connection.start();
        return connection;
    }

    public Set<Position> listened() {
        return listeners.tables().listened();
    }

    public void addPositionListener(Consumer<Position> listener) {
        listeners.addPositionListener(listener);
    }

    UserState state(Release release, Transport transport) {
        return new UserState(gameData, environment.bedrock(), release.protocol(), transport.bedrock());
    }

    public Listeners listeners() {
        return listeners;
    }

    public GameDataByProtocol gameData() {
        return gameData;
    }

    public Users users() {
        return users;
    }

    public TimeSource time() {
        return environment.time();
    }

    public ProtocolLog log() {
        return environment.log();
    }
}
