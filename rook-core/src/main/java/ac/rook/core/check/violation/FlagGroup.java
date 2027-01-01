/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public record FlagGroup(String name, boolean together, int level, int raised, List<TypeFlags> flags) {

    public FlagGroup {
        flags = List.copyOf(flags);
    }

    public static FlagGroup of(Violation violation) {
        TypeFlags flag = new TypeFlags(violation.check(), 1);
        return new FlagGroup(violation.check().name(), false, violation.level(), violation.raised(), List.of(flag));
    }

    public static FlagGroup named(String name) {
        return new FlagGroup(name, false, 0, 0, List.of());
    }

    public FlagGroup after(FlagGroup before) {
        List<TypeFlags> both = new ArrayList<>(before.flags);
        for (TypeFlags added : flags) {
            add(added, both);
        }
        return new FlagGroup(name, together, level, raised, both);
    }

    private static void add(TypeFlags added, List<TypeFlags> flags) {
        for (int index = 0; index < flags.size(); index++) {
            TypeFlags type = flags.get(index);
            if (type.check() == added.check()) {
                flags.set(index, new TypeFlags(type.check(), type.count() + added.count()));
                return;
            }
        }
        flags.add(added);
    }

    public int count() {
        return flags.stream().mapToInt(TypeFlags::count).sum();
    }

    public boolean ofFamily() {
        return together || flags.size() > 1;
    }

    public String types() {
        return flags.stream()
                .sorted(Comparator.comparingInt(TypeFlags::count).reversed())
                .map(type -> type.check().type() + " ×" + type.count())
                .collect(Collectors.joining(", "));
    }
}
