/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.string;

import ac.rook.protocol.registry.Identifier;

public enum IdentifierCheck {
    V1_21_4(false),
    V26_1(true);

    private final boolean rejectsDotDotNamespace;

    IdentifierCheck(boolean rejectsDotDotNamespace) {
        this.rejectsDotDotNamespace = rejectsDotDotNamespace;
    }

    public boolean allows(Identifier identifier) {
        String namespace = identifier.namespace();
        if (rejectsDotDot(namespace.length(), namespace.equals(".."))) {
            return false;
        }
        for (int index = 0; index < namespace.length(); index++) {
            if (!namespaceCharacter(namespace.charAt(index))) {
                return false;
            }
        }
        return validPath(identifier.path());
    }

    public static boolean validPath(String path) {
        for (int index = 0; index < path.length(); index++) {
            if (outsidePath(path.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    boolean rejectsDotDot(int namespaceLength, boolean allDots) {
        return rejectsDotDotNamespace && namespaceLength == 2 && allDots;
    }

    static boolean namespaceCharacter(int character) {
        return (character >= 'a' && character <= 'z')
                || (character >= '0' && character <= '9')
                || character == '_'
                || character == '-'
                || character == '.';
    }

    static boolean outsidePath(int character) {
        return !namespaceCharacter(character) && character != '/';
    }
}
