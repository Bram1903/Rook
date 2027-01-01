/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment.event;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.punishment.event.RookPluginPunishmentEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.punishment.PunishmentType;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

@Getter
public final class PaperPluginPunishmentEvent extends PaperPunishmentEvent implements RookPluginPunishmentEvent {

    private final Plugin plugin;
    private final RookPluginAlert alert;

    public PaperPluginPunishmentEvent(
            RookUser user,
            Plugin plugin,
            RookPluginAlert alert,
            CheckAlert filledFrom,
            PunishmentType type,
            String command) {
        super(user, filledFrom, type, command);
        this.plugin = plugin;
        this.alert = alert;
    }
}
