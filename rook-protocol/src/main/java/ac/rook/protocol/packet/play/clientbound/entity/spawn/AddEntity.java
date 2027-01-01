/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.spawn;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.ByteAngleCodec;
import ac.rook.protocol.codec.geometry.rotation.ByteRotationCodec;
import ac.rook.protocol.codec.geometry.vector.LowPrecisionVectorCodec;
import ac.rook.protocol.codec.geometry.vector.ShortMotionCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

public final class AddEntity extends EntityPacket {
    private static final NullableField<UUID> UUID_FIELD = new NullableField<>(1);
    private static final NullableField<EntityType> ENTITY_TYPE = new NullableField<>(2);
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(3);
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(4);
    private static final FloatField HEAD_YAW = new FloatField(5);
    private static final ObjectField<Vector3d> MOTION = new ObjectField<>(6);
    private static final IntField DATA = new IntField(7);

    // Entity.recreateFromPacket of these reads the data as a direction, taken modulo their count, or as the owner
    private static final Set<EntityType> HANGING =
            Set.of(EntityType.ITEM_FRAME, EntityType.GLOW_ITEM_FRAME, EntityType.PAINTING);
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Set<EntityType> OWNED = Set.of(
            EntityType.ARROW,
            EntityType.BREEZE_WIND_CHARGE,
            EntityType.DRAGON_FIREBALL,
            EntityType.EGG,
            EntityType.ENDER_PEARL,
            EntityType.EXPERIENCE_BOTTLE,
            EntityType.FIREBALL,
            EntityType.FIREWORK_ROCKET,
            EntityType.FISHING_BOBBER,
            EntityType.ICE_BALL,
            EntityType.LINGERING_POTION,
            EntityType.LLAMA_SPIT,
            EntityType.POTION,
            EntityType.SHULKER_BULLET,
            EntityType.SMALL_FIREBALL,
            EntityType.SNOWBALL,
            EntityType.SPECTRAL_ARROW,
            EntityType.SPLASH_POTION,
            EntityType.TRIDENT,
            EntityType.WIND_CHARGE,
            EntityType.WITHER_SKULL);

    public AddEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec uuid = UUID_FIELD.as(new UuidCodec());
        FieldCodec position = POSITION.as(new Vector3dCodec());
        FieldCodec rotation = ROTATION.as(ByteRotationCodec.pitchFirst());
        FieldCodec headYaw = HEAD_YAW.as(new ByteAngleCodec());
        FieldCodec motion = MOTION.as(new ShortMotionCodec());
        FieldCodec data = DATA.asVarInt();
        FieldCodecByProtocol registered = ENTITY_TYPE.as(new RegistryEntryCodecByProtocol<>(Registries.ENTITY_TYPE));
        codecs.from(Release.V1_21_4, entityId, uuid, registered, position, rotation, headYaw, data, motion);
        codecs.from(
                Release.V1_21_9,
                entityId,
                uuid,
                registered,
                position,
                MOTION.as(new LowPrecisionVectorCodec()),
                rotation,
                headYaw,
                data);
    }

    public @Nullable UUID uuid() {
        return values.nullableAt(UUID_FIELD);
    }

    public void uuid(UUID uuid) {
        values.set(UUID_FIELD, uuid);
    }

    public @Nullable EntityType entityType() {
        return values.nullableAt(ENTITY_TYPE);
    }

    public void entityType(EntityType entityType) {
        values.set(ENTITY_TYPE, entityType);
    }

    public Vector3d position() {
        return values.objectAt(POSITION);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public double x() {
        return values.coordinateAt(POSITION, Axis.X);
    }

    public double y() {
        return values.coordinateAt(POSITION, Axis.Y);
    }

    public double z() {
        return values.coordinateAt(POSITION, Axis.Z);
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }

    public float headYaw() {
        return values.floatAt(HEAD_YAW);
    }

    public void headYaw(float headYaw) {
        values.set(HEAD_YAW, headYaw);
    }

    public Vector3d motion() {
        return values.objectAt(MOTION);
    }

    public void motion(Vector3d motion) {
        values.set(MOTION, motion.immutable());
    }

    public double motionX() {
        return values.coordinateAt(MOTION, Axis.X);
    }

    public double motionY() {
        return values.coordinateAt(MOTION, Axis.Y);
    }

    public double motionZ() {
        return values.coordinateAt(MOTION, Axis.Z);
    }

    public int data() {
        return values.intAt(DATA);
    }

    public @Nullable Direction direction() {
        EntityType type = entityType();
        return type != null && HANGING.contains(type) ? DIRECTIONS[Math.abs(data() % DIRECTIONS.length)] : null;
    }

    public @Nullable Integer ownerId() {
        EntityType type = entityType();
        return type != null && OWNED.contains(type) ? data() : null;
    }

    public void ownerId(int ownerId) {
        values.set(DATA, ownerId);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        super.mapIds(ids);
        Integer owner = ownerId();
        if (owner != null && ids.mapOptional(owner) != owner) {
            ownerId(ids.mapOptional(owner));
        }
    }
}
