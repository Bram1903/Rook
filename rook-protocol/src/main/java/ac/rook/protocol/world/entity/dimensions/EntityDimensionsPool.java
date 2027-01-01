/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.data.field.entity.PoseIds;
import ac.rook.protocol.world.entity.dimensions.attachment.PooledAttachments;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EntityDimensionsPool {
    private static final int NO_BABY = 0;
    private static final int NO_ATTACHMENTS = 0;
    private static final int LIVING = 1;
    private static final int ANIMAL = 2;

    public EntityDimensionsLists read(byte[] bytes, String[] names) {
        ByteReader reader = new ByteReader(bytes, "entity_dimensions.pool");
        FileFormat.ENTITY_DIMENSIONS_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);

        Pose[] poses = poses(reader, names);
        PooledAttachments[] attachments = new PooledAttachments[reader.readCount()];
        for (int index = 0; index < attachments.length; index++) {
            attachments[index] = attachments(reader);
        }
        EntityDimensions[] dimensions = new EntityDimensions[reader.readCount()];
        for (int index = 0; index < dimensions.length; index++) {
            dimensions[index] = dimensions(reader, attachments);
        }
        List<Map<Pose, EntityDimensions>> byPose = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            byPose.add(byPose(reader, runs.read(dimensions.length), poses, dimensions));
        }
        TypeDimensions[] rows = new TypeDimensions[reader.readCount()];
        for (int row = 0; row < rows.length; row++) {
            rows[row] = row(reader, byPose);
        }
        List<Map<EntityType, TypeDimensions>> lists = new ArrayList<>();
        for (int list = reader.readCount(); list > 0; list--) {
            lists.add(byType(reader, names, rows));
        }

        reader.requireEnd();
        return new EntityDimensionsLists(lists);
    }

    private static EntityDimensions dimensions(ByteReader reader, PooledAttachments[] attachments) {
        float width = reader.readFloat();
        float height = reader.readFloat();
        float eyeHeight = reader.readFloat();
        boolean fixed = reader.readByte() != 0;
        int attached = reader.readReference(attachments.length + 1);
        return new EntityDimensions(
                width, height, eyeHeight, fixed, attached == NO_ATTACHMENTS ? null : attachments[attached - 1]);
    }

    private static TypeDimensions row(ByteReader reader, List<Map<Pose, EntityDimensions>> byPose) {
        int flags = reader.readByte();
        int updateInterval = reader.readVarInt();
        Map<Pose, EntityDimensions> adult = byPose.get(reader.readReference(byPose.size()));
        int baby = reader.readReference(byPose.size() + 1);
        return new TypeDimensions(
                (flags & LIVING) != 0,
                (flags & ANIMAL) != 0,
                updateInterval,
                adult,
                baby == NO_BABY ? null : byPose.get(baby - 1));
    }

    private static Map<EntityType, TypeDimensions> byType(ByteReader reader, String[] names, TypeDimensions[] rows) {
        Map<EntityType, TypeDimensions> byType = new HashMap<>();
        for (int entity = reader.readCount(); entity > 0; entity--) {
            EntityType type = new EntityType(Identifier.parse(names[reader.readReference(names.length)]));
            if (byType.put(type, rows[reader.readReference(rows.length)]) != null) {
                throw reader.malformed("gives the entity type " + type + " two rows");
            }
        }
        return Map.copyOf(byType);
    }

    private static Pose[] poses(ByteReader reader, String[] names) {
        Map<String, Pose> known = new HashMap<>();
        for (Pose pose : new PoseIds().all()) {
            known.put(pose.name(), pose);
        }
        Pose[] poses = new Pose[reader.readCount()];
        for (int index = 0; index < poses.length; index++) {
            String name = names[reader.readReference(names.length)];
            Pose pose = known.get(name);
            if (pose == null) {
                throw reader.malformed("names the unknown pose " + name);
            }
            poses[index] = pose;
        }
        return poses;
    }

    private static PooledAttachments attachments(ByteReader reader) {
        Vector3d vehicle = point(reader);
        List<Vector3d> passengers = new ArrayList<>();
        for (int passenger = reader.readCount(); passenger > 0; passenger--) {
            passengers.add(point(reader));
        }
        if (passengers.isEmpty()) {
            throw reader.malformed("has attachments without a passenger point");
        }
        return new PooledAttachments(vehicle, passengers);
    }

    private static Vector3d point(ByteReader reader) {
        return Vector3d.of(reader.readDouble(), reader.readDouble(), reader.readDouble());
    }

    private static Map<Pose, EntityDimensions> byPose(
            ByteReader reader, int[] references, Pose[] poses, EntityDimensions[] dimensions) {
        if (references.length != poses.length) {
            throw reader.malformed("has a list of " + references.length + " poses where it names " + poses.length);
        }
        Map<Pose, EntityDimensions> byPose = new HashMap<>();
        for (int place = 0; place < references.length; place++) {
            if (references[place] >= 0) {
                byPose.put(poses[place], dimensions[references[place]]);
            }
        }
        if (!byPose.containsKey(Pose.STANDING)) {
            throw reader.malformed("has a list of poses without standing");
        }
        return Map.copyOf(byPose);
    }
}
