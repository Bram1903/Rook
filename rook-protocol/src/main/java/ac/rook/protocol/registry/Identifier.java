/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry;

import org.jspecify.annotations.Nullable;

public record Identifier(String namespace, String path) implements Comparable<Identifier> {
    public static final String DEFAULT_NAMESPACE = "minecraft";

    public static Identifier parse(String identifier) {
        int separator = identifier.indexOf(':');
        if (separator < 0) {
            return withDefaultNamespace(identifier);
        }
        String path = identifier.substring(separator + 1);
        if (separator == 0) {
            return withDefaultNamespace(path);
        }
        return new Identifier(identifier.substring(0, separator), path);
    }

    public static Identifier withDefaultNamespace(String path) {
        return new Identifier(DEFAULT_NAMESPACE, path);
    }

    // a hash map keeps names that hash alike in a tree by this, and looks through all of them without it
    @Override
    public int compareTo(Identifier other) {
        int paths = path.compareTo(other.path);
        return paths != 0 ? paths : namespace.compareTo(other.namespace);
    }

    // nearly every namespace is the same, so the path is compared first
    @Override
    public boolean equals(@Nullable Object other) {
        return this == other
                || other instanceof Identifier(String otherNamespace, String otherPath)
                        && path.equals(otherPath)
                        && namespace.equals(otherNamespace);
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
