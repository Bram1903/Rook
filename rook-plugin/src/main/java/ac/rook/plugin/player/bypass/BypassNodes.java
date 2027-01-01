/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.bypass;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.request.Requester;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class BypassNodes {

    private static final String BYPASS = "rook.bypass";
    private static final String LIMITS = "limits";
    private static final Map<String, Exempt> KINDS = Map.of(
            "mitigation", Exempt.MITIGATION,
            "lasting-mitigation", Exempt.LASTING_MITIGATION,
            "alerts", Exempt.ALERT,
            "punishment", Exempt.PUNISHMENT);

    private final CheckRegistry registry;

    public BypassNodes(CheckRegistry registry) {
        this.registry = registry;
    }

    // hasPermission is also true for a wildcard, and this list has only the nodes the player was given
    public List<Exemption> exemptions(Requester requester, Collection<PermissionAttachmentInfo> permissions) {
        List<Exemption> exemptions = new ArrayList<>();
        for (PermissionAttachmentInfo permission : permissions) {
            String node = permission.getPermission().toLowerCase(Locale.ROOT);
            if (permission.getValue() && granted(node)) {
                add(requester, node, exemptions);
            }
        }
        return exemptions;
    }

    static boolean granted(Exemption exemption) {
        return granted(exemption.reason());
    }

    private static boolean granted(String node) {
        return node.equals(BYPASS) || (node.startsWith(BYPASS + ".") && !node.endsWith("."));
    }

    // rook.bypass, then what it exempts from and of what, each left out for all of it
    private void add(Requester requester, String node, List<Exemption> exemptions) {
        String named = node.equals(BYPASS) ? "" : node.substring(BYPASS.length() + 1);
        String first = named.split("\\.", 2)[0];
        Exempt kind = KINDS.get(first);
        if (kind != null) {
            named = named.equals(first) ? "" : named.substring(first.length() + 1);
        }
        List<ExemptionScope> scopes = kind == null && first.equals(LIMITS) ? limits(named) : checks(named);
        Set<Exempt> from = Set.of(kind != null ? kind : Exempt.CHECK);
        scopes.forEach(scope -> exemptions.add(new Exemption(requester, node, null, scope, from)));
    }

    private static List<ExemptionScope> limits(String named) {
        if (named.equals(LIMITS)) {
            return List.of(ExemptionScope.EVERY_LIMIT);
        }
        return Stream.of(Limit.values())
                .filter(limit -> named.equals(LIMITS + "." + configName(limit)))
                .map(ExemptionScope::of)
                .toList();
    }

    private List<ExemptionScope> checks(String named) {
        if (named.isEmpty()) {
            return List.of(ExemptionScope.EVERY_CHECK);
        }
        for (CheckCategory category : CheckCategory.values()) {
            if (named.equals(category.configName())) {
                return List.of(ExemptionScope.of(category));
            }
        }
        return registry.infos().stream()
                .filter(check -> named.equals(check.configName())
                        || named.equals(check.checkName().familyKey()))
                .map(check -> ExemptionScope.of(check.configName()))
                .toList();
    }

    private static String configName(Limit limit) {
        return limit.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
