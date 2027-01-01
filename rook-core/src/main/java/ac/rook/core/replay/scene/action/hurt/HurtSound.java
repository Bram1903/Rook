/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.hurt;

import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.Map;

// DamageEffects
final class HurtSound {

    private static final String EFFECTS = "effects";
    private static final SoundEvent HURT = sound("hurt");
    private static final Map<String, SoundEvent> BY_EFFECTS = Map.of(
            "drowning", sound("hurt_drown"),
            "burning", sound("hurt_on_fire"),
            "poking", sound("hurt_sweet_berry_bush"),
            "freezing", sound("hurt_freeze"));

    private HurtSound() {}

    static SoundEvent of(DamageType type, GameData data) {
        return data.registry(Registries.DAMAGE_TYPE).data(type) instanceof CompoundTag compound
                        && compound.get(EFFECTS) instanceof StringTag effects
                ? BY_EFFECTS.getOrDefault(effects.value(), HURT)
                : HURT;
    }

    private static SoundEvent sound(String name) {
        return Sounds.named("entity.player." + name);
    }
}
