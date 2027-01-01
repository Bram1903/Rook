/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

import org.jetbrains.annotations.ApiStatus;

/**
 * An alert sent by a plugin, shown like the alert of a check. Its values also fill the placeholders of a punishment
 * command. Immutable.
 *
 * {@snippet :
 * RookPluginAlert alert = RookPluginAlert.builder("Spectate")
 *         .description("Watched by staff")
 *         .reason("Recording")
 *         .violations(3)
 *         .build();
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPluginAlert {

    /**
     * Creates a builder. The description, reason and details are empty by default, and the violations are 1.
     *
     * @param name the name, shown in place of the name of a check
     * @return the builder
     * @throws IllegalArgumentException if {@code name} is blank
     * @since 1.0.0
     */
    static Builder builder(String name) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("An alert needs a name");
        }
        return new PluginAlertBuilder(name);
    }

    /**
     * Returns the name, shown in place of the name of a check.
     *
     * @return the name
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the description, shown in place of the description of a check.
     *
     * @return the description, empty for none
     * @since 1.0.0
     */
    String description();

    /**
     * Returns the reason, a short word shown after the name.
     *
     * @return the reason, empty for none
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns the details, shown in the hover and in the console.
     *
     * @return the details, empty for none
     * @since 1.0.0
     */
    String details();

    /**
     * Returns the number of violations to show.
     *
     * @return the violations, 1 or more
     * @since 1.0.0
     */
    int violations();

    /**
     * Builds a {@link RookPluginAlert}.
     *
     * @since 1.0.0
     */
    @ApiStatus.NonExtendable
    interface Builder {

        /**
         * Sets the description, a short sentence shown in place of the description of a check.
         *
         * @param description the description
         * @return this builder
         * @since 1.0.0
         */
        Builder description(String description);

        /**
         * Sets the reason, a short word shown after the name. Alerts with different reasons are not combined.
         *
         * @param reason the reason
         * @return this builder
         * @since 1.0.0
         */
        Builder reason(String reason);

        /**
         * Sets the details, shown in the hover and in the console.
         *
         * @param details the details
         * @return this builder
         * @since 1.0.0
         */
        Builder details(String details);

        /**
         * Sets the number of violations to show.
         *
         * @param violations the violations, 1 or more
         * @return this builder
         * @throws IllegalArgumentException if {@code violations} is below 1
         * @since 1.0.0
         */
        Builder violations(int violations);

        /**
         * Builds the alert.
         *
         * @return the alert
         * @since 1.0.0
         */
        RookPluginAlert build();
    }
}
