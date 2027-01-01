/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.table;

import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PacketTable {
    private final Phase phase;
    private final PacketFlow flow;
    private final List<PacketType<?>> types;
    private final Map<PacketType<?>, Integer> numbers;
    private final Map<Identifier, PacketType<?>> byIdentifier;

    public PacketTable(Phase phase, PacketFlow flow, List<? extends PacketType<?>> types) {
        Map<PacketType<?>, Integer> numbers = HashMap.newHashMap(types.size());
        Map<Identifier, PacketType<?>> byIdentifier = HashMap.newHashMap(types.size());
        for (int number = 0; number < types.size(); number++) {
            PacketType<?> type = types.get(number);
            numbers.put(type, number);
            byIdentifier.put(type.identifier(), type);
        }

        this.phase = phase;
        this.flow = flow;
        this.types = List.copyOf(types);
        this.numbers = Map.copyOf(numbers);
        this.byIdentifier = Map.copyOf(byIdentifier);
    }

    public String name() {
        return "packet/" + phase.id() + "/" + flow.id();
    }

    public int size() {
        return types.size();
    }

    public PacketType<?> type(int number) {
        return types.get(number);
    }

    public int number(PacketType<?> type) {
        Integer number = numbers.get(type);
        return number == null ? -1 : number;
    }

    PacketType<?> nameOnly(String storedName) {
        return new PacketType<>(Identifier.parse(storedName), phase, flow);
    }

    public @Nullable PacketType<?> named(String storedName) {
        return byIdentifier.get(Identifier.parse(storedName));
    }
}
