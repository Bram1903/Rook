/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;

import java.util.Optional;
import java.util.OptionalDouble;

public interface ViolationListener {

    static ViolationListener none() {
        return new ViolationListener() {};
    }

    default Optional<String> cancelledBy(RookPlayer player, Violation violation) {
        return Optional.empty();
    }

    default void flag(RookPlayer player, Violation violation, boolean alerts) {}

    default void alert(RookPlayer player, Violation violation, FlagGroup flags) {}

    default Optional<String> cancelledBy(RookPlayer player, ListedMod mod) {
        return Optional.empty();
    }

    default void sensitivity(RookPlayer player, OptionalDouble before, double now) {}

    default void marlowOutdated(RookPlayer player) {}

    default void disconnect(RookPlayer player, ListedMod mod) {}

    default Optional<String> clearCancelledBy(RookPlayer player) {
        return Optional.empty();
    }

    default void exemptionEnded(RookPlayer player, Exemption exemption, Ending end) {}

    default boolean punish(RookPlayer player, Violation violation, PunishmentCommand command) {
        return false;
    }
}
