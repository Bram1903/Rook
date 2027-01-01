/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

public interface PalettedContainer<T> {
    int size();

    T get(int x, int y, int z);

    void set(int x, int y, int z, T value);

    void id(int x, int y, int z, int id);

    void copyIds(int[] destination);

    void copyIndexes(int[] destination);

    PaletteKind paletteKind();

    int paletteSize();

    void copyPaletteIds(int[] destination);

    int bits();

    int storageLength();

    void copyStorage(long[] destination);

    final class PaletteKind {
        public static final PaletteKind SINGLE_VALUE = new PaletteKind("single_value");
        public static final PaletteKind LINEAR = new PaletteKind("linear");
        public static final PaletteKind HASH_MAP = new PaletteKind("hash_map");
        public static final PaletteKind GLOBAL = new PaletteKind("global");

        private final String name;

        private PaletteKind(String name) {
            this.name = name;
        }

        @Override
        public boolean equals(@Nullable Object other) {
            return other instanceof PaletteKind that && that.name.equals(name);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(name);
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
