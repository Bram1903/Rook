/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.hide;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Priority;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.Player;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

// vanilla draws the health of no other player, and only LivingEntity.isDeadOrDying reads it
public final class HiddenHealth implements ProtocolListeners {

    private static final int MAX_HALF_HEARTS = 20;

    private final Attachment<RookPlayer> players;
    private final ConfigHolder config;
    private final Set<String> hidingPlugins = ConcurrentHashMap.newKeySet();

    public HiddenHealth(Attachment<RookPlayer> players, ConfigHolder config) {
        this.players = players;
        this.config = config;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners
                .priority(Priority.LATEST)
                .listen(players, Play.Clientbound.SET_ENTITY_DATA, (packet, player, _) -> hide(packet, player));
    }

    public void addPlugin(String plugin) {
        hidingPlugins.add(plugin);
    }

    public void removePlugin(String plugin) {
        hidingPlugins.remove(plugin);
    }

    private void hide(SetEntityData packet, RookPlayer player) {
        if (!config.current().hide().playerHealth() || !hidingPlugins.isEmpty()) {
            return;
        }
        int entity = packet.entityId();
        boolean otherPlayer = entity != player.user().entityId()
                && EntityType.PLAYER.equals(player.user().entityType(entity));
        if (!otherPlayer) {
            return;
        }
        EntityData data = packet.entityData(EntityType.PLAYER);
        if (data.getFloatOr(LivingEntity.HEALTH, 0.0F) > 0.0F) {
            data.set(LivingEntity.HEALTH, (float) ThreadLocalRandom.current().nextInt(1, MAX_HALF_HEARTS + 1));
        }
        if (data.has(Player.ABSORPTION)) {
            data.set(Player.ABSORPTION, 0.0F);
        }
    }
}
