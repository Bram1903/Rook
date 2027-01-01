/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.metrics;

import java.util.List;
import java.util.Locale;

enum ClientBrand {
    VANILLA("Vanilla", "vanilla"),
    FABRIC("Fabric", "fabric"),
    QUILT("Quilt", "quilt"),
    NEOFORGE("NeoForge", "neoforge"),
    FORGE("Forge", "forge", "fml"),
    LUNAR("Lunar Client", "lunarclient"),
    FEATHER("Feather", "feather"),
    LABYMOD("LabyMod", "labymod"),
    NORISK("NoRisk Client", "nrc"),
    ONECLIENT("OneClient", "oneclient"),
    GEYSER("Geyser", "geyser"),
    OTHER("Other");

    private final String title;
    private final List<String> starts;

    ClientBrand(String title, String... starts) {
        this.title = title;
        this.starts = List.of(starts);
    }

    // a client can send any text, so only a brand of this list is named
    static ClientBrand of(String brand) {
        String lower = brand.toLowerCase(Locale.ROOT);
        for (ClientBrand known : values()) {
            if (known.starts.stream().anyMatch(lower::startsWith)) {
                return known;
            }
        }
        return OTHER;
    }

    String title() {
        return title;
    }
}
