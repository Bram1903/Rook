/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime;

public final class Folia {

    private static final String CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    private Folia() {}

    public static boolean present() {
        try {
            Class.forName(CLASS);
            return true;
        } catch (ClassNotFoundException paper) {
            return false;
        }
    }
}
