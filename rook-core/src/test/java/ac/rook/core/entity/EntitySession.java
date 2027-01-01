/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.movement.MinecartStep;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class EntitySession {

    private static final Rotation ROTATION = new Rotation(0.0F, 0.0F);
    private static final Vector3d STILL = Vector3d.of(0.0, 0.0, 0.0);

    private final WorldSession world;

    public EntitySession(Release release) {
        this(release, null);
    }

    public EntitySession(Release release, @Nullable List<Identifier> enabledFeatures) {
        this(new WorldSession(release), enabledFeatures);
    }

    public EntitySession(WorldSession world, @Nullable List<Identifier> enabledFeatures) {
        this.world = world;
        if (enabledFeatures != null) {
            world.session().leavePlay();
            world.session()
                    .sendToClient(
                            Configuration.Clientbound.UPDATE_ENABLED_FEATURES,
                            packet -> packet.features(enabledFeatures));
            world.session().sendToClient(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
            world.session().send(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});
            world.session().join();
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int chunkX = x;
                int chunkZ = z;
                world.confirmed(() -> world.groundChunk(chunkX, chunkZ));
            }
        }
    }

    public WorldSession world() {
        return world;
    }

    public TrackedEntity entity(int id) {
        return world.player().entities().entity(id);
    }

    public Box boundingBox(int id) {
        return entity(id).boundingBox();
    }

    public int[] add(int id, EntityType type, double x, double y, double z) {
        return add(id, type, x, y, z, ROTATION);
    }

    public int[] add(int id, EntityType type, double x, double y, double z, Rotation rotation) {
        return world.serverTick(() -> {
            if (type.equals(EntityType.PLAYER)) {
                world.session().sendPlayerInfo(uniqueId(id), GameMode.SURVIVAL, Action.ADD_PLAYER);
            }
            addUnlisted(id, type, x, y, z, rotation);
        });
    }

    public void addUnlisted(int id, EntityType type, double x, double y, double z, Rotation rotation) {
        world.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(id);
            add.uuid(uniqueId(id));
            add.entityType(type);
            add.position(Vector3d.of(x, y, z));
            add.rotation(rotation);
            add.motion(STILL);
        });
    }

    public static UUID uniqueId(int id) {
        return new UUID(3, id);
    }

    public void moveVehicle(double x, double y, double z, float yaw) {
        world.session().send(Play.Serverbound.MOVE_VEHICLE, move -> {
            move.position(Vector3d.of(x, y, z));
            move.rotation(new Rotation(yaw, 0.0F));
        });
    }

    public int[] sync(int id, double x, double y, double z) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.ENTITY_POSITION_SYNC, sync -> {
            sync.entityId(id);
            sync.position(Vector3d.of(x, y, z));
            sync.motion(STILL);
            sync.rotation(ROTATION);
        }));
    }

    public int[] thrown(int id, EntityType type, int owner, double x, double y, double z, double motionX) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(id);
            add.uuid(new UUID(3, id));
            add.entityType(type);
            add.position(Vector3d.of(x, y, z));
            add.rotation(ROTATION);
            add.motion(Vector3d.of(motionX, 0.0, 0.0));
            add.ownerId(owner);
        }));
    }

    public int[] motion(int id, double x, double y, double z) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
            packet.entityId(id);
            packet.motion(Vector3d.of(x, y, z));
        }));
    }

    public int[] alongTrack(int id, double... xs) {
        List<MinecartStep> steps = new ArrayList<>();
        for (double x : xs) {
            steps.add(MinecartStep.of(Vector3d.of(x, 64.0, 0.5), STILL, ROTATION, 1.0F));
        }
        return world.serverTick(
                () -> world.session().sendToClient(Play.Clientbound.MOVE_MINECART_ALONG_TRACK, packet -> {
                    packet.entityId(id);
                    packet.steps(steps);
                }));
    }

    public int[] passengers(int vehicle, int... passengers) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.SET_PASSENGERS, packet -> {
            packet.vehicle(vehicle);
            packet.passengers(IntList.of(passengers));
        }));
    }

    public int[] data(int id, EntityType type, Consumer<EntityData> fields) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(id);
            fields.accept(data.entityData(type));
        }));
    }

    public int[] wakeUp(int id) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.ANIMATE, animate -> {
            animate.entityId(id);
            animate.action(Animate.Action.WAKE_UP);
        }));
    }

    public int[] pistonEvent(int x, int y, int z) {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(new BlockPosition(x, y, z));
            event.blockType(BlockType.PISTON);
        }));
    }

    public void receive(int[] pings) {
        world.receive(pings);
    }

    public void tickEnds(int count) {
        for (int ended = 0; ended < count; ended++) {
            world.session().tickEnd();
        }
    }
}
