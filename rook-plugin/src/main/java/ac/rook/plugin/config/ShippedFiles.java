/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config;

import ac.rook.plugin.config.yaml.ShippedFile;

import java.io.IOException;

final class ShippedFiles {

    private ShippedFiles() {}

    static ShippedFile read(String name) throws IOException {
        ShippedFile shipped = ShippedFile.read(name);
        return switch (name) {
            case "checks.yml" ->
                shipped.customSections("commands", "presets", "checks")
                        .optional("presets", "checks")
                        .presetSections("checks");
            case "webhooks.yml" -> shipped.customSections("webhooks");
            case "mods.yml" -> shipped.customSections("mods").optional("mods");
            default -> shipped;
        };
    }
}
