/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import ac.rook.core.config.section.ConfigSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class YamlSection implements ConfigSection {

    private final YamlFile file;
    private final String path;

    YamlSection(YamlFile file, String path) {
        this.file = file;
        this.path = path;
    }

    @Override
    public boolean bool(String key, boolean fallback) {
        return file.value(path + key) instanceof Boolean value
                ? read(key, value)
                : wrong(key, "true or false", fallback);
    }

    @Override
    public int number(String key, int fallback) {
        if (file.value(path + key) instanceof Integer value && value >= 0) {
            return read(key, value);
        }
        return wrong(key, "a whole number of 0 or more", fallback);
    }

    @Override
    public double decimal(String key, double fallback) {
        return file.value(path + key) instanceof Number value
                ? read(key, value.doubleValue())
                : wrong(key, "a number", fallback);
    }

    @Override
    public String text(String key, String fallback) {
        return file.value(path + key) instanceof String value ? read(key, value) : wrong(key, "text", fallback);
    }

    @Override
    public String secret(String key) {
        if (file.value(path + key) instanceof String value) {
            return file.readSecret(path + key, value);
        }
        if (has(key)) {
            report(key, "expected text");
        }
        return "";
    }

    @Override
    public List<String> list(String key, String listing, List<String> fallback) {
        if (!(file.value(path + key) instanceof List<?> entries)) {
            return wrong(key, "a list of " + listing, fallback);
        }
        List<String> list = new ArrayList<>(entries.size());
        for (Object entry : entries) {
            list.add(String.valueOf(entry));
        }
        return read(key, list);
    }

    @Override
    public Map<String, String> texts() {
        Map<String, String> texts = new HashMap<>();
        for (String key : file.valuesIn(path.substring(0, path.length() - 1))) {
            if (file.value(key) instanceof String text) {
                texts.put(key.substring(path.length()), file.readAs(key, text));
            } else {
                file.report(key, "expected text");
            }
        }
        return texts;
    }

    @Override
    public List<String> names() {
        return file.namesIn(path.substring(0, path.length() - 1));
    }

    @Override
    public ConfigSection section(String key) {
        return new YamlSection(file, path + key + ".");
    }

    @Override
    public boolean has(String key) {
        return file.has(path + key);
    }

    @Override
    public void report(String key, String cause) {
        file.report(path + key, cause);
    }

    private <T> T read(String key, T value) {
        return file.readAs(path + key, value);
    }

    private <T> T wrong(String key, String expected, T fallback) {
        if (has(key)) {
            report(key, "expected " + expected);
        }
        return read(key, fallback);
    }
}
