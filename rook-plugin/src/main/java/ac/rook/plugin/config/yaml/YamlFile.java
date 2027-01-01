/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import ac.rook.core.config.section.ConfigSection;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.Set;
import java.util.function.Consumer;

public final class YamlFile {

    private final String name;
    private final YamlConfiguration yaml;
    private final Consumer<String> problems;
    private final Set<String> reported = new HashSet<>();
    private final KnownKeys read = new KnownKeys();

    @Getter
    private final SequencedMap<String, Setting> settings = new LinkedHashMap<>();

    YamlFile(String name, YamlConfiguration yaml, Consumer<String> problems) {
        this.name = name;
        this.yaml = yaml;
        this.problems = problems;

        read.value(ShippedFile.VERSION);
    }

    public ConfigSection root() {
        return new YamlSection(this, "");
    }

    public void reportUnknown() {
        for (String key : read.unread(yaml)) {
            String closest = read.closest(key);
            if (read.hasSection(key)) {
                reportNoSection(key);
            } else if (closest != null) {
                problems.accept("Unknown key " + key + " in " + name + ", did you mean " + closest + "?");
            } else {
                problems.accept("Unknown key " + key + " in " + name);
            }
        }
    }

    // [] is an empty section
    private void reportNoSection(String key) {
        if (!(yaml.get(key) instanceof List<?> list && list.isEmpty())) {
            report(key, "expected a section");
        }
    }

    @Nullable
    Object value(String key) {
        read.value(key);
        return yaml.get(key);
    }

    <T> T readAs(String key, T value) {
        if (has(key)) {
            settings.put(key, new Setting(String.valueOf(value), false));
        }
        return value;
    }

    String readSecret(String key, String value) {
        settings.put(key, new Setting(value, true));
        return value;
    }

    List<String> namesIn(String section) {
        read.section(section);
        ConfigurationSection names = yaml.getConfigurationSection(section);
        return names == null ? List.of() : List.copyOf(names.getKeys(false));
    }

    boolean has(String key) {
        return yaml.contains(key, true);
    }

    // every value anywhere in a section, for one with keys of the admin's choice
    List<String> valuesIn(String section) {
        read.section(section);
        return yaml.getKeys(true).stream()
                .filter(key -> key.startsWith(section + ".") && !yaml.isConfigurationSection(key))
                .toList();
    }

    void report(String key, String cause) {
        if (reported.add(key)) {
            problems.accept("Failed to read " + key + " in " + name + ": " + cause);
        }
    }
}
