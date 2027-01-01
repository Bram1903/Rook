/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.change.moving.LidPush;
import ac.rook.core.world.change.moving.MovingBlocks;
import ac.rook.core.world.change.moving.PistonListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.EntityType;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class Entities implements PistonListener, LidPush {

    private static final int DRAGON_PARTS = 8; // EnderDragon.subEntities

    private final Int2ObjectOpenHashMap<TrackedEntity> byId = new Int2ObjectOpenHashMap<>();
    private final List<TrackedEntity> all = new ArrayList<>(); // walked by index, where the map makes an iterator
    private final List<TrackedEntity> removing = new ArrayList<>();
    private final List<TrackedEntity> movableByBlocks = new ArrayList<>(); // by a piston or a lid, removed ones too
    private final NearContacts contacts = new NearContacts();
    private final ContactList shells = new ContactList();
    private final List<TrackedEntity> flights = new ArrayList<>();

    public @Nullable TrackedEntity entity(int id) {
        return byId.get(id);
    }

    public @Nullable TrackedEntity entity(int id, AfterContext context) {
        return context.cancelled() ? null : entity(id);
    }

    public @Nullable TrackedEntity entityOrRemoving(int id) {
        TrackedEntity entity = byId.get(id);
        for (int index = removing.size() - 1; index >= 0 && entity == null; index--) {
            entity = removing.get(index).id() == id ? removing.get(index) : null;
        }
        return entity;
    }

    // whether the client may still have an entity of this id that the server has removed
    public boolean removing(int id) {
        for (int index = 0; index < removing.size(); index++) {
            if (removing.get(index).id() == id) {
                return true;
            }
        }
        return false;
    }

    public boolean mayExist(int id) {
        if (byId.containsKey(id)) {
            return true;
        }
        for (int part = 1; part <= DRAGON_PARTS; part++) {
            if (isDragon(byId.get(id - part))) {
                return true;
            }
        }
        for (int index = 0; index < removing.size(); index++) {
            TrackedEntity entity = removing.get(index);
            int part = id - entity.id();
            if (part == 0 || isDragon(entity) && part > 0 && part <= DRAGON_PARTS) {
                return true;
            }
        }
        return false;
    }

    public void forEach(Consumer<TrackedEntity> action) {
        all.forEach(action);
        removing.forEach(action);
    }

    public void near(AxisAlignedBox box, List<TrackedEntity> near) {
        near(all, box, near);
        near(removing, box, near);
    }

    public boolean mayHaveReached(AxisAlignedBox box) {
        return anyReached(all, box) || anyReached(removing, box);
    }

    public void pushOn(
            AxisAlignedBox box, @Nullable AxisAlignedBox certainlyIn, @Nullable TrackedEntity ridden, EntityPush into) {
        into.clear();
        contacts.pushers(box).push(box, certainlyIn, ridden, into);
    }

    public boolean mayCollide(AxisAlignedBox box) {
        return contacts.colliders(box).mayCollide(box, null);
    }

    public boolean mayCollide(AxisAlignedBox box, TrackedEntity vehicle) {
        return contacts.colliders(box).mayCollide(box, vehicle);
    }

    public boolean mayCarry(AxisAlignedBox feet) {
        return contacts.colliders(feet).mayCarry(feet, null);
    }

    public boolean mayCarry(AxisAlignedBox feet, TrackedEntity vehicle) {
        return contacts.colliders(feet).mayCarry(feet, vehicle);
    }

    // AbstractBoat.canVehicleCollide, also with what only pushes a player
    public boolean mayCollideBoat(AxisAlignedBox box, TrackedEntity boat) {
        return contacts.pushers(box).mayCollide(box, boat);
    }

    public boolean mayCarryBoat(AxisAlignedBox feet, TrackedEntity boat) {
        return contacts.pushers(feet).mayCarry(feet, boat);
    }

    public void shellsPushOn(AxisAlignedBox box, Displacement into) {
        shells.shellsPushOn(box, into);
    }

    public void tickEnd(MovingBlocks moving) {
        for (int index = 0; index < flights.size(); index++) {
            flights.get(index).position().fly();
        }
        shells.pushEntities(this);
        moving.pushEntities(this);
    }

    public int size() {
        return all.size();
    }

    @Override
    public void pistonMoved(Box blocks) {
        for (int index = 0; index < movableByBlocks.size(); index++) {
            movableByBlocks.get(index).position().pistonMoved(blocks);
        }
    }

    @Override
    public void push(Box opened, @Nullable Direction facing) {
        for (int index = 0; index < movableByBlocks.size(); index++) {
            movableByBlocks.get(index).position().pushedByLid(opened, facing);
        }
    }

    public void add(TrackedEntity entity) {
        entity.index = all.size();
        all.add(entity);
        byId.put(entity.id(), entity);
        EntityContact contact = entity.contact();
        if (contact != EntityContact.NONE) {
            contacts.add(entity);
        }
        if (contact.movesWithShell()) {
            shells.add(entity);
        }
        if (entity.position().flies()) {
            flights.add(entity);
        }
        if (entity.position().movableByBlocks()) {
            movableByBlocks.add(entity);
        }
    }

    @Nullable
    public TrackedEntity remove(int id) {
        TrackedEntity removed = byId.remove(id);
        if (removed == null) {
            return null;
        }
        TrackedEntity last = all.removeLast();
        if (last != removed) {
            all.set(removed.index, last);
            last.index = removed.index;
        }
        return removed;
    }

    public List<TrackedEntity> removeAll() {
        List<TrackedEntity> removed = new ArrayList<>(all);
        all.clear();
        byId.clear();
        return removed;
    }

    public void startRemoval(TrackedEntity entity) {
        removing.add(entity);
    }

    public void endRemoval(TrackedEntity entity) {
        removing.remove(entity);
        contacts.remove(entity);
        shells.remove(entity);
        flights.remove(entity);
        if (entity.position().movableByBlocks()) {
            movableByBlocks.remove(entity);
        }
    }

    private static boolean isDragon(@Nullable TrackedEntity entity) {
        return entity != null && entity.type().equals(EntityType.ENDER_DRAGON);
    }

    private static boolean anyReached(List<TrackedEntity> entities, AxisAlignedBox box) {
        for (int index = 0; index < entities.size(); index++) {
            if (entities.get(index).position().mayHaveReached(box)) {
                return true;
            }
        }
        return false;
    }

    private static void near(List<TrackedEntity> entities, AxisAlignedBox box, List<TrackedEntity> near) {
        for (int index = 0; index < entities.size(); index++) {
            if (entities.get(index).position().intersects(box)) {
                near.add(entities.get(index));
            }
        }
    }
}
