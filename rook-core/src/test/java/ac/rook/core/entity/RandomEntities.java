/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.PlaySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.data.field.living.Mob;
import ac.rook.protocol.world.entity.data.field.living.MobFlag;
import ac.rook.protocol.world.entity.data.field.monster.Shulker;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

// a few entities to which something happens every tick, and pongs that come back late
final class RandomEntities {

    private static final List<EntityType> TYPES = List.of(
            EntityType.OAK_BOAT,
            EntityType.SHULKER,
            EntityType.COW,
            EntityType.HORSE,
            EntityType.PIG,
            EntityType.CAMEL);
    private static final int COUNT = 24;
    private static final int MAX_LATE = 4;
    private static final Rotation ROTATION = new Rotation(0.0F, 0.0F);
    private static final Vector3d STILL = Vector3d.of(0.0, 0.0, 0.0);
    private static final BlockPosition PISTON = new BlockPosition(2, 64, 2);

    private final Random random;
    private final EntitySession entities;
    private final WorldSession world;
    private final PlaySession session;
    private final Queue<int[]> pings = new ArrayDeque<>();

    RandomEntities(Release release, long seed) {
        this.random = new Random(seed);
        this.entities = new EntitySession(release);
        this.world = entities.world();
        this.session = world.session();

        world.confirmed(() -> world.block(PISTON.x(), PISTON.y(), PISTON.z(), BlockType.PISTON));
        world.confirmed(() -> {
            for (int id = 0; id < COUNT; id++) {
                add(id);
            }
        });
    }

    private void add(int id) {
        entities.addUnlisted(id + 1, type(id), coordinate(), 64.0, coordinate(), ROTATION);
    }

    private static EntityType type(int id) {
        return TYPES.get(id % TYPES.size());
    }

    private double coordinate() {
        return random.nextInt(24 * 16) / 16.0 - 12.0;
    }

    Entities tracked() {
        return session.player().entities();
    }

    void tick() {
        pings.add(world.serverTick(() -> {
            for (int change = random.nextInt(4); change > 0; change--) {
                change(random.nextInt(COUNT));
            }
        }));
        while (pings.size() > random.nextInt(MAX_LATE + 1)) {
            entities.receive(pings.remove());
        }
        session.tickEnd();
    }

    private void change(int id) {
        switch (random.nextInt(11)) {
            case 0, 1 -> move(id);
            case 2 -> teleport(id);
            case 3, 4 -> passengers(id, random.nextBoolean());
            case 5 -> data(id, data -> data.set(Entity.POSE, random.nextBoolean() ? Pose.SITTING : Pose.STANDING));
            case 6 -> scale(id);
            case 7 -> piston();
            case 8 -> openShell(id);
            case 9 -> noAi(id);
            default -> addAgain(id);
        }
    }

    private void move(int id) {
        session.sendToClient(Play.Clientbound.MOVE_ENTITY_POS, move -> {
            move.entityId(id + 1);
            move.delta(Vector3d.of(random.nextInt(9) / 4.0 - 1.0, 0.0, random.nextInt(9) / 4.0 - 1.0));
        });
    }

    private void teleport(int id) {
        session.sendToClient(Play.Clientbound.TELEPORT_ENTITY, teleport -> {
            teleport.entityId(id + 1);
            teleport.position(Vector3d.of(coordinate(), 64.0, coordinate()));
            teleport.motion(STILL);
            teleport.rotation(ROTATION);
            teleport.relatives(Set.of());
        });
    }

    // on or off, and at times both in one server tick
    private void passengers(int id, boolean alsoOff) {
        int passenger = random.nextInt(COUNT) + 1;
        if (passenger != id + 1) {
            sendPassengers(id, IntList.of(passenger));
        }
        if (alsoOff) {
            sendPassengers(id, IntList.of());
        }
    }

    private void sendPassengers(int id, IntList passengers) {
        session.sendToClient(Play.Clientbound.SET_PASSENGERS, packet -> {
            packet.vehicle(id + 1);
            packet.passengers(passengers);
        });
    }

    private void data(int id, Consumer<EntityData> fields) {
        session.sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(id + 1);
            fields.accept(data.entityData(type(id)));
        });
    }

    private void scale(int id) {
        session.sendToClient(Play.Clientbound.UPDATE_ATTRIBUTES, packet -> {
            packet.entityId(id + 1);
            packet.attributes(List.of(AttributeSnapshot.of(Attribute.SCALE, 0.5 + random.nextInt(8) / 2.0)));
        });
    }

    private void piston() {
        session.sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(PISTON);
            event.blockType(BlockType.PISTON);
            event.eventData(random.nextInt(6));
        });
    }

    private void openShell(int id) {
        int shulker = id - id % TYPES.size() + TYPES.indexOf(EntityType.SHULKER);
        data(shulker, data -> data.set(Shulker.PEEK, (byte) random.nextInt(101)));
    }

    private void noAi(int id) {
        Set<MobFlag> flags = random.nextBoolean() ? Set.of(MobFlag.NO_AI) : Set.of();
        if (!type(id).equals(EntityType.OAK_BOAT)) {
            data(id, data -> data.set(Mob.MOB_FLAGS, flags));
        }
    }

    private void addAgain(int id) {
        session.sendToClient(Play.Clientbound.REMOVE_ENTITIES, packet -> packet.entityIds(IntList.of(id + 1)));
        add(id);
    }
}
