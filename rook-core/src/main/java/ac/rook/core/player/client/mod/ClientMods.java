/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod;

import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.config.mod.ModConfig;
import ac.rook.core.config.mod.ModKey;
import lombok.Getter;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ClientMods {

    public static final int MAX_CHANNELS = 1_024;
    public static final int MAX_CHANNEL_LENGTH = 256;
    public static final int MAX_MOD_IDS = 1_024;
    public static final int MAX_MOD_ID_LENGTH = 64; // MetadataVerifier.MOD_ID_PATTERN of Fabric Loader

    private final Set<String> channels = new HashSet<>();
    private final Set<ModKey> keys = new HashSet<>();
    private final Set<String> modIds = new HashSet<>();
    private final Set<String> leftAlone = new HashSet<>();
    private ModConfig listed = ModConfig.NONE;
    private boolean changed;

    // the mods of mods.yml the client has, the same list until another is found. Safe on any thread
    @Getter
    private volatile List<ListedMod> found = List.of();

    public boolean leftAlone(ListedMod mod) {
        return leftAlone.contains(mod.name());
    }

    void leaveAlone(ListedMod mod) {
        leftAlone.add(mod.name());
    }

    public boolean hasChannel(String channel) {
        return channels.contains(channel);
    }

    void addChannel(String name) {
        if (name.length() <= MAX_CHANNEL_LENGTH && channels.size() < MAX_CHANNELS) {
            changed |= channels.add(ListedMod.parseChannel(name));
        }
    }

    void addKey(ModKey key) {
        changed |= keys.add(key);
    }

    void addModId(String modId) {
        if (modId.length() <= MAX_MOD_ID_LENGTH && modIds.size() < MAX_MOD_IDS) {
            changed |= modIds.add(modId.toLowerCase(Locale.ROOT));
        }
    }

    void update(ModConfig config) {
        if (config == listed && !changed) {
            return;
        }
        listed = config;
        changed = false;
        List<ListedMod> matching = config.mods().stream()
                .filter(mod -> mod.matches(channels, keys, modIds))
                .toList();
        if (!matching.equals(found)) {
            found = matching;
        }
    }
}
