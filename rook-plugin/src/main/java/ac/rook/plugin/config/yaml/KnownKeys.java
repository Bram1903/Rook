/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import org.bukkit.configuration.ConfigurationSection;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

// every key Rook reads from a file. A file can have no other
final class KnownKeys {

    private final Set<String> values = new HashSet<>();
    private final Set<String> sections = new HashSet<>();

    void value(String key) {
        values.add(key);
        for (int dot = key.lastIndexOf('.'); dot > 0; dot = key.lastIndexOf('.', dot - 1)) {
            section(key.substring(0, dot));
        }
    }

    void section(String key) {
        sections.add(key);
    }

    boolean hasSection(String key) {
        return sections.contains(key);
    }

    // a section with no key Rook reads is listed as one key
    List<String> unread(ConfigurationSection file) {
        List<String> unread = new ArrayList<>();
        collect(file, "", unread);
        return unread;
    }

    @Nullable
    String closest(String unknown) {
        String parent = unknown.substring(0, unknown.lastIndexOf('.') + 1);
        String word = unknown.substring(parent.length());
        return Stream.concat(values.stream(), sections.stream())
                .filter(key -> key.startsWith(parent) && key.indexOf('.', parent.length()) < 0)
                .distinct()
                .map(key -> new Candidate(key, levenshtein(word, key.substring(parent.length()))))
                .filter(candidate -> candidate.distance() <= Math.max(1, word.length() / 3))
                .min(Comparator.comparingInt(Candidate::distance).thenComparing(Candidate::key))
                .map(Candidate::key)
                .orElse(null);
    }

    private void collect(ConfigurationSection section, String path, List<String> unread) {
        for (String name : section.getKeys(false)) {
            String key = path + name;
            if (values.contains(key)) {
                continue;
            }
            ConfigurationSection child = section.getConfigurationSection(name);
            if (child != null && sections.contains(key)) {
                collect(child, key + ".", unread);
            } else {
                unread.add(key);
            }
        }
    }

    private static int levenshtein(String from, String to) {
        int[] above = IntStream.rangeClosed(0, to.length()).toArray();
        for (int row = 1; row <= from.length(); row++) {
            int[] distances = new int[to.length() + 1];
            distances[0] = row;
            for (int column = 1; column <= to.length(); column++) {
                int replaced = above[column - 1] + (from.charAt(row - 1) == to.charAt(column - 1) ? 0 : 1);
                distances[column] = Math.min(replaced, Math.min(above[column], distances[column - 1]) + 1);
            }
            above = distances;
        }
        return above[to.length()];
    }

    private record Candidate(String key, int distance) {}
}
