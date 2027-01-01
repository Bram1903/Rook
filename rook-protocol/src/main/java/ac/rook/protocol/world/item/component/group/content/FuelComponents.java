/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.fuel.BrewingFuel;
import ac.rook.protocol.world.item.component.value.fuel.Compostable;
import ac.rook.protocol.world.item.component.value.fuel.CookingFuel;
import ac.rook.protocol.world.item.component.value.number.ResolvableCodecs;

import java.util.List;

public final class FuelComponents implements ComponentGroup {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.BREWING_FUEL,
                        protocol -> new CompositeCodec<>(
                                numbers(protocol).wholeNumber(),
                                BrewingFuel::uses,
                                numbers(protocol).number(),
                                BrewingFuel::speedMultiplier,
                                BrewingFuel::new),
                        null),
                new ComponentCodec<>(
                        DataComponentType.COOKING_FUEL,
                        protocol -> new CompositeCodec<>(
                                numbers(protocol).wholeNumber(),
                                CookingFuel::burnTime,
                                numbers(protocol).number(),
                                CookingFuel::speedMultiplier,
                                CookingFuel::new),
                        null),
                new ComponentCodec<>(
                        DataComponentType.COMPOSTABLE,
                        protocol -> new MappedCodec<>(
                                numbers(protocol).wholeNumber(), Compostable::new, Compostable::layers),
                        null));
    }

    private ResolvableCodecs numbers(ProtocolIds protocol) {
        return new ResolvableCodecs(identifier.on(protocol));
    }
}
