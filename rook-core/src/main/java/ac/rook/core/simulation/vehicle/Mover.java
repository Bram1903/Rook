/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle;

public enum Mover {
    PLAYER("on foot"),
    BOAT("driving a boat"),
    HORSE("riding a horse"),
    CAMEL("riding a camel"),
    PIG("riding a pig"),
    STRIDER("riding a strider"),
    HAPPY_GHAST("riding a happy ghast"),
    NAUTILUS("riding a nautilus");

    private final String description;

    Mover(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public boolean vehicle() {
        return this != PLAYER;
    }

    public boolean living() {
        return this != BOAT;
    }

    // AbstractHorse.onClimbable, HappyGhast.onClimbable
    public boolean climbs() {
        return this != HORSE && this != CAMEL && this != HAPPY_GHAST;
    }

    public boolean ridden() {
        return vehicle() && living();
    }
}
