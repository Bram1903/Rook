/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.registry;

import ac.rook.core.check.info.CheckInfo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public final class CheckNames {

    @Getter
    private final List<CheckInfo> infos;

    private final int[] checkStarts;
    private final int[] familyStarts;

    public CheckNames(List<RegisteredCheck> checks) {
        List<CheckInfo> infos = new ArrayList<>();
        int[] checkStarts = new int[checks.size() + 1];
        for (int check = 0; check < checks.size(); check++) {
            checkStarts[check] = infos.size();
            infos.addAll(checks.get(check).infos());
        }
        checkStarts[checks.size()] = infos.size();

        this.infos = List.copyOf(infos);
        this.checkStarts = checkStarts;
        this.familyStarts = new int[infos.size()];

        for (int index = 0; index < familyStarts.length; index++) {
            familyStarts[index] = familyStart(infos.get(index).checkName().familyKey());
        }
    }

    private int familyStart(String familyKey) {
        for (int index = 0; index < infos.size(); index++) {
            if (infos.get(index).checkName().familyKey().equals(familyKey)) {
                return index;
            }
        }
        throw new IllegalStateException("No check of the family " + familyKey);
    }

    public int count() {
        return infos.size();
    }

    public CheckInfo info(int index) {
        return infos.get(index);
    }

    public int family(int index) {
        return familyStarts[index];
    }

    public int first(int check) {
        return checkStarts[check];
    }

    public int end(int check) {
        return checkStarts[check + 1];
    }

    public int indexOf(int check, CheckInfo type) {
        for (int index = first(check); index < end(check); index++) {
            if (infos.get(index) == type) {
                return index;
            }
        }
        throw new IllegalArgumentException("Not a type of this check: " + type);
    }

    public OptionalInt find(String configName) {
        return IntStream.range(0, infos.size())
                .filter(index -> infos.get(index).configName().equals(configName))
                .findFirst();
    }
}
