/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.Pig;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;
import ac.rook.protocol.world.entity.data.field.monster.Strider;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class MountEquipment {

    private final SaddleSlot slot;
    private final SplitState<Boolean> saddle;
    private final SplitState<Boolean> bodyArmor;
    private final Transactions transactions;
    private boolean saddleMayBeTaken;

    MountEquipment(SaddleSlot slot, Transactions transactions) {
        this.slot = slot;
        this.saddle = transactions.splitState(false);
        this.bodyArmor = transactions.splitState(false);
        this.transactions = transactions;
    }

    public TriState saddled() {
        return saddle.is(true).and(slot.usable());
    }

    public boolean certainlySaddled() {
        return saddled().isTrue() && !saddleMayBeTaken;
    }

    // for a packet sent now, which the client has after the one that gave or took the saddle
    public boolean saddledOnServer() {
        return saddle.newest() && slot.usable().isTrue() && !saddleMayBeTaken;
    }

    public boolean saddleConfirmed() {
        return saddle.newestConfirmed();
    }

    public boolean unsaddledOnServer() {
        return !saddle.newest();
    }

    public boolean bodyArmorOnServer() {
        return bodyArmor.newest();
    }

    // the slot in the menu is the entity's own, so a client that takes the saddle out steers no more at once
    public void menuClicked(boolean saddleMayBeTaken) {
        this.saddleMayBeTaken = saddleMayBeTaken;
    }

    public TriState wearsBodyArmor() {
        return bodyArmor.is(true);
    }

    public void update(SetEquipment packet) {
        ItemStack sentSaddle = packet.item(EquipmentSlot.SADDLE);
        if (sentSaddle != null) {
            saddle.set(slot.fits(sentSaddle));
        }
        if (sentSaddle != null && !sentSaddle.isEmpty()) {
            transactions.queueToPostPing(() -> saddleMayBeTaken = false);
        }
        ItemStack sentArmor = packet.item(EquipmentSlot.BODY);
        if (sentArmor != null) {
            bodyArmor.set(!sentArmor.isEmpty());
        }
    }

    void updateSlot(EntityData data) {
        slot.update(data);
    }

    public void updateSaddle(EntityData data) {
        Set<HorseFlag> flags = data.get(AbstractHorse.FLAGS);
        if (flags != null) {
            saddle.set(flags.contains(HorseFlag.SADDLE));
        }
        put(data.get(Pig.SADDLE));
        put(data.get(Strider.SADDLE));
    }

    private void put(@Nullable Boolean saddled) {
        if (saddled != null) {
            saddle.set(saddled);
        }
    }
}
