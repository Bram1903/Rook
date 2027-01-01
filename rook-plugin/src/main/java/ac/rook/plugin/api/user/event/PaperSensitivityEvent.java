/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user.event;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookSensitivityEvent;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

import java.util.OptionalDouble;

@Getter
public final class PaperSensitivityEvent extends PaperUserEvent implements RookSensitivityEvent {

    private final OptionalDouble previous;
    private final double sensitivity;

    public PaperSensitivityEvent(RookUser user, OptionalDouble previous, double sensitivity) {
        super(user);
        this.previous = previous;
        this.sensitivity = sensitivity;
    }
}
