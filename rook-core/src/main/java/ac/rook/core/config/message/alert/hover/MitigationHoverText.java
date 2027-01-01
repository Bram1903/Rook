/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert.hover;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.AlertLine;

public record MitigationHoverText(Message duration) {

    public static final MitigationHoverText DEFAULT =
            new MitigationHoverText(AlertLine.MITIGATION.hover("Duration", "<rk_details>"));
}
