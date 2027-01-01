/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session.client;

import ac.rook.core.player.client.mod.ClientMods;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// what the client sent of itself: its brand, null where it sent none, the channels it named or used, the keys of
// mods and the ids of the mods Lunar Client listed
public record RecordedClient(@Nullable String brand, Set<String> channels, RecordedKeys keys, Set<String> modIds) {

    public static final RecordedClient SILENT = new RecordedClient(null, Set.of(), RecordedKeys.NONE, Set.of());

    public RecordedClient {
        channels = Set.copyOf(channels);
        modIds = Set.copyOf(modIds);
    }

    RecordedClient withBrand(String named) {
        return new RecordedClient(named, channels, keys, modIds);
    }

    RecordedClient withChannel(String channel) {
        if (channel.length() > ClientMods.MAX_CHANNEL_LENGTH
                || channels.size() >= ClientMods.MAX_CHANNELS
                || channels.contains(channel)) {
            return this;
        }
        Set<String> more = new HashSet<>(channels);
        more.add(channel);
        return new RecordedClient(brand, more, keys, modIds);
    }

    RecordedClient withKeys(RecordedKeys lookedUp) {
        return new RecordedClient(brand, channels, lookedUp, modIds);
    }

    RecordedClient withModIds(List<String> listed) {
        Set<String> more = new HashSet<>(modIds);
        for (String modId : listed) {
            if (modId.length() <= ClientMods.MAX_MOD_ID_LENGTH && more.size() < ClientMods.MAX_MOD_IDS) {
                more.add(modId.toLowerCase(Locale.ROOT));
            }
        }
        return new RecordedClient(brand, channels, keys, more);
    }
}
