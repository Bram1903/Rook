/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.section;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface ConfigSection {

    boolean bool(String key, boolean fallback);

    int number(String key, int fallback);

    double decimal(String key, double fallback);

    String text(String key, String fallback);

    default String secret(String key) {
        return text(key, "");
    }

    List<String> list(String key, String listing, List<String> fallback);

    Map<String, String> texts();

    default List<String> names() {
        return List.of();
    }

    ConfigSection section(String key);

    default List<ConfigSection> sections(String key, int count) {
        if (!has(key + ".1")) {
            return has(key) ? List.of(section(key)) : List.of();
        }
        List<ConfigSection> sections = new ArrayList<>();
        for (int number = 1; has(key + "." + number); number++) {
            sections.add(section(key + "." + number));
        }
        return sections;
    }

    boolean has(String key);

    void report(String key, String cause);
}
