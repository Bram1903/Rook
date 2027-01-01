/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.section;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.stream.IntStream;

public final class WritingSection implements ConfigSection {

    @Getter
    private final SequencedMap<String, String> written;

    private final String path;

    public WritingSection() {
        this(new LinkedHashMap<>(), "");
    }

    private WritingSection(SequencedMap<String, String> written, String path) {
        this.written = written;
        this.path = path;
    }

    @Override
    public boolean bool(String key, boolean fallback) {
        write(key, Boolean.toString(fallback));
        return fallback;
    }

    @Override
    public int number(String key, int fallback) {
        write(key, Integer.toString(fallback));
        return fallback;
    }

    @Override
    public double decimal(String key, double fallback) {
        write(key, Double.toString(fallback));
        return fallback;
    }

    @Override
    public String text(String key, String fallback) {
        write(key, fallback);
        return fallback;
    }

    @Override
    public List<String> list(String key, String listing, List<String> fallback) {
        write(key, String.join(", ", fallback));
        return fallback;
    }

    @Override
    public Map<String, String> texts() {
        return Map.of();
    }

    @Override
    public ConfigSection section(String key) {
        return new WritingSection(written, path + key + ".");
    }

    @Override
    public List<ConfigSection> sections(String key, int count) {
        if (count == 1) {
            return List.of(section(key));
        }
        return IntStream.rangeClosed(1, count)
                .mapToObj(number -> section(key + "." + number))
                .toList();
    }

    @Override
    public boolean has(String key) {
        return false;
    }

    @Override
    public void report(String key, String cause) {}

    private void write(String key, String value) {
        written.put(path + key, value);
    }
}
