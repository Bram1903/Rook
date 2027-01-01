/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookChecks;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PaperRookChecks implements RookChecks {

    @Getter
    private final List<RookCheck> all;

    private final Map<String, RookCheck> byId = new HashMap<>();

    public PaperRookChecks(CheckRegistry registry, ConfigHolder config) {
        List<RookCheck> checks = new ArrayList<>(registry.infos().size());
        for (int index = 0; index < registry.infos().size(); index++) {
            checks.add(PaperRookCheck.of(registry.info(index), index, config));
        }

        this.all = List.copyOf(checks);

        all.forEach(check -> byId.put(check.id(), check));
    }

    @Override
    public Optional<RookCheck> byId(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public RookCheck of(CheckInfo info) {
        RookCheck check = byId.get(info.configName());
        if (check == null) {
            throw new IllegalArgumentException("Unknown check: " + info);
        }
        return check;
    }

    public RookCheck at(int index) {
        return all.get(index);
    }

    public CheckInfo info(RookCheck check) {
        return registered(check).info();
    }

    public int index(RookCheck check) {
        return registered(check).index();
    }

    private PaperRookCheck registered(RookCheck check) {
        if (byId.get(check.id()) != check) {
            throw new IllegalArgumentException("Not a check of Rook: " + check.id());
        }
        return (PaperRookCheck) check;
    }
}
