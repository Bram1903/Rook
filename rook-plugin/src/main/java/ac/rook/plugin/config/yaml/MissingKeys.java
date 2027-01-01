/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

final class MissingKeys {

    private final YamlText shipped;
    private final YamlText file;
    private final Set<String> customSections;
    private final Set<String> optional;

    @Getter(AccessLevel.PACKAGE)
    private final List<String> added = new ArrayList<>();

    private final NavigableMap<Integer, List<String>> insertions = new TreeMap<>();

    private MissingKeys(ShippedFile shipped, String text) {
        this.shipped = YamlText.of(shipped.text());
        this.file = YamlText.of(text);
        this.customSections = shipped.customSections();
        this.optional = shipped.optional();
    }

    static MissingKeys of(ShippedFile shipped, String text) {
        MissingKeys missing = new MissingKeys(shipped, text);
        missing.compare(missing.shipped.root(), missing.file.root(), "");
        return missing;
    }

    String completed() {
        List<String> lines = new ArrayList<>(file.lines());
        insertions.descendingMap().forEach(lines::addAll);
        return String.join("\n", lines);
    }

    private void compare(YamlText.Section from, YamlText.Section into, String path) {
        YamlText.Entry previous = null;
        for (YamlText.Entry entry : from.entries()) {
            YamlText.Entry present = into.entry(entry.key());
            if (present == null && optional.contains(path + entry.key())) {
                continue;
            }
            if (present == null) {
                add(entry, into.indent() - from.indent(), previous, into);
                added.add(path + entry.key());
                continue;
            }
            previous = present;
            if (!customSections.contains(path + entry.key()) && entry.section() != null && present.section() != null) {
                compare(entry.section(), present.section(), path + entry.key() + ".");
            }
        }
    }

    private void add(YamlText.Entry entry, int indent, YamlText.@Nullable Entry previous, YamlText.Section into) {
        List<String> block = new ArrayList<>();
        boolean ahead = previous == null && !into.entries().isEmpty();
        if (!ahead && shipped.blankAbove(entry)) {
            block.add("");
        }
        shipped.block(entry).forEach(line -> block.add(indented(line, indent)));
        if (ahead && shipped.blankBelow(entry)) {
            block.add("");
        }
        if (file.lines().getFirst().endsWith("\r")) {
            block.replaceAll(line -> line + "\r");
        }
        int at = previous == null ? into.firstLine() : previous.lastLine() + 1;
        insertions.computeIfAbsent(at, _ -> new ArrayList<>()).addAll(block);
    }

    private static String indented(String line, int indent) {
        if (line.isBlank() || indent == 0) {
            return line;
        }
        return indent > 0 ? " ".repeat(indent) + line : line.substring(-indent);
    }
}
