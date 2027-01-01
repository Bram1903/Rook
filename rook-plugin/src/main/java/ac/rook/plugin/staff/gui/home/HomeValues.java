/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.home;

import ac.rook.plugin.staff.gui.player.list.PlayerRow;

import java.util.List;

record HomeValues(
        List<PlayerRow> online,
        boolean alerts,
        boolean verbose,
        boolean mitigations,
        boolean connections,
        boolean replayMitigations) {}
