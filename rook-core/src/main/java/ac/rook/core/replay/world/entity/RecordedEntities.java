/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity;

import ac.rook.core.replay.recording.entry.PacketPlace;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RecordedEntities {

    private final Map<Integer, RecordedEntity> byId;

    public RecordedEntities() {
        this(new HashMap<>());
    }

    private RecordedEntities(Map<Integer, RecordedEntity> byId) {
        this.byId = byId;
    }

    public Optional<RecordedEntity> get(int id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Collection<RecordedEntity> all() {
        return Collections.unmodifiableCollection(byId.values());
    }

    public int size() {
        return byId.size();
    }

    public Collection<PacketPlace> places() {
        List<PacketPlace> places = new ArrayList<>();
        byId.values().forEach(entity -> places.addAll(entity.packets().places()));
        return places;
    }

    public long memory() {
        long bytes = 0;
        for (RecordedEntity entity : byId.values()) {
            bytes += entity.memory();
        }
        return bytes;
    }

    public void add(RecordedEntity entity) {
        byId.put(entity.id(), entity);
    }

    public void retain(int id) {
        byId.keySet().removeIf(each -> each != id);
    }

    public void clear() {
        byId.clear();
    }

    public RecordedEntities copy() {
        Map<Integer, RecordedEntity> copy = HashMap.newHashMap(byId.size());
        byId.forEach((id, entity) -> copy.put(id, entity.copy()));
        return new RecordedEntities(copy);
    }

    void remove(int id) {
        byId.remove(id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedEntities entities && entities.byId.equals(byId);
    }

    @Override
    public int hashCode() {
        return byId.hashCode();
    }
}
