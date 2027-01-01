/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.core.replay.scene.action.block.BlockSoundGroup;
import ac.rook.core.replay.scene.action.block.BlockSounds;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.sound.SoundEvent;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// by block, since every state of one has the same sounds
final class ServerBlockSounds implements BlockSounds {

    private final Map<BlockType, Optional<BlockSoundGroup>> byBlock = new ConcurrentHashMap<>();

    @Override
    public Optional<BlockSoundGroup> of(BlockState block) {
        return byBlock.computeIfAbsent(block.type(), ServerBlockSounds::find);
    }

    // empty where the server does not have the block of a newer client
    private static Optional<BlockSoundGroup> find(BlockType block) {
        try {
            return group(Bukkit.createBlockData(block.identifier().toString()).getSoundGroup());
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    private static Optional<BlockSoundGroup> group(SoundGroup sounds) {
        return Optional.of(new BlockSoundGroup(
                event(sounds.getStepSound()),
                event(sounds.getFallSound()),
                event(sounds.getPlaceSound()),
                sounds.getVolume(),
                sounds.getPitch()));
    }

    private static SoundEvent event(Sound sound) {
        NamespacedKey name = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.SOUND_EVENT)
                .getKeyOrThrow(sound);
        return SoundEvent.of(new Identifier(name.getNamespace(), name.getKey()));
    }
}
