/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback;

import lombok.Getter;

import java.math.BigDecimal;

public enum PlaybackSpeed {
    TENTH(0.1),
    QUARTER(0.25),
    HALF(0.5),
    NORMAL(1.0),
    DOUBLE(2.0),
    FOUR(4.0),
    EIGHT(8.0);

    @Getter
    private final double factor;

    PlaybackSpeed(double factor) {
        this.factor = factor;
    }

    public String text() {
        return BigDecimal.valueOf(factor).stripTrailingZeros().toPlainString();
    }

    public boolean fast() {
        return factor > 1.0;
    }

    public PlaybackSpeed slower() {
        return values()[Math.max(0, ordinal() - 1)];
    }

    public PlaybackSpeed faster() {
        return values()[Math.min(values().length - 1, ordinal() + 1)];
    }
}
