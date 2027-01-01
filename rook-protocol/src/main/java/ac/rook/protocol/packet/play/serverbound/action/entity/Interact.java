/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.entity;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionFieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionPart;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.LowPrecisionVectorCodec;
import ac.rook.protocol.codec.geometry.vector.SinglePrecisionVectorCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class Interact extends ServerboundPacket {
    private static final IntField ENTITY_ID = new IntField(0);
    private static final NullableField<Action> ACTION = new NullableField<>(1);
    private static final NullableField<Vector3d> POSITION = new NullableField<>(2);
    private static final NullableField<InteractionHand> HAND = new NullableField<>(3);
    private static final BooleanField USING_SECONDARY_ACTION = new BooleanField(4);
    private static final List<Action> ACTIONS = List.of(Action.INTERACT, Action.ATTACK, Action.INTERACT_AT);

    public Interact(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        InteractionHandCodecs hands = new InteractionHandCodecs();
        ActionPart<Action, Vector3d> position =
                new ActionPart<>(POSITION, new SinglePrecisionVectorCodec(), List.of(Action.INTERACT_AT));
        ActionPart<Action, InteractionHand> hand =
                new ActionPart<>(HAND, hands.rejectingUnknown(), List.of(Action.INTERACT, Action.INTERACT_AT));
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec usingSecondaryAction = USING_SECONDARY_ACTION.asBoolean();
        codecs.from(Release.V1_21_4, entityId, action(List.of(position, hand)), usingSecondaryAction);
        codecs.from(
                Release.V26_1,
                entityId,
                HAND.as(hands.mainHandForUnknown()),
                POSITION.as(new LowPrecisionVectorCodec()),
                usingSecondaryAction);
    }

    private static FieldCodec action(List<ActionPart<Action, ?>> parts) {
        return new ActionFieldCodec<>(
                ACTION, new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, ACTIONS), parts);
    }

    @Override
    public boolean finite() {
        Vector3d position = position();
        return position == null || position.finite();
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    public @Nullable Action action() {
        return values.nullableAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    public @Nullable Vector3d position() {
        return values.nullableAt(POSITION);
    }

    public void position(@Nullable Vector3d position) {
        values.set(POSITION, position == null ? null : position.immutable());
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

    public @Nullable InteractionHand hand() {
        return values.nullableAt(HAND);
    }

    public void hand(@Nullable InteractionHand hand) {
        values.set(HAND, hand);
    }

    public @Nullable Integer handId() {
        return values.sentNumberOrNull(HAND);
    }

    public boolean usingSecondaryAction() {
        return values.booleanAt(USING_SECONDARY_ACTION);
    }

    public void usingSecondaryAction(boolean usingSecondaryAction) {
        values.set(USING_SECONDARY_ACTION, usingSecondaryAction);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }

    public enum Action {
        INTERACT,
        ATTACK,
        INTERACT_AT;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
