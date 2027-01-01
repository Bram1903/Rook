/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.ping;

import ac.rook.api.RookRegistration;
import ac.rook.api.ping.RookPings;
import ac.rook.core.player.connection.transaction.id.IdRange;
import ac.rook.core.player.connection.transaction.id.PingIdPicker;
import ac.rook.plugin.api.registration.Registrations;
import org.bukkit.plugin.Plugin;

public record PaperRookPings(Registrations registrations, PingIdPicker picker) implements RookPings {

    @Override
    public int minId() {
        return picker.current().range().lowest();
    }

    @Override
    public int maxId() {
        return picker.current().range().highest();
    }

    @Override
    public RookRegistration reserve(Plugin plugin, int minId, int maxId) {
        IdRange range = new IdRange(minId, maxId);
        return registrations.register(plugin, () -> picker.reserve(range), () -> picker.release(range));
    }
}
