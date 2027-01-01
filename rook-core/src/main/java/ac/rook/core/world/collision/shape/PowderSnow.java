/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.EntityTypeTags;
import ac.rook.protocol.world.item.ItemType;

import java.util.List;
import java.util.Objects;

// PowderSnowBlock.getCollisionShape
public final class PowderSnow {

    private static final double MIN_FALL = 2.5;
    private static final Box FALLING = new Box(0.0, 0.0, 0.0, 1.0, 0.9F, 1.0);
    private static final Shape NONE = Shape.of(List.of());
    private static final Shape FALLING_ONLY = Shape.of(List.of(FALLING));
    private static final Shape FALLING_OR_FULL =
            Shape.of(List.of(FALLING, Shape.FULL_BLOCK.boxes().getFirst()));

    private final ProtocolUser user;
    private final SlotContents boots;
    private final Positions positions;
    private final Vehicle vehicle;

    public PowderSnow(ProtocolUser user, InventoryMenu menu, Positions positions, Vehicle vehicle) {
        this.user = user;
        this.boots = Objects.requireNonNull(menu.inventorySlot(InventoryIndex.FEET));
        this.positions = positions;
        this.vehicle = vehicle;
    }

    // canEntityWalkOnPowderSnow
    public boolean mayWalkOn() {
        return boots.mayHoldOther()
                || boots.isHolding(ItemType.LEATHER_BOOTS).canBeTrue()
                || user.data()
                        .registry(Registries.ENTITY_TYPE)
                        .tag(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS)
                        .contains(EntityType.PLAYER);
    }

    Shape maxShape() {
        boolean falling = positions.maxFallDistance() > MIN_FALL
                || vehicle.riding().canBeTrue() && !vehicle.moves().previous().onGround();
        if (mayWalkOn()) {
            return falling ? FALLING_OR_FULL : Shape.FULL_BLOCK;
        }
        return falling ? FALLING_ONLY : NONE;
    }
}
