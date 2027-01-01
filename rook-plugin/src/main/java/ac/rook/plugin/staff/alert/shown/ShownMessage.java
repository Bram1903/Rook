/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.shown;

import ac.rook.core.alert.AlertKind;
import net.kyori.adventure.text.Component;

import java.util.UUID;
import java.util.function.Supplier;

// what a plugin shows in a feed, made only where someone sees it
public record ShownMessage(AlertKind kind, UUID player, Supplier<Component> chat, Supplier<String> console) {}
