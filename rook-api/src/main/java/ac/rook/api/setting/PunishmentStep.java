/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

record PunishmentStep(RookThreshold threshold, String command) implements RookPunishmentStep {

    @Override
    public String toString() {
        return command + " " + threshold;
    }
}
