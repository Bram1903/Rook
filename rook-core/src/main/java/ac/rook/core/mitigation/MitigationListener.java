/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.mitigation.running.RequestedMitigation;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;

import java.util.Optional;

public interface MitigationListener {

    static MitigationListener none() {
        return new MitigationListener() {};
    }

    default Optional<String> cancelledBy(RookPlayer player, CheckInfo check, Mitigation mitigation) {
        return Optional.empty();
    }

    default Optional<String> cancelledBy(RookPlayer player, AppliedLimit applied) {
        return Optional.empty();
    }

    default void mitigated(RookPlayer player, CheckInfo check, Mitigation mitigation) {}

    default void ended(RookPlayer player, CheckInfo check, Mitigation mitigation, Ending end) {}

    default void ended(RookPlayer player, RequestedMitigation mitigation, Ending end) {}

    default void limited(RookPlayer player, AppliedLimit applied) {}

    // once as the server sends again what waited
    default void resumed(RookPlayer player) {}
}
