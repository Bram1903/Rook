/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

// customSections have keys of the admin's choice, so no missing key is added to them. An optional key is not added
// itself, as a file without it is one that wants none. In presetSections an entry may be the name of a preset alone
public record ShippedFile(
        String name, String text, Set<String> customSections, Set<String> optional, Set<String> presetSections) {

    static final String VERSION = "version";

    public static ShippedFile read(String name) throws IOException {
        try (InputStream shipped = ShippedFile.class.getResourceAsStream("/" + name)) {
            if (shipped == null) {
                throw new IOException("Missing " + name + " in the jar");
            }
            String text = new String(shipped.readAllBytes(), StandardCharsets.UTF_8);
            return new ShippedFile(name, text, Set.of(), Set.of(), Set.of());
        }
    }

    public ShippedFile customSections(String... sections) {
        return new ShippedFile(name, text, Set.of(sections), optional, presetSections);
    }

    public ShippedFile optional(String... keys) {
        return new ShippedFile(name, text, customSections, Set.of(keys), presetSections);
    }

    public ShippedFile presetSections(String... sections) {
        return new ShippedFile(name, text, customSections, optional, Set.of(sections));
    }
}
