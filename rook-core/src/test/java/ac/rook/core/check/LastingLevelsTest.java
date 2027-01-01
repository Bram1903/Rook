/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

class LastingLevelsTest {

    @Test
    void theseChecksLimitAPlayerAfterAFewFlags() {
        assertThat(checks(check -> check.defaults().lastingMitigationsAt() == 5))
                .containsExactlyInAnyOrder(
                        "action.block",
                        "action.order",
                        "backtrack",
                        "break.abort",
                        "break.attack",
                        "break.border",
                        "break.item",
                        "break.limit",
                        "break.mode",
                        "break.order",
                        "break.raycast",
                        "break.repeat",
                        "break.swing",
                        "break.use",
                        "click.creative",
                        "click.slot",
                        "click.type",
                        "fake-lag",
                        "glide.start",
                        "groundspoof",
                        "interact.border",
                        "interact.order",
                        "interact.point",
                        "interact.raycast",
                        "interact.sneak",
                        "item.busy",
                        "item.hand",
                        "item.missing",
                        "item.release",
                        "menu.book",
                        "menu.bundle",
                        "menu.button",
                        "menu.operator",
                        "menu.sign",
                        "place.border",
                        "place.point",
                        "place.raycast",
                        "pong.bundle",
                        "post.inventory",
                        "rotation.ignored",
                        "sequence",
                        "swing.attack",
                        "swing.missed",
                        "target.block",
                        "target.face",
                        "target.mixed",
                        "target.point",
                        "target.position",
                        "target.self",
                        "target.type",
                        "teleport.tick");
    }

    @Test
    void theseChecksOnlyCancel() {
        assertThat(checks(check -> !check.defaults().lastingMitigations()))
                .containsExactlyInAnyOrder(
                        "action.hand",
                        "action.use",
                        "menu.closed",
                        "move.small",
                        "pong.tick",
                        "rotation.repeat",
                        "sprint.limit",
                        "sprint.repeat",
                        "sprint.start",
                        "sprint.stop",
                        "swing.alone",
                        "swing.click",
                        "swing.use",
                        "target.missing");
    }

    @Test
    void everyOtherCheckLimitsFromLevelThree() {
        assertThat(checks(check -> !check.defaults().gradualMitigations()))
                .hasSize(93)
                .hasSameElementsAs(checks(check -> check.defaults().lastingMitigations()
                        && check.defaults().lastingMitigationsAt() == 3));
    }

    private static List<String> checks(Predicate<CheckInfo> filter) {
        return CheckRegistry.standard().infos().stream()
                .filter(filter)
                .map(CheckInfo::configName)
                .toList();
    }
}
