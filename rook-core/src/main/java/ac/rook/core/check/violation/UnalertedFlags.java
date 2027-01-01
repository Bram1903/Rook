/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckNames;
import ac.rook.core.check.violation.level.PlayerLevels;
import ac.rook.core.config.RookConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class UnalertedFlags {

    private final CheckNames names;
    private final PlayerLevels levels;
    private final int[] flags;

    UnalertedFlags(CheckNames names, PlayerLevels levels) {
        this.names = names;
        this.levels = levels;
        this.flags = new int[names.count()];
    }

    void add(int index) {
        flags[index]++;
    }

    int level(int index, RookConfig config, long nanos) {
        int level = 0;
        for (int other = 0; other < flags.length; other++) {
            if (together(index, other, config)) {
                level += levels.level(other, config.violations(), nanos);
            }
        }
        return level;
    }

    FlagGroup take(int index, int level, int[] raised, RookConfig config) {
        List<TypeFlags> taken = List.of();
        int raisedTogether = 0;
        boolean asFamily = false;
        for (int other = 0; other < flags.length; other++) {
            if (!together(index, other, config)) {
                continue;
            }
            raisedTogether += raised[other];
            asFamily |= names.info(other).defaults().alertsAsFamily();
            if (flags[other] > 0) {
                taken = with(new TypeFlags(names.info(other), flags[other]), taken);
                flags[other] = 0;
            }
        }
        CheckInfo check = names.info(index);
        boolean apart = config.check(index).alertApart();
        String name = apart ? check.name() : check.family();
        return new FlagGroup(name, !apart && asFamily, level, raisedTogether, taken);
    }

    private static List<TypeFlags> with(TypeFlags added, List<TypeFlags> flags) {
        if (flags.isEmpty()) {
            return List.of(added);
        }
        List<TypeFlags> both = new ArrayList<>(flags);
        both.add(added);
        return both;
    }

    void clear() {
        Arrays.fill(flags, 0);
    }

    private boolean together(int index, int other, RookConfig config) {
        return index == other
                || names.family(index) == names.family(other)
                        && !config.check(index).alertApart()
                        && !config.check(other).alertApart();
    }
}
