/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import ac.rook.core.RookLogger;
import ac.rook.core.check.config.CheckConfigReader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.Nullable;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.parser.ParserException;
import org.yaml.snakeyaml.scanner.ScannerException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class YamlLoader {

    private final Path folder;
    private final Consumer<String> problems;

    public YamlLoader(Path folder, Consumer<String> problems) {
        this.folder = folder;
        this.problems = problems;
    }

    public YamlFile load(ShippedFile shipped) throws IOException {
        String name = shipped.name();
        Path path = folder.resolve(name);
        if (Files.notExists(path)) {
            Files.createDirectories(folder);
            Files.writeString(path, shipped.text());
        }
        String text = Files.readString(path);
        YamlConfiguration yaml = completed(path, shipped, parse(shipped, text), MissingKeys.of(shipped, text));
        numberLists(yaml);
        return new YamlFile(name, yaml, problems);
    }

    private YamlConfiguration completed(Path path, ShippedFile shipped, YamlConfiguration yaml, MissingKeys missing) {
        if (missing.added().isEmpty()) {
            return yaml;
        }
        String name = shipped.name();
        String keys = String.join(", ", missing.added());
        try {
            YamlConfiguration completed = parse(shipped, missing.completed());
            if (!keepsValues(completed, yaml, missing.added())) {
                throw new IOException("the formatting of the file is not supported");
            }
            Files.writeString(path, missing.completed());
            RookLogger.LOG.info("Added {} to {}", keys, name);
            return completed;
        } catch (IOException failure) {
            problems.accept("Failed to add " + keys + " to " + name + ": " + failure.getMessage());
            return yaml;
        }
    }

    private static boolean keepsValues(YamlConfiguration completed, YamlConfiguration before, List<String> added) {
        return added.stream().allMatch(completed::contains)
                && before.getValues(true).entrySet().stream()
                        .filter(entry -> !before.isConfigurationSection(entry.getKey()))
                        .allMatch(entry -> Objects.equals(completed.get(entry.getKey()), entry.getValue()));
    }

    private static YamlConfiguration parse(ShippedFile shipped, String text) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
            Object written = new Yaml(new SafeConstructor(new LoaderOptions())).load(text);
            keepNamesWithADot(yaml, written);
            shipped.presetSections().forEach(section -> presetsToSections(yaml, written, section));
        } catch (InvalidConfigurationException invalid) {
            throw new IOException(shipped.name() + ": " + cause(invalid));
        }
        return yaml;
    }

    // where attack.raycast is above attack, the configuration drops it for that one
    private static void keepNamesWithADot(ConfigurationSection read, @Nullable Object written) {
        if (!(written instanceof Map<?, ?> entries)) {
            return;
        }
        for (Map.Entry<?, ?> entry : entries.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (!read.contains(key)) {
                read.set(key, entry.getValue() instanceof Map<?, ?> ? read.createSection(key) : entry.getValue());
            }
            ConfigurationSection section = read.getConfigurationSection(key);
            if (section != null) {
                keepNamesWithADot(section, entry.getValue());
            }
        }
    }

    private static void presetsToSections(YamlConfiguration yaml, @Nullable Object written, String section) {
        if (!(written instanceof Map<?, ?> file) || !(file.get(section) instanceof Map<?, ?> entries)) {
            return;
        }
        entries.forEach((name, value) -> {
            if (value instanceof String || value instanceof Boolean) {
                String text = Boolean.FALSE.equals(value) ? "off" : value.toString(); // off is false in YAML
                yaml.set(section + "." + name + "." + CheckConfigReader.PRESET, text);
            }
        });
    }

    // names the line, since the parser's own message quotes it and a line may have a secret
    private static String cause(InvalidConfigurationException invalid) {
        return switch (invalid.getCause()) {
            case ScannerException syntax -> line(syntax) + ": " + syntax.getProblem();
            case ParserException syntax -> line(syntax) + ": " + syntax.getProblem();
            case MarkedYAMLException marked -> line(marked) + " is invalid";
            case null, default -> "invalid YAML";
        };
    }

    private static String line(MarkedYAMLException marked) {
        return "line " + (marked.getProblemMark().getLine() + 1);
    }

    private static void numberLists(YamlConfiguration yaml) {
        for (String key : yaml.getKeys(true)) {
            if (yaml.get(key) instanceof List<?> list
                    && !list.isEmpty()
                    && list.stream().allMatch(Map.class::isInstance)) {
                Map<String, Object> numbered = new LinkedHashMap<>();
                list.forEach(section -> numbered.put(Integer.toString(numbered.size() + 1), section));
                yaml.createSection(key, numbered);
            }
        }
    }
}
