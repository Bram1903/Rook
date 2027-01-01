/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.request;

import java.util.Optional;

public record Ending(Reason reason, Optional<Requester> by) {

    public static final Ending EXPIRED = new Ending(Reason.EXPIRED, Optional.empty());
    public static final Ending PLUGIN_DISABLED = new Ending(Reason.PLUGIN_DISABLED, Optional.empty());
    public static final Ending TURNED_OFF = new Ending(Reason.TURNED_OFF, Optional.empty());
    public static final Ending QUIT = new Ending(Reason.QUIT, Optional.empty());

    public enum Reason {
        EXPIRED,
        ENDED,
        PLUGIN_DISABLED,
        TURNED_OFF,
        QUIT
    }

    public static Ending by(Requester plugin) {
        return new Ending(Reason.ENDED, Optional.of(plugin));
    }
}
