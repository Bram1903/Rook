/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.connection.thread.Users;
import ac.rook.protocol.event.ListenerTarget.Event;
import ac.rook.protocol.event.ListenerTarget.Recorders;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.table.ListenerTables;
import ac.rook.protocol.event.table.TablesBuilder;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.user.pipeline.Position;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class Listeners {
    private final Object lock = new Object();
    private final Protocols protocols;
    private final GameDataByProtocol gameData;
    private final Users users;
    private final Logger logger;
    private final TablesBuilder builder;
    private final List<RegisteredListener<?>> registered = new ArrayList<>();
    private final List<ProtocolInUse> inUse = new ArrayList<>();
    private final List<Consumer<Position>> positionListeners = new CopyOnWriteArrayList<>();
    private volatile ListenerTables tables;

    public Listeners(Protocols protocols, GameDataByProtocol gameData, Users users, Logger logger) {
        this.protocols = protocols;
        this.gameData = gameData;
        this.users = users;
        this.logger = logger;
        this.builder = new TablesBuilder(protocols.tables());
        this.tables = builder.build(List.of(), List.of());
    }

    public ListenerTables tables() {
        return tables;
    }

    public void addPositionListener(Consumer<Position> listener) {
        positionListeners.add(listener);
    }

    LimitedLogger failures(int maxLines) {
        return new LimitedLogger(logger, maxLines);
    }

    public void add(List<RegisteredListener<?>> listeners) {
        Set<Position> started = EnumSet.noneOf(Position.class);
        synchronized (lock) {
            Set<Position> before = tables.listened();
            registered.addAll(listeners);
            rebuild();
            started.addAll(tables.listened());
            started.removeAll(before);
        }
        for (Consumer<Position> listener : positionListeners) {
            started.forEach(listener);
        }
        for (RegisteredListener<?> listener : listeners) {
            notifyConnected(listener);
        }
    }

    private void notifyConnected(RegisteredListener<?> listener) {
        if (listener.target() instanceof Recorders(Position position) && position == Position.DEFAULT) {
            users.forEach(connection -> connection.recordLate(recorders(listener)));
        } else if (listener.target() instanceof Event(var event) && event.equals(UserEvent.PIPELINE_CHANGED)) {
            users.forEach(Connection::watchPipeline);
        }
    }

    public void remove(List<RegisteredListener<?>> listeners) {
        synchronized (lock) {
            if (registered.removeAll(listeners)) {
                rebuild();
            }
        }
        for (RegisteredListener<?> listener : listeners) {
            if (listener.target() instanceof Recorders) {
                users.forEach(connection -> connection.endRecording(recorders(listener)));
            }
        }
    }

    public void removeAll() {
        List<RegisteredListener<?>> removed;
        synchronized (lock) {
            removed = List.copyOf(registered);
        }
        remove(removed);
    }

    @SuppressWarnings("unchecked")
    private static RegisteredListener<RecorderFactory> recorders(RegisteredListener<?> listener) {
        return (RegisteredListener<RecorderFactory>) listener;
    }

    public ProtocolInUse use(Protocol protocol) {
        synchronized (lock) {
            for (int index = 0; index < inUse.size(); index++) {
                if (inUse.get(index).codecs().ids().protocol().equals(protocol)) {
                    return inUse.get(index);
                }
            }
            ProtocolInUse used = new ProtocolInUse(inUse.size(), protocols.codecs(gameData.of(protocol)));
            inUse.add(used);
            rebuild();
            return used;
        }
    }

    private void rebuild() {
        List<ProtocolCodecs> codecs = new ArrayList<>(inUse.size());
        for (ProtocolInUse used : inUse) {
            codecs.add(used.codecs());
        }
        tables = builder.build(registered, codecs);
    }
}
