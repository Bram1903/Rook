/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.profile;

import ac.rook.api.check.RookCheck;
import ac.rook.api.exemption.RookExemption;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.staff.gui.player.list.PlayerRow;
import ac.rook.plugin.staff.gui.player.list.PlayerRows;
import ac.rook.plugin.text.PlainText;

import java.util.List;
import java.util.Map;

record ProfileValues(
        PlayerRow player,
        List<Map.Entry<RookCheck, Integer>> levels,
        List<String> mods,
        List<TimedLine> exemptions,
        List<TimedLine> mitigations) {

    static ProfileValues of(RookUser user) {
        List<Map.Entry<RookCheck, Integer>> levels = user.violations().all().entrySet().stream()
                .sorted(Map.Entry.<RookCheck, Integer>comparingByValue().reversed())
                .toList();
        List<TimedLine> exemptions =
                user.exemptions().active().stream().map(ProfileValues::line).toList();
        List<TimedLine> mitigations =
                user.mitigations().active().stream().map(ProfileValues::line).toList();
        return new ProfileValues(PlayerRows.row(user), levels, user.mods(), exemptions, mitigations);
    }

    private static TimedLine line(RookExemption exemption) {
        String reason = exemption.reason().isEmpty() ? exemption.plugin().getName() : exemption.reason();
        return new TimedLine(reason, exemption.remaining());
    }

    private static TimedLine line(RookMitigation mitigation) {
        String type = PlainText.words(mitigation.type().name());
        return new TimedLine(type, mitigation.remaining());
    }
}
