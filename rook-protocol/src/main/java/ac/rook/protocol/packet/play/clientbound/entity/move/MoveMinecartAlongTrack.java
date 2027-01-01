/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.MinecartStep;
import ac.rook.protocol.world.entity.movement.codec.MinecartStepCodec;

import java.util.List;

public final class MoveMinecartAlongTrack extends EntityPacket {
    private static final ObjectField<List<MinecartStep>> STEPS = new ObjectField<>(1);

    public MoveMinecartAlongTrack(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), STEPS.as(new ListCodec<>(new MinecartStepCodec())));
    }

    public List<MinecartStep> steps() {
        return values.objectAt(STEPS);
    }

    public void steps(List<MinecartStep> steps) {
        values.set(STEPS, List.copyOf(steps));
    }
}
