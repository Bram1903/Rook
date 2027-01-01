/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

public enum Prefix {
    ON("<on>"),
    OFF("<off>"),
    LABEL("<label>");

    public static final String ROOK = "<mark><bold>♜ <rk_callsign></bold><divider> » ";

    private final String colour;

    Prefix(String colour) {
        this.colour = colour;
    }

    public Message line(String text, String... more) {
        return Message.of(ROOK + colour + text, more);
    }
}
