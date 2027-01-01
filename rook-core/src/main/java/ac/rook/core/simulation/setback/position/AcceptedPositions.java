/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

public final class AcceptedPositions {

    private static final int MAX_POSITIONS = 8;

    private final AcceptedPosition[] positions = new AcceptedPosition[MAX_POSITIONS];
    private final Location onGround = new Location();
    private final SavedPosition blinkStart = new SavedPosition();
    private final SavedPosition pendingStart = new SavedPosition();
    private int newest = -1;
    private int count;
    private boolean stoodOnGround;

    public AcceptedPositions() {
        for (int index = 0; index < MAX_POSITIONS; index++) {
            positions[index] = new AcceptedPosition();
        }
    }

    public void add(Location position, double fallen, Vector3d motion, int placement) {
        newest = (newest + 1) % MAX_POSITIONS;
        positions[newest].set(position, fallen, motion, placement);
        count = Math.min(count + 1, MAX_POSITIONS);
        if (position.onGround() && !positions[newest].pending()) {
            standOn(position);
        }
    }

    private void standOn(Location position) {
        onGround.set(position);
        stoodOnGround = true;
    }

    public void teleported(Location position) {
        clear();
        add(position, 0.0, Vector3d.ZERO, ClientPlacements.NONE);
        standOn(position);
        onGround.onGround(false); // a teleport may end in the air
        startBlink();
    }

    public void setBack(Location position, double fallen, Vector3d motion) {
        newest = 0;
        count = 1;
        positions[newest].set(position, fallen, motion, ClientPlacements.NONE);
        pendingStart.clear();
        startBlink();
    }

    public void clear() {
        newest = -1;
        count = 0;
        stoodOnGround = false;
        blinkStart.clear();
        pendingStart.clear();
    }

    public void placementsEnded(int upTo) {
        blinkStart.placementsEnded(upTo);
        pendingStart.placementsEnded(upTo);
        for (AcceptedPosition position : positions) {
            position.placementsEnded(upTo);
        }
    }

    public void placementCancelled() {
        blinkStart.placementCancelled();
        pendingStart.placementCancelled();
        for (AcceptedPosition position : positions) {
            position.placementCancelled();
        }
    }

    public void startBlink() {
        blinkStart.save(newestAccepted());
    }

    public @Nullable AcceptedPosition newestAccepted() {
        return count == 0 ? null : positions[newest];
    }

    public @Nullable AcceptedPosition blinkStart() {
        return blinkStart.get();
    }

    public void startPending() {
        if (pendingStart.get() == null) {
            pendingStart.save(newestAccepted());
        }
    }

    public void endPending() {
        pendingStart.clear();
    }

    public @Nullable AcceptedPosition pendingStart() {
        return pendingStart.get();
    }

    public @Nullable Location newest() {
        return count == 0 ? null : positions[newest].at();
    }

    public @Nullable AcceptedPosition safest(SetbackGround ground) {
        AcceptedPosition confirmed = newestStanding(ground, false);
        if (confirmed != null || count == 0) {
            return confirmed;
        }
        AcceptedPosition open = newestStanding(ground, true);
        return open == null ? positions[newest] : open;
    }

    private @Nullable AcceptedPosition newestStanding(SetbackGround ground, boolean pending) {
        AcceptedPosition possible = null;
        for (int age = 0; age < count; age++) {
            AcceptedPosition position = positions[Math.floorMod(newest - age, MAX_POSITIONS)];
            if (position.pending() != pending) {
                continue;
            }
            TriState stands = ground.stands(position.at());
            if (stands.isTrue()) {
                return position;
            }
            if (possible == null && stands.isUnknown()) {
                possible = position;
            }
        }
        return possible;
    }

    public @Nullable Location newestOnGround() {
        return stoodOnGround ? onGround : null;
    }
}
