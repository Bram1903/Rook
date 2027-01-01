/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.ActionSwings;
import ac.rook.core.replay.scene.action.PlayerActions;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.sound.SoundSource;
import org.jspecify.annotations.Nullable;

import java.util.Set;

// what an entity sends to everybody but the player who used it
public final class UsedEntities implements ScenePart {

    private static final Set<EntityType> ITEM_FRAMES = Set.of(EntityType.ITEM_FRAME, EntityType.GLOW_ITEM_FRAME);

    private final SceneContext context;
    private final RecordedWorld world;
    private final ActionPackets packets;
    private final ActionSwings swings;
    private @Nullable RecordedEntity used;
    private String item = "";
    private int waited;

    public UsedEntities(SceneContext context, RecordedWorld world, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.packets = packets;
        this.swings = packets.swings();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            if (++waited > PlayerActions.MAX_WAIT_TICKS) {
                used = null;
            }
        } else if (packet.type().equals(Play.Serverbound.INTERACT)
                || packet.type().equals(Play.Clientbound.SET_EQUIPMENT)
                || packet.type().equals(Play.Clientbound.SET_ENTITY_DATA)) {
            onPacket(context.decode(packet, world));
        }
    }

    @Override
    public void update() {
        if (used != null
                && EntityType.COW.equals(used.type())
                && item.equals("bucket")
                && heldItem().equals("milk_bucket")) {
            packets.byPlayer(SoundSource.PLAYERS, Sounds.named("entity.cow.milk"));
            finish();
        }
    }

    private void onPacket(Packet packet) {
        switch (packet) {
            case Interact interact when !Interact.Action.ATTACK.equals(interact.action()) -> use(interact.entityId());
            case SetEquipment equipment when isUsed(equipment.entityId()) -> equipped();
            case SetEntityData data when isUsed(data.entityId()) && isUsed(ITEM_FRAMES) -> finish();
            default -> {}
        }
    }

    private void use(int entityId) {
        boolean again = isUsed(entityId) && waited == 0;
        used = world.entity(entityId).orElse(null);
        item = heldItem();
        waited = 0;
        if (!again && used != null && EntityType.CREEPER.equals(used.type())) {
            light(used);
        }
    }

    private void equipped() {
        if (used != null && EntityType.ALLAY.equals(used.type())) {
            packets.onEntity(used.id(), SoundSource.NEUTRAL, Sounds.named("entity.allay.item_given"), 2.0F);
        }
        finish();
    }

    private void finish() {
        swing();
        used = null;
    }

    private boolean isUsed(int entityId) {
        return used != null && used.id() == entityId;
    }

    private boolean isUsed(Set<EntityType> types) {
        return used != null && types.contains(used.type());
    }

    // Creeper.mobInteract
    private void light(RecordedEntity creeper) {
        String sound = switch (item) {
            case "flint_and_steel" -> "item.flintandsteel.use";
            case "fire_charge" -> "item.firecharge.use";
            default -> null;
        };
        if (sound != null) {
            packets.at(
                    creeper.position().vector(),
                    SoundSource.HOSTILE,
                    Sounds.named(sound),
                    1.0F,
                    Sounds.between(0.8F, 1.2F));
            swing();
        }
    }

    private void swing() {
        swings.use(InteractionHand.MAIN_HAND, world.player().inventory().mainHand());
    }

    private String heldItem() {
        return world.player().inventory().mainHand().type().identifier().path();
    }
}
