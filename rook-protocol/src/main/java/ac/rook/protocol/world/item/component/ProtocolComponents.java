/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.protocol.ProtocolRegistries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;
import ac.rook.protocol.world.item.component.defaults.ComponentTables;
import ac.rook.protocol.world.item.component.defaults.DefaultComponents;
import ac.rook.protocol.world.item.component.defaults.ItemDefaults;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ProtocolComponents {
    private final ComponentCodecs codecs;
    private final ProtocolIds ids;
    private final Protocol protocol;
    private final ProtocolRegistries registries;
    private final ComponentTables tables;
    private final @Nullable ResolvedComponent<?>[] byId;
    private final @Nullable ResolvedComponent<?>[] byNumber;
    private final Map<DataComponentType<?>, ResolvedComponent<?>> byType = new HashMap<>();
    private volatile @Nullable ProtocolComponents shipped;

    public ProtocolComponents(ComponentCodecs codecs, ProtocolIds protocol) {
        this(codecs, protocol, 0, null);
    }

    // a level of nesting shares every component that holds no stack with the level above it
    ProtocolComponents(
            ComponentCodecs codecs,
            ProtocolIds protocol,
            int depth,
            @Nullable ResolvedComponent<?> @Nullable [] shallower) {
        ProtocolTable ids = protocol.components().ids();

        this.codecs = codecs;
        this.ids = protocol;
        this.protocol = protocol.protocol();
        this.registries = protocol.registries();
        this.tables = protocol.components();
        this.byId = new ResolvedComponent<?>[ids.size()];
        this.byNumber = new ResolvedComponent<?>[ids.table().size()];

        StackParts parts = new StackParts(codecs, protocol, depth + 1, byNumber);
        for (int number = 0; number < ids.table().size(); number++) {
            int id = ids.id(number);
            ComponentCodec<?> component = codecs.of(Identifier.parse(ids.table().entry(number)));
            if (id < 0 || component == null) {
                continue;
            }
            ResolvedComponent<?> resolved = shallower != null && !component.nests()
                    ? shallower[number]
                    : resolve(component, id, number, protocol, parts);
            byId[id] = resolved;
            byNumber[number] = resolved;
            byType.put(component.type(), resolved);
        }
    }

    private static <T> ResolvedComponent<T> resolve(
            ComponentCodec<T> component, int id, int number, ProtocolIds protocol, StackParts parts) {
        return new ResolvedComponent<>(component, id, number, component.codec().on(protocol, parts));
    }

    public int count() {
        return tables.ids().size();
    }

    public boolean contains(int id) {
        return tables.ids().entry(id) >= 0;
    }

    public @Nullable ResolvedComponent<?> byId(int id) {
        return id >= 0 && id < byId.length ? byId[id] : null;
    }

    public <T> @Nullable ResolvedComponent<T> of(DataComponentType<T> type) {
        @SuppressWarnings("unchecked")
        ResolvedComponent<T> resolved = (ResolvedComponent<T>) byType.get(type);
        return resolved;
    }

    public boolean hasDefault(int itemId, ResolvedComponent<?> component) {
        return tables.defaults().valueOf(itemId, component.number()) >= 0;
    }

    public <T> @Nullable T defaultOf(int itemId, ResolvedComponent<T> component) {
        ItemDefaults defaults = tables.defaults();
        int value = defaults.valueOf(itemId, component.number());
        if (value < 0) {
            return null;
        }
        DefaultComponents pool = defaults.pool();
        ResolvedComponent<T> written = Objects.requireNonNull(shipped().of(component.type()));
        return written.codec().decode(pool.values(), pool.start(value));
    }

    // a default is stored with the ids of the release, and a server may number a registry otherwise. Vanilla's client
    // finds the entry by its key (DataComponentInitializers)
    private ProtocolComponents shipped() {
        ProtocolComponents built = shipped;
        if (built == null) {
            ProtocolIds release = ids.shipped();
            built = release == ids ? this : new ProtocolComponents(codecs, release);
            shipped = built;
        }
        return built;
    }

    public List<ResolvedComponent<?>> defaults(int itemId) {
        ItemDefaults defaults = tables.defaults();
        List<ResolvedComponent<?>> named = new ArrayList<>();
        for (int value : defaults.values(itemId)) {
            ResolvedComponent<?> component = byNumber[defaults.pool().component(value)];
            if (component != null) {
                named.add(component);
            }
        }
        return named;
    }

    public boolean sameRelease(ProtocolComponents other) {
        return protocol.equals(other.protocol);
    }

    // whether the bytes of a value mean the same in both
    public boolean sameValues(ProtocolComponents other) {
        return this == other || sameRelease(other) && registries.sameIds(other.registries);
    }
}
