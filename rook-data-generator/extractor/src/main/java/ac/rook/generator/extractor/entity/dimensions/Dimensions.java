package ac.rook.generator.extractor.entity.dimensions;

import ac.rook.generator.extracted.entity.dimensions.AttachmentPoints;
import ac.rook.generator.extracted.entity.dimensions.EntityDimensions;
import ac.rook.generator.extracted.entity.dimensions.EntityKind;
import ac.rook.generator.extracted.entity.dimensions.Point;
import ac.rook.generator.extracted.entity.dimensions.PoseDimensions;
import ac.rook.generator.extractor.standin.reflect.Fields;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Dimensions {
    private final String entityType;

    public Dimensions(String entityType) {
        this.entityType = entityType;
    }

    public EntityDimensions of(Entity adult, Entity young) {
        EntityKind kind = new EntityKind(
                adult instanceof LivingEntity,
                adult instanceof Animal,
                adult.getType().updateInterval());
        return new EntityDimensions(entityType, kind, byPose(adult), Babies.make(young) ? byPose(young) : null);
    }

    private static SortedMap<String, PoseDimensions> byPose(Entity entity) {
        SortedMap<String, PoseDimensions> byPose = new TreeMap<>();
        for (Pose pose : Pose.values()) {
            entity.setPose(pose); // a warden sizes itself by the pose it has, not by the one it is given
            byPose.put(pose.name().toLowerCase(Locale.ROOT), dimensions(entity.getDimensions(pose)));
        }
        return byPose;
    }

    private static PoseDimensions dimensions(net.minecraft.world.entity.EntityDimensions dimensions) {
        return new PoseDimensions(
                dimensions.width(),
                dimensions.height(),
                dimensions.eyeHeight(),
                dimensions.fixed(),
                attachments(dimensions.attachments()));
    }

    @SuppressWarnings("unchecked")
    private static AttachmentPoints attachments(EntityAttachments attachments) {
        Map<EntityAttachment, List<Vec3>> points = (Map<EntityAttachment, List<Vec3>>)
                Objects.requireNonNull(Fields.get(attachments, EntityAttachments.class, "attachments"));
        return new AttachmentPoints(
                point(points.get(EntityAttachment.VEHICLE).getFirst()),
                points.get(EntityAttachment.PASSENGER).stream()
                        .map(Dimensions::point)
                        .toList());
    }

    private static Point point(Vec3 point) {
        return new Point(point.x, point.y, point.z);
    }
}
