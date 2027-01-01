/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.world.entity.data.field.animal.ArmadilloState;
import ac.rook.protocol.world.entity.data.field.animal.CopperGolemState;
import ac.rook.protocol.world.entity.data.field.animal.SnifferState;
import ac.rook.protocol.world.entity.data.field.animal.WeatherState;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;

import java.util.List;

// each state is its place in vanilla's enum, read as vanilla's map of its ids reads one it does not know
public final class StateSerializers implements SerializerGroup {
    private static final List<SnifferState> SNIFFER_STATES = List.of(
            SnifferState.IDLING,
            SnifferState.FEELING_HAPPY,
            SnifferState.SCENTING,
            SnifferState.SNIFFING,
            SnifferState.SEARCHING,
            SnifferState.DIGGING,
            SnifferState.RISING);
    private static final NullableCodec<SnifferState> SNIFFER_STATE = state(OutOfBounds.ZERO, SNIFFER_STATES);

    @Override
    public List<SerializerCodec<?>> serializers() {
        NullableCodecByProtocol<SnifferState> sniffer = protocol -> SNIFFER_STATE;
        return List.of(
                SerializerCodec.of("SNIFFER_STATE", SnifferState.class, sniffer),
                SerializerCodec.of(
                        "ARMADILLO_STATE",
                        ArmadilloState.class,
                        same(state(
                                OutOfBounds.ZERO,
                                List.of(
                                        ArmadilloState.IDLE,
                                        ArmadilloState.ROLLING,
                                        ArmadilloState.SCARED,
                                        ArmadilloState.UNROLLING)))),
                SerializerCodec.of(
                        "COPPER_GOLEM_STATE",
                        CopperGolemState.class,
                        same(state(
                                OutOfBounds.ZERO,
                                List.of(
                                        CopperGolemState.IDLE,
                                        CopperGolemState.GETTING_ITEM,
                                        CopperGolemState.GETTING_NO_ITEM,
                                        CopperGolemState.DROPPING_ITEM,
                                        CopperGolemState.DROPPING_NO_ITEM)))),
                SerializerCodec.of(
                        "WEATHERING_COPPER_STATE",
                        WeatherState.class,
                        same(state(
                                OutOfBounds.CLAMP,
                                List.of(
                                        WeatherState.UNAFFECTED,
                                        WeatherState.EXPOSED,
                                        WeatherState.WEATHERED,
                                        WeatherState.OXIDIZED)))));
    }

    private static <T> NullableCodec<T> state(OutOfBounds outOfBounds, List<T> states) {
        Codec<T> codec = new ConstantCodec<>(new VarIntCodec(), outOfBounds, states);
        return new RequiredCodec<>(codec);
    }

    private static <T> NullableCodecByProtocol<T> same(NullableCodec<T> codec) {
        return protocol -> codec;
    }
}
