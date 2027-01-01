/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.group.content.AdventureComponents;
import ac.rook.protocol.world.item.component.group.content.BookComponents;
import ac.rook.protocol.world.item.component.group.content.ContainerComponents;
import ac.rook.protocol.world.item.component.group.content.FireworkComponents;
import ac.rook.protocol.world.item.component.group.content.FuelComponents;
import ac.rook.protocol.world.item.component.group.content.MapComponents;
import ac.rook.protocol.world.item.component.group.content.PlacedComponents;
import ac.rook.protocol.world.item.component.group.content.ProfileComponents;
import ac.rook.protocol.world.item.component.group.content.StackComponents;
import ac.rook.protocol.world.item.component.group.look.ColorComponents;
import ac.rook.protocol.world.item.component.group.look.FlagComponents;
import ac.rook.protocol.world.item.component.group.look.ModelComponents;
import ac.rook.protocol.world.item.component.group.look.MusicComponents;
import ac.rook.protocol.world.item.component.group.look.NameComponents;
import ac.rook.protocol.world.item.component.group.look.PatternComponents;
import ac.rook.protocol.world.item.component.group.look.TrimComponents;
import ac.rook.protocol.world.item.component.group.mob.MobComponents;
import ac.rook.protocol.world.item.component.group.mob.VariantComponents;
import ac.rook.protocol.world.item.component.group.use.CombatComponents;
import ac.rook.protocol.world.item.component.group.use.ConsumeComponents;
import ac.rook.protocol.world.item.component.group.use.DamageComponents;
import ac.rook.protocol.world.item.component.group.use.EffectComponents;
import ac.rook.protocol.world.item.component.group.use.EnchantmentComponents;
import ac.rook.protocol.world.item.component.group.use.EquipmentComponents;
import ac.rook.protocol.world.item.component.group.use.ToolComponents;
import ac.rook.protocol.world.item.component.group.use.UseComponents;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ComponentCodecs {
    private final List<ComponentCodec<?>> all;
    private final Map<DataComponentType<?>, ComponentCodec<?>> byType = new HashMap<>();
    private final Map<Identifier, ComponentCodec<?>> byIdentifier = new HashMap<>();

    public ComponentCodecs() {
        List<ComponentGroup> groups = List.of(
                new StackComponents(),
                new NameComponents(),
                new FlagComponents(),
                new EnchantmentComponents(),
                new DamageComponents(),
                new ColorComponents(),
                new VariantComponents(),
                new ModelComponents(),
                new UseComponents(),
                new CombatComponents(),
                new MapComponents(),
                new FireworkComponents(),
                new FuelComponents(),
                new MobComponents(),
                new ToolComponents(),
                new AdventureComponents(),
                new PatternComponents(),
                new TrimComponents(),
                new MusicComponents(),
                new EffectComponents(),
                new ConsumeComponents(),
                new EquipmentComponents(),
                new BookComponents(),
                new PlacedComponents(),
                new ProfileComponents(),
                new ContainerComponents());
        List<ComponentCodec<?>> components = new ArrayList<>();
        for (ComponentGroup group : groups) {
            components.addAll(group.components());
        }

        this.all = List.copyOf(components);

        for (ComponentCodec<?> component : all) {
            byType.put(component.type(), component);
            byIdentifier.put(component.type().identifier(), component);
        }
    }

    public <T> @Nullable ComponentCodec<T> of(DataComponentType<T> type) {
        @SuppressWarnings("unchecked")
        ComponentCodec<T> component = (ComponentCodec<T>) byType.get(type);
        return component;
    }

    public @Nullable ComponentCodec<?> of(Identifier identifier) {
        return byIdentifier.get(identifier);
    }
}
