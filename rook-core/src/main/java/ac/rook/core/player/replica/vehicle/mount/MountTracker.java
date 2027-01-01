/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.player.replica.status.effects.EffectsTracker;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.mount.state.CamelState;
import ac.rook.core.player.replica.vehicle.mount.state.HappyGhastState;
import ac.rook.core.player.replica.vehicle.mount.state.HorseState;
import ac.rook.core.player.replica.vehicle.mount.state.MountState;
import ac.rook.core.player.replica.vehicle.mount.state.NautilusState;
import ac.rook.core.player.replica.vehicle.mount.state.PigState;
import ac.rook.core.player.replica.vehicle.mount.state.StriderState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.RemoveMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import org.jspecify.annotations.Nullable;

public final class MountTracker {

    private final Vehicle vehicle;
    private final Entities entities;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private final GameData data;
    private final Protocol protocol;
    private final boolean saddleInData;

    public MountTracker(RookPlayer player) {
        this.vehicle = player.vehicle();
        this.entities = player.entities();
        this.transactions = player.transactions();
        this.ticks = player.ticks();
        this.data = player.user().data();
        this.protocol = player.user().protocol();
        this.saddleInData = !protocol.isAtLeast(Release.V1_21_5);
    }

    public void addEntity(AddEntity packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        MountState state = entity == null ? null : stateOf(entity.type());
        if (state != null) {
            MountAttributes attributes = new MountAttributes(transactions, data, protocol, entity.type());
            SaddleSlot slot = new SaddleSlot(entity.type(), protocol, transactions);
            MountEquipment equipment = new MountEquipment(slot, transactions);
            entity.mount(new Mount(entity.type(), attributes, state, equipment, transactions));
        }
    }

    public void updateAttributes(UpdateAttributes packet, AfterContext context) {
        Mount mount = mount(packet.entityId(), context);
        if (mount != null) {
            mount.attributes().update(packet);
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        Mount mount = mount(packet.entityId(), context);
        if (mount != null) {
            EntityData data = packet.entityData(mount.type());
            mount.update(data);
            if (saddleInData) {
                mount.equipment().updateSaddle(data);
            }
        }
    }

    public void setEquipment(SetEquipment packet, AfterContext context) {
        Mount mount = mount(packet.entityId(), context);
        if (mount != null) {
            mount.equipment().update(packet);
        }
    }

    public void updateMobEffect(UpdateMobEffect packet, AfterContext context) {
        Mount mount = mount(packet.entityId(), context);
        if (mount != null && mount.effects().tracks(packet.effect())) {
            setAmplifier(mount, packet.effect(), Math.clamp(packet.amplifier(), 0, EffectsTracker.MAX_AMPLIFIER));
        }
    }

    public void removeMobEffect(RemoveMobEffect packet, AfterContext context) {
        Mount mount = mount(packet.entityId(), context);
        if (mount != null && mount.effects().tracks(packet.effect())) {
            setAmplifier(mount, packet.effect(), Effects.ABSENT);
        }
    }

    public void ridingJump() {
        long tick = ticks.count() + 1;
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            Mount mount = ridden == null ? null : ridden.mount();
            if (mount != null) {
                mount.state().ridingJump(tick);
            }
        }
    }

    private @Nullable MountState stateOf(EntityType type) {
        if (HorseState.TYPES.contains(type)) {
            return new HorseState(transactions, protocol);
        } else if (CamelState.TYPES.contains(type)) {
            return new CamelState(transactions, ticks);
        } else if (NautilusState.TYPES.contains(type)) {
            return new NautilusState(transactions, ticks);
        } else if (EntityType.PIG.equals(type)) {
            return new PigState(transactions, ticks, protocol);
        } else if (EntityType.STRIDER.equals(type)) {
            return new StriderState(transactions, ticks, protocol);
        } else if (EntityType.HAPPY_GHAST.equals(type)) {
            return new HappyGhastState(transactions);
        }
        return null;
    }

    private static void setAmplifier(Mount mount, MobEffect effect, int amplifier) {
        mount.effects().amplifiers(effect).set(amplifier);
    }

    private @Nullable Mount mount(int id, AfterContext context) {
        TrackedEntity entity = entities.entity(id, context);
        return entity == null ? null : entity.mount();
    }
}
