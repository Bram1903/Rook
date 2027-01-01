/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

import java.util.Objects;

final class PluginAlertBuilder implements RookPluginAlert.Builder {

    private final String name;
    private String description = "";
    private String reason = "";
    private String details = "";
    private int violations = 1;

    PluginAlertBuilder(String name) {
        this.name = name;
    }

    @Override
    public RookPluginAlert.Builder description(String description) {
        this.description = Objects.requireNonNull(description, "description");
        return this;
    }

    @Override
    public RookPluginAlert.Builder reason(String reason) {
        this.reason = Objects.requireNonNull(reason, "reason");
        return this;
    }

    @Override
    public RookPluginAlert.Builder details(String details) {
        this.details = Objects.requireNonNull(details, "details");
        return this;
    }

    @Override
    public RookPluginAlert.Builder violations(int violations) {
        if (violations < 1) {
            throw new IllegalArgumentException("There must be at least 1 violation: " + violations);
        }
        this.violations = violations;
        return this;
    }

    @Override
    public RookPluginAlert build() {
        return new Alert(name, description, reason, details, violations);
    }

    private record Alert(String name, String description, String reason, String details, int violations)
            implements RookPluginAlert {}
}
