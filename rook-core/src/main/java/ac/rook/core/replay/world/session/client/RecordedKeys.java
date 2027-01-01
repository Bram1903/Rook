/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session.client;

import ac.rook.core.config.mod.ModKey;
import ac.rook.core.player.client.mod.lookup.LookupName;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// the keys looked up at the client, and what the client shows for each by its index. The client sends that ahead of the
// pong by which a replay knows it has the keys
public record RecordedKeys(List<ModKey> keys, Map<Integer, LookupName> shown) {

    private static final int MAX_KEYS = 512; // ModConfig.MAX_KEYS

    static final RecordedKeys NONE = new RecordedKeys(List.of(), Map.of());

    public RecordedKeys {
        keys = List.copyOf(keys);
        shown = Map.copyOf(shown);
    }

    public Set<ModKey> known() {
        Set<ModKey> known = new HashSet<>();
        for (int index = 0; index < keys.size(); index++) {
            LookupName name = shown.get(index);
            if (name != null && name.knows(keys.get(index))) {
                known.add(keys.get(index));
            }
        }
        return known;
    }

    RecordedKeys with(ModKey key) {
        if (keys.size() >= MAX_KEYS) {
            return this;
        }
        List<ModKey> more = new ArrayList<>(keys);
        more.add(key);
        return new RecordedKeys(more, shown);
    }

    // the first alone, as a player may name an item like it later
    RecordedKeys withShown(LookupName name) {
        if (name.index() < 0 || name.index() >= MAX_KEYS || shown.containsKey(name.index())) {
            return this;
        }
        Map<Integer, LookupName> more = new HashMap<>(shown);
        more.put(name.index(), name);
        return new RecordedKeys(keys, more);
    }
}
