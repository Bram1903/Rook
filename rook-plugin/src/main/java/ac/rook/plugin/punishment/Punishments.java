/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import ac.rook.plugin.punishment.external.RookCommands;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;

public record Punishments(PunishmentProcessor processor, RookCommands commands) {

    public static Punishments start(Services rook) {
        RookCommands commands = new RookCommands(rook.plugin().getServer()::isGlobalTickThread, PacketClock::nanos);
        return new Punishments(
                new PunishmentProcessor(rook.plugin(), rook.serverName(), rook.events(), rook.checks(), commands),
                commands);
    }
}
