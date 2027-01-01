/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.player;

import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.player.inventory.RecordedInventory;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class PlayerEquipment implements ScenePart {

    private final RecordedPlayer player;
    private final RecordedInventory inventory;
    private final PacketQueue queue;
    private Map<EquipmentSlot, ItemStack> sent;

    public PlayerEquipment(RecordedPlayer player, RecordedInventory inventory, PacketQueue queue) {
        this.player = player;
        this.inventory = inventory;
        this.queue = queue;
        this.sent = inventory.equipment();
    }

    @Override
    public void update() {
        Map<EquipmentSlot, ItemStack> now = inventory.equipment();
        Map<EquipmentSlot, ItemStack> changed = new HashMap<>(now);
        changed.entrySet().removeAll(sent.entrySet());
        if (!changed.isEmpty()) {
            queue.add(player.equipment(changed));
            sent = now;
        }
    }
}
