/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.event.ListenerTarget;
import ac.rook.protocol.event.ListenerTarget.Event;
import ac.rook.protocol.event.ListenerTarget.PacketStage;
import ac.rook.protocol.event.ListenerTarget.Recorders;
import ac.rook.protocol.event.RegisteredListener;
import ac.rook.protocol.event.packet.Stage;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.pipeline.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SortedListeners {
    private final Map<ListenerTarget, List<RegisteredListener<?>>> byTarget = new LinkedHashMap<>();

    // the sort is stable, so listeners of one priority run in the order they were registered
    SortedListeners(List<RegisteredListener<?>> registered) {
        List<RegisteredListener<?>> sorted = new ArrayList<>(registered);
        sorted.sort(Comparator.comparingInt(RegisteredListener::priority));
        for (RegisteredListener<?> listener : sorted) {
            byTarget.computeIfAbsent(listener.target(), _ -> new ArrayList<>()).add(listener);
        }
    }

    @SuppressWarnings("unchecked")
    <L> RegisteredListener<L>[] of(ListenerTarget target) {
        return (RegisteredListener<L>[])
                byTarget.getOrDefault(target, List.of()).toArray(RegisteredListener<?>[]::new);
    }

    Set<Position> positions() {
        Set<Position> positions = EnumSet.noneOf(Position.class);
        for (ListenerTarget target : byTarget.keySet()) {
            switch (target) {
                case PacketStage stage -> positions.add(stage.position());
                case Recorders recorders -> positions.add(recorders.position());
                case Event _ -> {}
            }
        }
        return positions;
    }

    Set<PacketType<?>> types(PositionGroup group) {
        Set<PacketType<?>> types = new LinkedHashSet<>();
        for (ListenerTarget target : byTarget.keySet()) {
            if (target instanceof PacketStage stage && group.contains(stage.position())) {
                types.add(stage.type());
            }
        }
        return types;
    }

    StageListeners of(PacketType<?> type, PositionGroup group) {
        return new StageListeners(stage(Stage.LISTEN, type, group), stage(Stage.AFTER, type, group));
    }

    // a packet meets the listeners of each position in the order it passes them
    @SuppressWarnings("unchecked")
    private <L> RegisteredListener<L>[] stage(Stage stage, PacketType<?> type, PositionGroup group) {
        List<RegisteredListener<?>> listeners = new ArrayList<>();
        for (Position position : Position.passed(type.flow())) {
            if (group.contains(position)) {
                listeners.addAll(byTarget.getOrDefault(new PacketStage(position, stage, type), List.of()));
            }
        }
        return (RegisteredListener<L>[]) listeners.toArray(RegisteredListener<?>[]::new);
    }
}
