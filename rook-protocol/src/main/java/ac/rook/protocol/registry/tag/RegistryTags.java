/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.tag;

import ac.rook.protocol.data.Table;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RegistryTags {
    private final Table registry;
    private final Map<String, Tag> byName;

    public RegistryTags(Table registry, List<Tag> tags) {
        Map<String, Tag> byName = HashMap.newHashMap(tags.size());
        for (Tag tag : tags) {
            byName.put(tag.name(), tag);
        }

        this.registry = registry;
        this.byName = Map.copyOf(byName);
    }

    public Table registry() {
        return registry;
    }

    public @Nullable Tag tag(String name) {
        return byName.get(name);
    }
}
