/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.event.user.UserEventContext;
import ac.rook.protocol.event.user.UserListener;
import ac.rook.protocol.user.pipeline.Position;

import java.util.Set;

public final class ListenerTables {
    private final PacketRows[][] rows;
    private final RegisteredListener<UserListener<UserEventContext>>[][] events;
    private final RegisteredListener<RecorderFactory>[][] recorders;
    private final Set<Position> listened;

    ListenerTables(
            PacketRows[][] rows,
            RegisteredListener<UserListener<UserEventContext>>[][] events,
            RegisteredListener<RecorderFactory>[][] recorders,
            Set<Position> listened) {
        this.rows = rows;
        this.events = events;
        this.recorders = recorders;
        this.listened = listened;
    }

    public PacketRows rows(PositionGroup group, int protocol) {
        return rows[group.ordinal()][protocol];
    }

    public Set<Position> listened() {
        return listened;
    }

    public RegisteredListener<UserListener<UserEventContext>>[] event(UserEvent<?> event) {
        return events[event.index()];
    }

    public RegisteredListener<RecorderFactory>[] recorders(Position position) {
        return recorders[position.ordinal()];
    }
}
