/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.event.RookViolationChangeEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

@Getter
public final class PaperViolationChangeEvent extends PaperUserEvent implements RookViolationChangeEvent {

    private final Optional<RookCheck> check;
    private final int violations;
    private final Optional<Plugin> plugin;

    public PaperViolationChangeEvent(
            RookUser user, Optional<RookCheck> check, int violations, Optional<Plugin> plugin) {
        super(user);
        this.check = check;
        this.violations = violations;
        this.plugin = plugin;
    }
}
