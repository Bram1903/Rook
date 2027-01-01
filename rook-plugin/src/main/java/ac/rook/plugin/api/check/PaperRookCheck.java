/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookCheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;

import java.util.Optional;

record PaperRookCheck(CheckInfo info, RookCheckCategory category, int index, ConfigHolder config) implements RookCheck {

    static PaperRookCheck of(CheckInfo info, int index, ConfigHolder config) {
        return new PaperRookCheck(
                info, RookCheckCategory.valueOf(info.category().name()), index, config);
    }

    @Override
    public String name() {
        return info.name();
    }

    @Override
    public String family() {
        return info.family();
    }

    @Override
    public Optional<String> type() {
        return Optional.ofNullable(info.type());
    }

    @Override
    public String id() {
        return info.configName();
    }

    @Override
    public String description() {
        return info.description();
    }

    @Override
    public boolean punishes() {
        return config.current().check(index).punishes();
    }

    @Override
    public boolean mitigates() {
        RookConfig current = config.current();
        return current.violations().mitigate() && current.check(index).mitigate();
    }

    @Override
    public boolean lastingMitigations() {
        RookConfig current = config.current();
        return mitigates()
                && current.violations().lastingMitigations()
                && current.check(index).lastingMitigations();
    }

    @Override
    public boolean enabled() {
        return config.current().check(index).enabled();
    }
}
