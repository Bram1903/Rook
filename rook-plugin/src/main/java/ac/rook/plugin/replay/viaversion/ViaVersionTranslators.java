/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.viaversion;

import ac.rook.core.RookLogger;
import ac.rook.core.replay.scene.translation.PacketTranslator;
import ac.rook.protocol.release.Protocol;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

// from the ViaVersion on this server, where it has one
public final class ViaVersionTranslators {

    private final Plugin plugin;
    private boolean unusable;

    public ViaVersionTranslators(Plugin plugin) {
        this.plugin = plugin;
    }

    // on any thread. Synchronized, so an unusable ViaVersion is reported once
    public synchronized Optional<PacketTranslator> between(Protocol recorded, Protocol viewer) {
        if (unusable || viewer.compareTo(recorded) < 0 || !hasViaVersion()) {
            return Optional.empty();
        }
        try {
            return ViaVersionTranslator.between(recorded.number(), viewer.number());
        } catch (LinkageError missing) {
            unusable = true;
            RookLogger.LOG.warn(
                    "This version of ViaVersion is not supported, so a replay needs the Minecraft version it was recorded on: {}",
                    missing.toString());
            return Optional.empty();
        }
    }

    private boolean hasViaVersion() {
        return plugin.getServer().getPluginManager().isPluginEnabled("ViaVersion");
    }
}
