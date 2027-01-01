/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookViolations;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.violation.Violations;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.request.Requester;
import ac.rook.plugin.api.check.event.PaperViolationChangeEvent;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record PaperRookViolations(
        RookUser user,
        PlayerAccess access,
        PaperRookChecks checks,
        StoredLevels storedLevels,
        EventListeners<PaperViolationChangeEvent> changes)
        implements RookViolations {

    @Override
    public Map<RookCheck, Integer> all() {
        Violations violations = access.player().violations();
        long nanos = access.nanos();
        Map<RookCheck, Integer> levels = new LinkedHashMap<>();
        for (int index = 0; index < checks.all().size(); index++) {
            int level = violations.level(index, nanos);
            if (level > 0) {
                levels.put(checks.at(index), level);
            }
        }
        return Collections.unmodifiableMap(levels);
    }

    @Override
    public boolean set(Plugin plugin, RookCheck check, int violations) {
        if (violations < 0) {
            throw new IllegalArgumentException("The violations must not be negative: " + violations);
        }
        String id = checks.info(check).configName();
        if (access.player().disconnected() || cancelled(plugin, Optional.of(check), violations)) {
            return false;
        }
        Requester by = new PluginRequester(plugin);
        access.change((player, nanos) -> player.violations().set(id, violations, by, nanos));
        return true;
    }

    @Override
    public boolean clear(Plugin plugin, RookCheck check) {
        return set(plugin, check, 0);
    }

    @Override
    public boolean clear(Plugin plugin) {
        if (cancelled(plugin, Optional.empty(), 0)) {
            return false;
        }
        Requester by = new PluginRequester(plugin);
        access.change((player, nanos) -> player.violations().clear(by, nanos));
        if (access.player().disconnected()) {
            storedLevels.clear(access.player().user().uniqueId());
        }
        return true;
    }

    // before a punishment clears them all
    public Optional<String> clearCancelledBy() {
        return cancelledBy(Optional.empty(), 0, Optional.empty());
    }

    private boolean cancelled(Plugin plugin, Optional<RookCheck> check, int violations) {
        return cancelledBy(check, violations, Optional.of(plugin)).isPresent();
    }

    private Optional<String> cancelledBy(Optional<RookCheck> check, int violations, Optional<Plugin> plugin) {
        return changes.empty()
                ? Optional.empty()
                : changes.cancelledBy(new PaperViolationChangeEvent(user, check, violations, plugin));
    }
}
