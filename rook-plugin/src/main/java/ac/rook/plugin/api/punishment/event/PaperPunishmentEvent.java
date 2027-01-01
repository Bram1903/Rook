/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment.event;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.punishment.event.RookPunishmentEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.api.punishment.PunishmentTypes;
import ac.rook.plugin.text.Placeholders;
import lombok.Getter;

public abstract class PaperPunishmentEvent extends PaperUserEvent implements RookPunishmentEvent {

    @Getter
    private final RookPunishmentType type;

    private final CheckAlert filledFrom;

    private String command;

    protected PaperPunishmentEvent(RookUser user, CheckAlert filledFrom, PunishmentType type, String command) {
        super(user);
        this.type = PunishmentTypes.of(type);
        this.filledFrom = filledFrom;
        this.command = command;
    }

    @Override
    public final String command() {
        return command;
    }

    @Override
    public final void command(String command) {
        if (command.isBlank()) {
            throw new IllegalArgumentException("A punishment needs a command");
        }
        requireNotFinal();
        this.command = Placeholders.command(command, filledFrom);
    }
}
