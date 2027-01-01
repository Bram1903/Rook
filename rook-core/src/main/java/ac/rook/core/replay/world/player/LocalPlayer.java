/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player;

import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.player.inventory.RecordedInventory;
import ac.rook.protocol.world.inventory.MenuLayout;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

// the recorded client's own player. Its entity is one of the level's
public final class LocalPlayer {

    private static final int NONE = -1;

    @Getter
    private final RecordedInventory inventory;

    // the packets the server sends to this client alone
    @Getter
    private final LastPackets packets;

    @Getter
    private int id = NONE;

    @Getter
    private int vehicleId = NONE;

    // ticks a second, 0 where the server sent none
    @Getter
    @Setter(AccessLevel.PACKAGE)
    private float tickRate;

    public LocalPlayer(MenuLayout inventoryMenu) {
        this(new RecordedInventory(inventoryMenu), new LastPackets());
    }

    private LocalPlayer(RecordedInventory inventory, LastPackets packets) {
        this.inventory = inventory;
        this.packets = packets;
    }

    public boolean joined() {
        return id != NONE;
    }

    public void join(int entityId) {
        id = entityId;
        dismount();
    }

    // a login or a respawn makes a new LocalPlayer, and its inventory with it
    public void renew() {
        inventory.clear();
        packets.clear();
        tickRate = 0.0F;
    }

    public void leave() {
        id = NONE;
        dismount();
    }

    public void dismount() {
        vehicleId = NONE;
    }

    public LocalPlayer copy() {
        LocalPlayer copy = new LocalPlayer(inventory.copy(), packets.copy());
        copy.id = id;
        copy.vehicleId = vehicleId;
        copy.tickRate = tickRate;
        return copy;
    }

    boolean rides(int entityId) {
        return entityId == vehicleId;
    }

    void ride(int entityId) {
        vehicleId = entityId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LocalPlayer player
                && player.id == id
                && player.vehicleId == vehicleId
                && player.tickRate == tickRate
                && player.inventory.equals(inventory)
                && player.packets.equals(packets);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, vehicleId, tickRate, inventory, packets);
    }
}
