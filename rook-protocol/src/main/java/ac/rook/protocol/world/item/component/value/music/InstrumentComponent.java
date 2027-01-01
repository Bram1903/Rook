/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.music;

import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.instrument.Instrument;
import ac.rook.protocol.world.item.instrument.InstrumentDefinition;

public record InstrumentComponent(Holder<Instrument, InstrumentDefinition> instrument) {}
