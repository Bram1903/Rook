/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.ActionSwings;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.LivingEntityFlag;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.KineticWeapon;
import ac.rook.protocol.world.item.component.value.consume.Consumable;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.Set;

public final class HeldUse implements ScenePart {

    private static final String SPYGLASS = "spyglass";

    private final SceneContext context;
    private final RecordedWorld world;
    private final ActionPackets packets;
    private final ActionSwings swings;
    private @Nullable InteractionHand hand;
    private boolean started;
    private boolean spyglass;
    private int ticks;

    public HeldUse(SceneContext context, RecordedWorld world, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.packets = packets;
        this.swings = packets.swings();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            tick();
        } else if (packet.type().equals(Play.Clientbound.SET_ENTITY_DATA)
                || packet.type().equals(Play.Clientbound.ENTITY_EVENT)
                || packet.type().equals(Play.Serverbound.PLAYER_ACTION)) {
            onPacket(context.decode(packet, world));
        }
    }

    // the slot may come after the flag, as for a bottle that is filled and drunk at once
    @Override
    public void update() {
        if (started && hand != null) {
            start(world.player().inventory().item(hand));
        }
        started = false;
    }

    private void onPacket(Packet packet) {
        int player = world.player().id();
        if (packet instanceof SetEntityData data && data.entityId() == player) {
            Set<LivingEntityFlag> flags = data.entityData(EntityType.PLAYER).get(LivingEntity.LIVING_ENTITY_FLAGS);
            if (flags != null) {
                using(flags);
            }
        } else if (packet instanceof EntityEvent event
                && event.entityId() == player
                && EntityEvent.Type.USE_ITEM_COMPLETE.equals(event.event())) {
            consumable().ifPresent(this::finish);
        } else if (packet instanceof PlayerAction action && PlayerAction.Action.STAB.equals(action.action())) {
            stab(world.player().inventory().mainHand());
        }
    }

    private void stab(ItemStack item) {
        component(item, DataComponentType.PIERCING_WEAPON).ifPresent(weapon -> {
            if (weapon.sound() != null) {
                packets.atPlayer(weapon.sound(), 1.0F, 1.0F);
            }
            swings.attack(item);
        });
    }

    private void using(Set<LivingEntityFlag> flags) {
        boolean uses = flags.contains(LivingEntityFlag.IS_USING);
        if (uses && hand == null) {
            hand = flags.contains(LivingEntityFlag.OFF_HAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            started = true;
            ticks = 0;
        } else if (!uses && hand != null) {
            if (spyglass) {
                packets.atPlayer(Sounds.named("item.spyglass.stop_using"), 1.0F, 1.0F);
            }
            hand = null;
            spyglass = false;
        }
    }

    private void start(ItemStack item) {
        spyglass = item.type().identifier().path().equals(SPYGLASS);
        if (spyglass) {
            packets.atPlayer(Sounds.named("item.spyglass.use"), 1.0F, 1.0F);
        }
        component(item, DataComponentType.KINETIC_WEAPON)
                .map(KineticWeapon::sound)
                .ifPresent(sound -> packets.atPlayer(sound, 1.0F, 1.0F));
        new HornSound(world, packets).play(item);
    }

    private void tick() {
        ticks++;
        consumable().filter(food -> new ConsumeSound(food).playsAfter(ticks)).ifPresent(this::consume);
    }

    private void finish(Consumable food) {
        consume(food);
        // FoodProperties.onConsume, which leaves the player out from 26.4
        if (hand != null
                && world.player().inventory().item(hand).get(DataComponentType.FOOD) != null
                && context.recording().releases().server().isAtLeast(Release.V26_4)) {
            new ConsumeSound(food).playFinished(packets);
        }
    }

    private void consume(Consumable food) {
        new ConsumeSound(food).play(packets);
    }

    private Optional<Consumable> consumable() {
        return hand != null
                ? component(world.player().inventory().item(hand), DataComponentType.CONSUMABLE)
                : Optional.empty();
    }

    private static <T> Optional<T> component(ItemStack item, DataComponentType<T> type) {
        return Optional.ofNullable(item.get(type));
    }
}
