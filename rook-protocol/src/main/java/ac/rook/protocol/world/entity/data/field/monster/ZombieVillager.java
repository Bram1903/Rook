/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.villager.VillagerData;

public final class ZombieVillager {
    public static final EntityDataField<Boolean> CONVERTING =
            EntityDataField.of("ZombieVillager.DATA_CONVERTING_ID", Boolean.class);
    public static final EntityDataField<VillagerData> VILLAGER_DATA =
            EntityDataField.of("ZombieVillager.DATA_VILLAGER_DATA", VillagerData.class);

    private ZombieVillager() {}
}
