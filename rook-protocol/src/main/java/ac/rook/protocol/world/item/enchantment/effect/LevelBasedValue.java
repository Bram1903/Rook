/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment.effect;

import java.util.List;

public sealed interface LevelBasedValue {
    float calculate(int level);

    record Constant(float value) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            return value;
        }
    }

    record Linear(float base, float perLevelAboveFirst) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            return base + perLevelAboveFirst * (level - 1);
        }
    }

    record LevelsSquared(float added) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            return level * level + added;
        }
    }

    record Clamped(LevelBasedValue value, float min, float max) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            return Math.clamp(value.calculate(level), min, max);
        }
    }

    record Fraction(LevelBasedValue numerator, LevelBasedValue denominator) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            float divisor = denominator.calculate(level);
            return divisor == 0.0F ? 0.0F : numerator.calculate(level) / divisor;
        }
    }

    record Exponent(LevelBasedValue base, LevelBasedValue power) implements LevelBasedValue {
        @Override
        public float calculate(int level) {
            return (float) Math.pow(base.calculate(level), power.calculate(level));
        }
    }

    // vanilla fails on a level below 1, for which this gives no number
    record Lookup(List<Float> values, LevelBasedValue fallback) implements LevelBasedValue {
        public Lookup {
            values = List.copyOf(values);
        }

        @Override
        public float calculate(int level) {
            if (level < 1) {
                return Float.NaN;
            }
            return level <= values.size() ? values.get(level - 1) : fallback.calculate(level);
        }
    }
}
