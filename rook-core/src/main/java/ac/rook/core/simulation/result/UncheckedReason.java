/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result;

import lombok.Getter;

public enum UncheckedReason {
    TELEPORT("a teleport added to an unknown velocity"),
    TELEPORT_PENDING("a teleport is not accepted"),
    NEW_PLAYER("a new player that has not moved yet"),
    EXEMPT("exempt from every check of the simulation"),
    FLYING("flying where the server lets it, with simulate-flying off"),
    PASSENGER("a passenger of a vehicle the server moves"),
    VEHICLE_NOT_STEERED("moving a vehicle it does not steer"),
    VEHICLE_TELEPORT("a teleport of the vehicle it drives, until its interpolation there ends"),
    CAMERA("the camera may be on another entity"),
    CAMERA_AWAY("moved too far while the camera was on another entity"),
    SPECTATOR("the game mode may be spectator"),
    BED("entering or leaving a bed"),
    HOOK_PULL_UNTICKED("a hook's pull in a tick without an entity step"),
    NO_VELOCITY("no velocity: the tick before was not checked"),
    TOO_MANY_BRANCHES("more than 1024 branches");

    @Getter
    private final String description;

    UncheckedReason(String description) {
        this.description = description;
    }
}
