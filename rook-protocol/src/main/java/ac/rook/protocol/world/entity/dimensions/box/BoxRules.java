/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.box;

import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public record BoxRules(Map<EntityType, BoxRule> byType) {

    public static BoxRules of(Protocol protocol) {
        Map<EntityType, BoxRule> rules = new HashMap<>();
        rules.put(EntityType.LEASH_KNOT, new LeashKnotBox());
        rules.put(EntityType.PAINTING, new PaintingBox());
        BoxRule itemFrame = new ItemFrameBox(protocol.isAtLeast(Release.V1_21_9));
        rules.put(EntityType.ITEM_FRAME, itemFrame);
        rules.put(EntityType.GLOW_ITEM_FRAME, itemFrame);
        rules.put(EntityType.SHULKER, new CenteredShulkerBox(Sine.of(protocol)));
        BoxRule windCharge = new WindChargeBox();
        rules.put(EntityType.WIND_CHARGE, windCharge);
        rules.put(EntityType.BREEZE_WIND_CHARGE, windCharge);
        return new BoxRules(Map.copyOf(rules));
    }

    public @Nullable BoxRule ruleOf(EntityType entityType) {
        return byType.get(entityType);
    }
}
