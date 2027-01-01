/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.hurt;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.move.PlayerFalls;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.event.DamageEvent;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// LivingEntity.hurtServer
public final class PlayerHurts implements ScenePart {

    private static final SoundEvent DEATH = Sounds.named("entity.player.death");
    private static final Set<String> FALLS = Set.of("fall", "stalagmite");

    private final SceneContext context;
    private final RecordedWorld world;
    private final PlayerFalls falls;
    private final ActionPackets packets;
    private final List<DamageType> hurts = new ArrayList<>();
    private boolean died;
    private boolean saved;

    public PlayerHurts(SceneContext context, RecordedWorld world, PlayerFalls falls, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.falls = falls;
        this.packets = packets;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Clientbound.DAMAGE_EVENT)
                || packet.type().equals(Play.Clientbound.ENTITY_EVENT)) {
            onPacket(context.decode(packet, world));
        }
    }

    // a death or a totem comes after the damage
    @Override
    public void update() {
        for (DamageType type : hurts) {
            if (FALLS.contains(type.identifier().path())) {
                world.playerPosition().ifPresent(falls::hurt);
            }
        }
        if (died) {
            packets.atPlayer(DEATH, 1.0F, 1.0F);
        } else if (!saved) {
            hurts.forEach(type -> packets.atPlayer(HurtSound.of(type, world.data()), 1.0F, 1.0F));
        }
        hurts.clear();
        died = false;
        saved = false;
    }

    private void onPacket(Packet packet) {
        int player = world.player().id();
        if (packet instanceof DamageEvent damage && damage.entityId() == player && damage.sourceType() != null) {
            hurts.add(damage.sourceType());
        } else if (packet instanceof EntityEvent event && event.entityId() == player) {
            died |= EntityEvent.Type.DEATH.equals(event.event());
            saved |= EntityEvent.Type.PROTECTED_FROM_DEATH.equals(event.event());
        }
    }
}
