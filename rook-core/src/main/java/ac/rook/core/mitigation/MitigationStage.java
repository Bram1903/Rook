/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

public enum MitigationStage {
    FIRST,
    LASTING,
    LONGEST;

    // the longest mitigations start at twice the level of the lasting ones, and neither ever does at 0
    public static MitigationStage of(int level, int lastingLevel) {
        if (lastingLevel == 0 || level < lastingLevel) {
            return FIRST;
        }
        return level / 2 < lastingLevel ? LASTING : LONGEST;
    }
}
