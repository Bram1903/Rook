/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.state;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public record StateRules(Map<EntityType, StateRule> byType) {

    public static StateRules of(Protocol protocol) {
        Map<EntityType, StateRule> rules = new HashMap<>();
        StateRule cube = new CubeSize();
        rules.put(EntityType.SLIME, cube);
        rules.put(EntityType.MAGMA_CUBE, cube);
        rules.put(EntityType.SULFUR_CUBE, cube);
        rules.put(EntityType.PHANTOM, new PhantomSize());
        rules.put(EntityType.ARMOR_STAND, new MarkerSize());
        rules.put(EntityType.AREA_EFFECT_CLOUD, new CloudSize());
        rules.put(EntityType.INTERACTION, new InteractionSize());
        rules.put(EntityType.PUFFERFISH, new PufferfishSize());
        rules.put(EntityType.SALMON, new SalmonSize());
        rules.put(EntityType.SNIFFER, new SnifferSize());
        rules.put(EntityType.POLAR_BEAR, new PolarBearSize());
        if (protocol.isAtLeast(Release.V26_2)) {
            rules.put(EntityType.SHULKER, new ShulkerSize());
        }
        return new StateRules(Map.copyOf(rules));
    }

    public @Nullable StateRule ruleOf(EntityType entityType) {
        return byType.get(entityType);
    }
}
