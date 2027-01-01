/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status.effect;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.status.PacketLookup;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class EffectHistory {

    private final PacketLookup lookup;

    public EffectHistory(PacketLookup lookup) {
        this.lookup = lookup;
    }

    public RecordedEffects at(RecordedWorld world, long nanos) throws IOException {
        RecordedTickRate tickRate = tickRate(world);
        List<ActiveEffect> active = new ArrayList<>();
        for (RecordedPacket packet : packets(world)) {
            if (packet.type().equals(Play.Clientbound.UPDATE_MOB_EFFECT)) {
                UpdateMobEffect effect = lookup.decode(packet, UpdateMobEffect.class, world);
                EffectTime left = left(effect.duration(), packet.nanos(), nanos, tickRate);
                active.add(new ActiveEffect(effect.effect(), effect.amplifier(), left));
            }
        }
        return new RecordedEffects(active, tickRate);
    }

    private List<RecordedPacket> packets(RecordedWorld world) throws IOException {
        Optional<RecordedEntity> player = world.playerEntity();
        return player.isPresent() ? lookup.packets(player.get().packets().places()) : List.of();
    }

    private RecordedTickRate tickRate(RecordedWorld world) throws IOException {
        Optional<RecordedPacket> packet =
                lookup.packet(world.player().packets().get(PacketKey.whole(Play.Clientbound.TICKING_STATE)));
        if (packet.isEmpty()) {
            return new RecordedTickRate(TickRate.TICKS_PER_SECOND, Long.MIN_VALUE, false);
        }
        return new RecordedTickRate(world.player().tickRate(), packet.get().nanos(), true);
    }

    private static EffectTime left(int ticks, long startNanos, long nanos, RecordedTickRate tickRate) {
        if (ticks == UpdateMobEffect.INFINITE_DURATION) {
            return new EffectTime.Endless();
        }
        if (tickRate.sinceNanos() > startNanos) {
            return new EffectTime.Unknown();
        }
        Duration left = tickRate.of(ticks).minusNanos(nanos - startNanos);
        return new EffectTime.Left(left.isNegative() ? Duration.ZERO : left);
    }
}
