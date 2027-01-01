/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.bedrock;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Floodgate and Geyser are looked for once, at the first login, when every plugin of a server is loaded
public final class BedrockPlugins implements BedrockLookup {
    private final ClassLoader loader;
    private volatile @Nullable List<BedrockLookup> found;

    public BedrockPlugins(ClassLoader loader) {
        this.loader = loader;
    }

    @Override
    public boolean bedrock(UUID uniqueId) {
        for (BedrockLookup lookup : lookups()) {
            if (lookup.bedrock(uniqueId)) {
                return true;
            }
        }
        return false;
    }

    private List<BedrockLookup> lookups() {
        List<BedrockLookup> lookups = found;
        if (lookups == null) {
            lookups = find();
            found = lookups;
        }
        return lookups;
    }

    private List<BedrockLookup> find() {
        List<BedrockLookup> lookups = new ArrayList<>(2);
        FloodgateLookup floodgate = FloodgateLookup.find(loader);
        if (floodgate != null) {
            lookups.add(floodgate);
        }
        GeyserLookup geyser = GeyserLookup.find(loader);
        if (geyser != null) {
            lookups.add(geyser);
        }
        return List.copyOf(lookups);
    }
}
