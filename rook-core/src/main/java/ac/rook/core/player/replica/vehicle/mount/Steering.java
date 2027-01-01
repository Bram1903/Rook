/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.mount.state.HorseState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.item.ItemType;

import java.util.function.Function;
import java.util.function.Predicate;

public final class Steering {

    private static final int SADDLE_SLOT = 0; // AbstractMountInventoryMenu.SLOT_SADDLE

    private final Vehicle vehicle;
    private final Inventory inventory;
    private final Function<Mount, TriState> noRod = this::rodMissing;
    private final Predicate<Mount> certainRod = mount -> rodMissing(mount).isFalse();

    public Steering(Vehicle vehicle, Inventory inventory) {
        this.vehicle = vehicle;
        this.inventory = inventory;
    }

    // for a packet sent now, which the client has after the rod or saddle still on its way. It may put away a rod it
    // steers with already
    public boolean mayHoldRodOnServer(Mount mount) {
        ItemType rod = mount.state().steeredWith();
        SlotContents selected = inventory.selected();
        boolean onItsWay = !selected.newestConfirmed() || !mount.equipment().saddleConfirmed();
        return rod == null || onItsWay && rod.equals(selected.newest().type());
    }

    public boolean lacksRodOnServer(Mount mount) {
        ItemType rod = mount.state().steeredWith();
        SlotContents selected = inventory.selected();
        return rod != null
                && !selected.newestConfirmed()
                && !rod.equals(selected.newest().type())
                && inventory.offHand().isHolding(rod).isFalse();
    }

    public boolean cannotSteer() {
        return drivesNothing()
                || lacksSaddle().or(lacksRod()).or(lacksHarness()).isTrue();
    }

    // Entity.getControllingPassenger, of every vehicle the client may be on
    public boolean drivesNothing() {
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden == null ? !vehicle.riding().isFalse() : ridden.riding().mayBeDrivenByPlayer()) {
                return false;
            }
        }
        return true;
    }

    public TriState lacksSaddle() {
        return everyMount(Mount::lacksSaddle).and(inventory.menus().mountSlotEmpty(SADDLE_SLOT));
    }

    public TriState lacksRod() {
        return everyMount(noRod);
    }

    public TriState lacksHarness() {
        return everyMount(Mount::lacksHarness);
    }

    public TriState onStillTimeout() {
        return everyMount(Mount::onStillTimeout);
    }

    // AbstractHorse.canJump, on those that keep PlayerRideableJumping.getJumpCooldown at zero
    public boolean canJump() {
        return vehicle.all(ridden -> ridden != null && HorseState.TYPES.contains(ridden.type()))
                && lacksSaddle().isFalse();
    }

    // Entity.isLocalInstanceAuthoritative, on what needs no more than a saddle or nothing at all
    public boolean certainlySteers() {
        return certainlySteers(Steering::needsNoRod);
    }

    // Minecraft.handleKeybinds may put the rod away a tick before MultiPlayerGameMode.tick sends the slot
    public boolean certainlySteersWithRod() {
        return certainlySteers(certainRod);
    }

    private boolean certainlySteers(Predicate<Mount> rod) {
        TrackedEntity ridden = vehicle.riding().isTrue() && vehicle.certain() ? vehicle.possible(0) : null;
        if (ridden == null
                || ridden.riding().mayBeUncontrolled()
                || !ridden.riding().mayStandAlone()
                || !ridden.riding().vehicleCertain()) {
            return false;
        }
        if (ridden.boat()) {
            return true;
        }
        Mount mount = ridden.mount();
        return mount != null
                && ridden.dying().isFalse() // LivingEntity.isEquippableInSlot
                && mount.state().steeredBySaddle()
                && rod.test(mount)
                && mount.equipment().certainlySaddled();
    }

    public void menuClicked() {
        if (!inventory.menus().mayBeMountMenu()) {
            return;
        }
        boolean saddleMayBeTaken = inventory.menus().mountSlotEmpty(SADDLE_SLOT).canBeTrue();
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            Mount mount = ridden == null ? null : ridden.mount();
            if (mount != null) {
                mount.equipment().menuClicked(saddleMayBeTaken);
            }
        }
    }

    boolean certainlyHoldsRod(Mount mount) {
        return certainRod.test(mount)
                && !inventory.selectedSlot().mayHaveSelectedAnother()
                && mount.equipment().certainlySaddled();
    }

    long slotsSent() {
        return inventory.selectedSlot().sentCount();
    }

    public String mountName() {
        TrackedEntity ridden = vehicle.newest();
        return ridden == null ? "" : ridden.type().identifier().path();
    }

    private static boolean needsNoRod(Mount mount) {
        return mount.state().steeredWith() == null;
    }

    private TriState rodMissing(Mount mount) {
        ItemType rod = mount.state().steeredWith();
        return rod == null ? TriState.FALSE : inventory.canHold(rod).not();
    }

    private TriState everyMount(Function<Mount, TriState> rule) {
        TriState every = TriState.FALSE;
        boolean riding = false;
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden != null) {
                Mount mount = ridden.mount();
                TriState missing = mount == null ? TriState.FALSE : rule.apply(mount);
                every = riding ? every.and(missing) : missing;
                riding = true;
            }
        }
        return every;
    }
}
