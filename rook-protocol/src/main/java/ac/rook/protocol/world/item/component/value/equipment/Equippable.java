/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

public record Equippable(
        EquipmentSlot slot,
        @Nullable SoundEvent equipSound,
        @Nullable Identifier assetId,
        @Nullable Identifier cameraOverlay,
        @Nullable HolderSet<EntityType> allowedEntities,
        boolean dispensable,
        boolean swappable,
        boolean damageOnHurt,
        boolean equipOnInteract,
        boolean canBeSheared,
        @Nullable SoundEvent shearingSound) {
    public Equippable withEquipOnInteract(boolean equipOnInteract) {
        return new Equippable(
                slot,
                equipSound,
                assetId,
                cameraOverlay,
                allowedEntities,
                dispensable,
                swappable,
                damageOnHurt,
                equipOnInteract,
                canBeSheared,
                shearingSound);
    }

    public Equippable withCanBeSheared(boolean canBeSheared) {
        return new Equippable(
                slot,
                equipSound,
                assetId,
                cameraOverlay,
                allowedEntities,
                dispensable,
                swappable,
                damageOnHurt,
                equipOnInteract,
                canBeSheared,
                shearingSound);
    }

    public Equippable withShearingSound(@Nullable SoundEvent shearingSound) {
        return new Equippable(
                slot,
                equipSound,
                assetId,
                cameraOverlay,
                allowedEntities,
                dispensable,
                swappable,
                damageOnHurt,
                equipOnInteract,
                canBeSheared,
                shearingSound);
    }
}
