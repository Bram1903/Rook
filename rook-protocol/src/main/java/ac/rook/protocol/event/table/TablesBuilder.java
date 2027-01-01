/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.connection.state.PacketChanges;
import ac.rook.protocol.connection.state.StateChanges;
import ac.rook.protocol.event.ListenerTarget.Event;
import ac.rook.protocol.event.ListenerTarget.Recorders;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.recording.RecorderFactory;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.event.user.UserEventContext;
import ac.rook.protocol.event.user.UserListener;
import ac.rook.protocol.packet.table.PacketTable;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TablesBuilder {
    private final PacketTables tables;
    private final StateChanges changes = new StateChanges();

    public TablesBuilder(PacketTables tables) {
        this.tables = tables;
    }

    @SuppressWarnings("unchecked")
    public ListenerTables build(List<RegisteredListener<?>> registered, List<ProtocolCodecs> protocols) {
        SortedListeners listeners = new SortedListeners(registered);
        PositionGroup[] groups = PositionGroup.values();
        PacketRows[][] rows = new PacketRows[groups.length][protocols.size()];
        for (PositionGroup group : groups) {
            for (int protocol = 0; protocol < protocols.size(); protocol++) {
                rows[group.ordinal()][protocol] = rows(listeners, group, protocols.get(protocol));
            }
        }
        RegisteredListener<UserListener<UserEventContext>>[][] events =
                (RegisteredListener<UserListener<UserEventContext>>[][])
                        new RegisteredListener<?>[UserEvent.ALL.size()][];
        for (UserEvent<?> event : UserEvent.ALL) {
            events[event.index()] = listeners.of(new Event(event));
        }
        RegisteredListener<RecorderFactory>[][] recorders =
                (RegisteredListener<RecorderFactory>[][]) new RegisteredListener<?>[Position.values().length][];
        for (Position position : Position.values()) {
            recorders[position.ordinal()] = listeners.of(new Recorders(position));
        }
        return new ListenerTables(rows, events, recorders, listeners.positions());
    }

    private PacketRows rows(SortedListeners listeners, PositionGroup group, ProtocolCodecs codecs) {
        Map<PacketType<?>, PacketChanges> followed = changes.at(group.position());
        Set<PacketType<?>> types = listeners.types(group);
        types.addAll(followed.keySet());
        @Nullable PacketRow[][] rows = new PacketRow[PacketTables.COUNT][0];
        for (PacketType<?> type : types) {
            int id = codecs.packets().id(type);
            if (id < 0) {
                continue;
            }
            int table = PacketTables.index(type);
            if (rows[table].length <= id) {
                rows[table] = Arrays.copyOf(rows[table], id + 1);
            }
            rows[table][id] =
                    new PacketRow(type, listeners.of(type, group), followed.getOrDefault(type, PacketChanges.NONE));
        }
        boolean[][] unread = new boolean[rows.length][];
        for (int table = 0; table < rows.length; table++) {
            unread[table] = unread(tables.table(table), codecs, rows[table]);
        }
        return new PacketRows(rows, unread);
    }

    // only an id the protocol has a packet of is left unread, so an id between two packets is still read
    private static boolean[] unread(PacketTable table, ProtocolCodecs codecs, @Nullable PacketRow[] rows) {
        boolean[] unread = new boolean[0];
        for (int number = 0; number < table.size(); number++) {
            int id = codecs.packets().id(table.type(number));
            if (id < 0) {
                continue;
            }
            if (unread.length <= id) {
                unread = Arrays.copyOf(unread, id + 1);
            }
            unread[id] = id >= rows.length || rows[id] == null;
        }
        return unread;
    }
}
