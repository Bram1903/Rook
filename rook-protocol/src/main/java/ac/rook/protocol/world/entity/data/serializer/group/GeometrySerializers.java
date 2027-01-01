/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.geometry.direction.DirectionCodecs;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.geometry.rotation.QuaternionCodec;
import ac.rook.protocol.codec.geometry.rotation.RotationsCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3fCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.rotation.Quaternionf;
import ac.rook.protocol.geometry.rotation.Rotations;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.world.dimension.DimensionCodecByProtocol;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;
import ac.rook.protocol.world.level.GlobalPosition;

import java.util.List;

public final class GeometrySerializers implements SerializerGroup {
    private final BlockPositionCodec position = new BlockPositionCodec();
    private final DimensionCodecByProtocol dimension = new DimensionCodecByProtocol();
    private final DirectionCodecs directions = new DirectionCodecs();

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<BlockPosition> blockPosition = protocol -> new RequiredCodec<>(position);
        NullableCodecByProtocol<BlockPosition> optionalBlockPosition = protocol -> new OptionalValueCodec<>(position);
        NullableCodecByProtocol<GlobalPosition> optionalGlobalPosition =
                protocol -> new OptionalValueCodec<>(new CompositeCodec<>(
                        dimension.on(protocol),
                        GlobalPosition::dimension,
                        position,
                        GlobalPosition::position,
                        GlobalPosition::new));
        NullableCodecByProtocol<Direction> direction = same(directions.wrapping());
        NullableCodecByProtocol<Rotations> rotations = same(new RotationsCodec());
        NullableCodecByProtocol<Vector3f> vector = same(new Vector3fCodec());
        NullableCodecByProtocol<Quaternionf> quaternion = same(new QuaternionCodec());
        return List.of(
                SerializerCodec.of("BLOCK_POS", BlockPosition.class, blockPosition),
                SerializerCodec.of("OPTIONAL_BLOCK_POS", BlockPosition.class, optionalBlockPosition),
                SerializerCodec.of("OPTIONAL_GLOBAL_POS", GlobalPosition.class, optionalGlobalPosition),
                SerializerCodec.of("DIRECTION", Direction.class, direction),
                SerializerCodec.of("ROTATIONS", Rotations.class, rotations),
                SerializerCodec.of("VECTOR3", Vector3f.class, vector),
                SerializerCodec.of("QUATERNION", Quaternionf.class, quaternion));
    }

    private static <T> NullableCodecByProtocol<T> same(Codec<T> codec) {
        NullableCodec<T> required = new RequiredCodec<>(codec);
        return protocol -> required;
    }
}
