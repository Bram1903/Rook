/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ca.spottedleaf.moonrise.patches.chunk_system.level.ChunkSystemServerLevel;
import ca.spottedleaf.moonrise.patches.chunk_system.player.ChunkSystemServerPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Set;

// CraftPlayer.refreshPlayer, on the player's thread
final class ServerWorld {

    private static final byte KEEP_NOTHING = 0;

    private final Plugin plugin;

    public ServerWorld(Plugin plugin) {
        this.plugin = plugin;
    }

    public void send(Player player) {
        ServerPlayer handle = ((CraftPlayer) player).getHandle();
        releaseKeys(handle);
        respawn(handle);
        sendLevel(handle);
        sendOwnState(handle);
        ((CraftPlayer) player).sendHealthUpdate();
        sendChunks(player, handle);
        sendCamera(player);
    }

    // LocalPlayer.lastSentInput starts empty after a respawn that keeps nothing, and the client sends only what changes
    private static void releaseKeys(ServerPlayer handle) {
        handle.setLastClientInput(Input.EMPTY);
        handle.setShiftKeyDown(false);
        handle.setSprinting(false);
    }

    private static void respawn(ServerPlayer handle) {
        ServerGamePacketListenerImpl connection = handle.connection;
        connection.send(new ClientboundRespawnPacket(handle.createCommonSpawnInfo(handle.level()), KEEP_NOTHING));
        connection.internalTeleport(
                new PositionMoveRotation(handle.position(), Vec3.ZERO, handle.getYRot(), handle.getXRot()), Set.of());
    }

    private static void sendLevel(ServerPlayer handle) {
        ServerLevel level = handle.level();
        PlayerList players = level.getServer().getPlayerList();
        players.sendPlayerPermissionLevel(handle, false);
        players.sendLevelInfo(handle, level);
        players.sendAllPlayerInfo(handle);
        players.sendActivePlayerEffects(handle);
        handle.connection.send(new ClientboundPlayerInfoUpdatePacket(
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_GAME_MODE, handle));
    }

    private static void sendOwnState(ServerPlayer handle) {
        ServerGamePacketListenerImpl connection = handle.connection;
        handle.onUpdateAbilities();
        connection.send(new ClientboundSetExperiencePacket(
                handle.experienceProgress, handle.totalExperience, handle.experienceLevel));
        connection.send(new ClientboundUpdateAttributesPacket(
                handle.getId(), handle.getAttributes().getSyncableAttributes()));
        List<SynchedEntityData.DataValue<?>> data = handle.getEntityData().getNonDefaultValues();
        if (data != null) {
            connection.send(new ClientboundSetEntityDataPacket(handle.getId(), data));
        }
    }

    // the entity tracker removes the player once a tick from entities in chunks that were not sent. So the chunks start
    // in the next tick, and every entity comes after its chunk
    private void sendChunks(Player player, ServerPlayer handle) {
        ((ChunkSystemServerLevel) handle.level())
                .moonrise$getPlayerChunkLoader()
                .removePlayer(handle);
        player.getScheduler().runDelayed(plugin, _ -> addToChunkLoader(((CraftPlayer) player).getHandle()), null, 1);
    }

    // the client cannot look through an entity it does not have yet
    private void sendCamera(Player player) {
        if (player.getSpectatorTarget() == null) {
            return;
        }
        player.getScheduler()
                .runAtFixedRate(
                        plugin,
                        task -> {
                            Entity target = player.getSpectatorTarget();
                            if (target == null) {
                                task.cancel();
                            } else if (target.getTrackedBy().contains(player)) {
                                ServerPlayer handle = ((CraftPlayer) player).getHandle();
                                handle.connection.send(new ClientboundSetCameraPacket(handle.getCamera()));
                                task.cancel();
                            }
                        },
                        null,
                        1,
                        1);
    }

    // a teleport to another world in between has added them there already
    private static void addToChunkLoader(ServerPlayer handle) {
        if (((ChunkSystemServerPlayer) handle).moonrise$getChunkLoader() == null) {
            ((ChunkSystemServerLevel) handle.level())
                    .moonrise$getPlayerChunkLoader()
                    .addPlayer(handle);
        }
    }
}
