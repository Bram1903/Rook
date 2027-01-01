/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.state;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.clock.WorldClock;
import ac.rook.protocol.world.level.ClockNetworkState;
import ac.rook.protocol.world.level.time.ClockNetworkStateCodec;

import java.util.Map;

public final class SetTime extends ClientboundPacket {
    private static final Codec<ClockNetworkState> STATE = new ClockNetworkStateCodec();

    private static final LongField GAME_TIME = new LongField(0);
    private static final LongField DAY_TIME = new LongField(1);
    private static final BooleanField TICK_DAY_TIME = new BooleanField(2);
    private static final NullableField<Map<WorldClock, ClockNetworkState>> CLOCK_UPDATES = new NullableField<>(3);

    public SetTime(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        RegistryEntryCodecByProtocol<WorldClock> clock = new RegistryEntryCodecByProtocol<>(Registries.WORLD_CLOCK);
        CodecByProtocol<Map<WorldClock, ClockNetworkState>> clocks =
                protocol -> new MapCodec<>(clock.on(protocol), STATE, Integer.MAX_VALUE);
        codecs.from(Release.V1_21_4, GAME_TIME.asLong(), DAY_TIME.asLong(), TICK_DAY_TIME.asBoolean());
        codecs.from(Release.V26_1, GAME_TIME.asLong(), CLOCK_UPDATES.as(clocks));
    }

    public Map<WorldClock, ClockNetworkState> clockUpdates() {
        Map<WorldClock, ClockNetworkState> clocks = values.nullableAt(CLOCK_UPDATES);
        return clocks != null ? clocks : Map.of();
    }
}
