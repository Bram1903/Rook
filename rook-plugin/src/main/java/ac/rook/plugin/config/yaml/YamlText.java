/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import org.jspecify.annotations.Nullable;
import org.yaml.snakeyaml.DumperOptions.FlowStyle;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

record YamlText(List<String> lines, Section root) {

    private static final int INDENT = 2;

    public record Section(int indent, int firstLine, List<Entry> entries) {

        public @Nullable Entry entry(String key) {
            for (Entry entry : entries) {
                if (entry.key().equals(key)) {
                    return entry;
                }
            }
            return null;
        }
    }

    // section is null for a value, and for a section written on one line
    public record Entry(
            String key, int line, int lastLine, @Nullable Section section) {}

    public static YamlText of(String text) {
        List<String> lines = List.of(text.split("\n", -1));
        Node root = new Yaml().compose(new StringReader(text));
        if (root instanceof MappingNode mapping && mapping.getFlowStyle() != FlowStyle.FLOW) {
            return new YamlText(lines, section(mapping, lines));
        }
        int end = lines.getLast().isBlank() ? lines.size() - 1 : lines.size();
        return new YamlText(lines, new Section(0, end, List.of()));
    }

    List<String> block(Entry entry) {
        return lines.subList(commentStart(lines, entry.line()), entry.lastLine() + 1);
    }

    boolean blankAbove(Entry entry) {
        int above = commentStart(lines, entry.line()) - 1;
        return above >= 0 && lines.get(above).isBlank();
    }

    boolean blankBelow(Entry entry) {
        int below = entry.lastLine() + 1;
        return below < lines.size() && lines.get(below).isBlank();
    }

    private static Section section(MappingNode mapping, List<String> lines) {
        List<Entry> entries = new ArrayList<>();
        for (NodeTuple tuple : mapping.getValue()) {
            if (tuple.getKeyNode() instanceof ScalarNode key) {
                entries.add(entry(key, tuple.getValueNode(), lines));
            }
        }
        Mark first = mapping.getStartMark();
        return new Section(first.getColumn(), commentStart(lines, first.getLine()), entries);
    }

    private static Entry entry(ScalarNode key, Node value, List<String> lines) {
        int line = key.getStartMark().getLine();
        if (value.getStartMark().getLine() < line) { // an alias, whose value is where its anchor is
            return new Entry(key.getValue(), line, line, null);
        }
        Section section = section(key, value, lines);
        int lastLine = Math.max(line, lastLine(value));
        return new Entry(
                key.getValue(),
                line,
                section == null ? lastLine : lastComment(lines, lastLine, section.indent()),
                section);
    }

    private static @Nullable Section section(ScalarNode key, Node value, List<String> lines) {
        return switch (value) {
            case MappingNode mapping when mapping.getFlowStyle() != FlowStyle.FLOW -> section(mapping, lines);
            case ScalarNode scalar
            when scalar.getTag().equals(Tag.NULL) && scalar.getValue().isEmpty() ->
                new Section(
                        key.getStartMark().getColumn() + INDENT,
                        key.getStartMark().getLine() + 1,
                        List.of());
            default -> null;
        };
    }

    private static int lastLine(Node node) {
        return switch (node) {
            case MappingNode mapping
            when mapping.getFlowStyle() != FlowStyle.FLOW ->
                lastLine(mapping.getValue().getLast().getValueNode());
            case SequenceNode sequence
            when sequence.getFlowStyle() != FlowStyle.FLOW ->
                lastLine(sequence.getValue().getLast());
            default -> {
                Mark end = node.getEndMark();
                boolean endsAbove = end.getColumn() == 0
                        && end.getLine() > node.getStartMark().getLine();
                yield endsAbove ? end.getLine() - 1 : end.getLine();
            }
        };
    }

    private static int lastComment(List<String> lines, int lastLine, int indent) {
        int last = lastLine;
        for (int line = lastLine + 1; line < lines.size(); line++) {
            String text = lines.get(line).stripLeading();
            if (text.startsWith("#") && lines.get(line).length() - text.length() >= indent) {
                last = line;
            } else if (!text.isEmpty()) {
                break;
            }
        }
        return last;
    }

    private static int commentStart(List<String> lines, int keyLine) {
        int start = keyLine;
        while (start > 0 && lines.get(start - 1).stripLeading().startsWith("#")) {
            start--;
        }
        return start;
    }
}
