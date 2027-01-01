/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.mitigation.MitigationType;
import lombok.Getter;

// what one right click sends for a hand, in Minecraft.startUseItem's order
@Getter
public enum UseStep {
    INTERACT_AT(MitigationType.INTERACT),
    INTERACT(MitigationType.INTERACT),
    USE_ITEM_ON(MitigationType.BLOCK_PLACE),
    USE_ITEM(MitigationType.ITEM_USE);

    static final int COUNT = values().length;

    private final MitigationType mitigation;

    UseStep(MitigationType mitigation) {
        this.mitigation = mitigation;
    }
}
