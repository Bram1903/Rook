package ac.rook.generator.writer.file;

import ac.rook.protocol.data.run.RunKind;

import java.util.ArrayList;
import java.util.List;

record Run(RunKind kind, int length, int first) {
    private static final int KIND_BITS = 2;

    static List<Run> of(List<Integer> values) {
        List<Run> runs = new ArrayList<>();
        int start = 0;
        while (start < values.size()) {
            Run run = longest(values.subList(start, values.size()));
            runs.add(run);
            start += run.length;
        }
        return runs;
    }

    void write(ByteWriter writer) {
        writer.writeVarInt(length << KIND_BITS | kind.code());
        if (kind != RunKind.NO_VALUE) {
            writer.writeVarInt(first);
        }
    }

    private static Run longest(List<Integer> values) {
        int first = values.getFirst();
        int same = length(values, 0);
        if (first == -1) {
            return new Run(RunKind.NO_VALUE, same, first);
        }
        int rising = length(values, 1);
        return same > rising ? new Run(RunKind.SAME, same, first) : new Run(RunKind.RISING, rising, first);
    }

    private static int length(List<Integer> values, int step) {
        int length = 1;
        while (length < values.size() && values.get(length) == values.getFirst() + step * length) {
            length++;
        }
        return length;
    }
}
