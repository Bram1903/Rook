/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

// one kind of alerts on or off for each viewer, and what holds for a viewer who has not chosen

// each change names the plugin that cancelled it, if one did
public final class AlertSwitch {

    private final BooleanSupplier unchosen;
    private final Change change;
    private final Map<UUID, Boolean> chosen = new ConcurrentHashMap<>();

    AlertSwitch(BooleanSupplier unchosen, Change change) {
        this.unchosen = unchosen;
        this.change = change;
    }

    public boolean on(UUID viewer) {
        Boolean on = chosen.get(viewer);
        return on != null ? on : unchosen.getAsBoolean();
    }

    public boolean onForAny() {
        return unchosen.getAsBoolean() || chosen.containsValue(true);
    }

    public Optional<String> set(UUID viewer, boolean on) {
        return set(viewer, on, null);
    }

    public Optional<String> set(UUID viewer, boolean on, @Nullable Plugin by) {
        if (on(viewer) != on) {
            Optional<String> cancelledBy = change.cancelledBy(viewer, on, by);
            if (cancelledBy.isPresent()) {
                return cancelledBy;
            }
        }
        chosen.put(viewer, on);
        return Optional.empty();
    }

    public void setUnlessChosen(UUID viewer, boolean on) {
        if (!chosen.containsKey(viewer)) {
            set(viewer, on);
        }
    }

    public Optional<String> toggle(UUID viewer) {
        return set(viewer, !on(viewer));
    }

    interface Change {

        Optional<String> cancelledBy(UUID viewer, boolean on, @Nullable Plugin by);
    }
}
