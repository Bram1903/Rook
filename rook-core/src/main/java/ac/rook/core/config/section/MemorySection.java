/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.section;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MemorySection implements ConfigSection {

    private final Map<String, String> entries;
    private final String path;

    public MemorySection(Map<String, String> entries) {
        this(entries, "");
    }

    private MemorySection(Map<String, String> entries, String path) {
        this.entries = entries;
        this.path = path;
    }

    @Override
    public boolean bool(String key, boolean fallback) {
        return switch (value(key)) {
            case "true" -> true;
            case "false" -> false;
            case null, default -> fallback;
        };
    }

    @Override
    public int number(String key, int fallback) {
        String value = value(key);
        if (value == null) {
            return fallback;
        }
        try {
            int number = Integer.parseInt(value);
            return number >= 0 ? number : fallback;
        } catch (NumberFormatException notANumber) {
            return fallback;
        }
    }

    @Override
    public double decimal(String key, double fallback) {
        String value = value(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException notANumber) {
            return fallback;
        }
    }

    @Override
    public String text(String key, String fallback) {
        String value = value(key);
        return value != null ? value : fallback;
    }

    @Override
    public List<String> list(String key, String listing, List<String> fallback) {
        String value = value(key);
        if (value == null) {
            return fallback;
        }
        List<String> list = new ArrayList<>();
        for (String entry : value.split(",")) {
            list.add(entry.strip());
        }
        return list;
    }

    @Override
    public Map<String, String> texts() {
        Map<String, String> texts = new HashMap<>();
        entries.forEach((key, value) -> {
            if (key.startsWith(path)) {
                texts.put(key.substring(path.length()), value);
            }
        });
        return texts;
    }

    @Override
    public List<String> names() {
        return entries.keySet().stream()
                .filter(key -> key.startsWith(path))
                .map(key -> key.substring(path.length()).split("\\.", 2)[0])
                .distinct()
                .toList();
    }

    @Override
    public ConfigSection section(String key) {
        return new MemorySection(entries, path + key + ".");
    }

    @Override
    public boolean has(String key) {
        String section = path + key + ".";
        return entries.containsKey(path + key)
                || entries.keySet().stream().anyMatch(entry -> entry.startsWith(section));
    }

    @Override
    public void report(String key, String cause) {}

    private @Nullable String value(String key) {
        return entries.get(path + key);
    }
}
