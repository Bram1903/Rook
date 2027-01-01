/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.bypass;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.exemption.Exemption;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class BypassNodesTest {

    private static final Permissible PLAYER = (Permissible) Proxy.newProxyInstance(
            Permissible.class.getClassLoader(), new Class<?>[] {Permissible.class}, (_, _, _) -> null);

    private final BypassNodes nodes = new BypassNodes(CheckRegistry.standard());

    @Test
    void aWildcardAndADeniedNodeExemptFromNothing() {
        assertThat(exemptions("*", "rook.*", "rook.bypass.*", "rook.bypassed", "-rook.bypass"))
                .isEmpty();
    }

    @Test
    void eachNodeExemptsFromWhatItNames() {
        assertThat(exemptions("rook.bypass")).containsExactly("every CHECK");
        assertThat(exemptions("rook.bypass.combat")).containsExactly("category.combat CHECK");
        assertThat(exemptions("rook.bypass.slot.attack")).containsExactly("check.slot.attack CHECK");
        assertThat(exemptions("rook.bypass.slot"))
                .contains("check.slot.attack CHECK", "check.slot.use CHECK")
                .allMatch(exemption -> exemption.startsWith("check.slot."));
        assertThat(exemptions("rook.bypass.mitigation", "rook.bypass.punishment", "rook.bypass.alerts"))
                .containsExactly("every MITIGATION", "every PUNISHMENT", "every ALERT");
    }

    @Test
    void aKindIsNarrowedToACategoryAFamilyOrACheck() {
        assertThat(exemptions(
                        "rook.bypass.mitigation.combat",
                        "rook.bypass.lasting-mitigation",
                        "rook.bypass.lasting-mitigation.slot.attack",
                        "rook.bypass.punishment.slot.attack",
                        "Rook.Bypass.Alerts.Timer"))
                .containsExactly(
                        "category.combat MITIGATION",
                        "every LASTING_MITIGATION",
                        "check.slot.attack LASTING_MITIGATION",
                        "check.slot.attack PUNISHMENT",
                        "category.timer ALERT");
        assertThat(exemptions("rook.bypass.mitigation.slot"))
                .contains("check.slot.attack MITIGATION", "check.slot.use MITIGATION");
    }

    @Test
    void theLimitsHaveNodesOfTheirOwn() {
        assertThat(exemptions("rook.bypass.limits", "rook.bypass.limits.server-reach", "rook.bypass.limits.clicks"))
                .containsExactly("limits CHECK", "limit.server_reach CHECK", "limit.clicks CHECK");
    }

    @Test
    void aNodeThatNamesNothingExemptsFromNothing() {
        assertThat(exemptions(
                        "rook.bypass.",
                        "rook.bypass.mitigation.",
                        "rook.bypass.nothing",
                        "rook.bypass.mitigation.nothing",
                        "rook.bypass.mitigation.limits",
                        "rook.bypass.limits.nothing"))
                .isEmpty();
    }

    @Test
    void noCheckHasTheNameOfAKindOrOfTheLimits() {
        Set<String> kinds = Set.of("mitigation", "lasting-mitigation", "alerts", "punishment", "limits");

        assertThat(CheckRegistry.standard().infos())
                .noneMatch(check -> kinds.contains(check.checkName().familyKey())
                        || kinds.contains(check.category().configName()));
    }

    private List<String> exemptions(String... permissions) {
        List<PermissionAttachmentInfo> attached = Stream.of(permissions)
                .map(node -> new PermissionAttachmentInfo(
                        PLAYER, node.startsWith("-") ? node.substring(1) : node, null, !node.startsWith("-")))
                .toList();
        return nodes.exemptions(() -> "Rook", attached).stream()
                .map(BypassNodesTest::words)
                .toList();
    }

    private static String words(Exemption exemption) {
        return exemption.scope().text() + " " + exemption.from().iterator().next();
    }
}
