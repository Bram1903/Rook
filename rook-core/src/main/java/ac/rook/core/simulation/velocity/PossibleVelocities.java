/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity;

import ac.rook.core.math.Area;
import lombok.Getter;

import java.util.Arrays;

public final class PossibleVelocities {

    private static final int MERGED_FROM = 4;

    private Area[] areas = new Area[MERGED_FROM];
    private long[] applied = new long[MERGED_FROM];
    private boolean[] spins = new boolean[MERGED_FROM];

    @Getter
    private int count;

    public PossibleVelocities() {
        for (int index = 0; index < MERGED_FROM; index++) {
            areas[index] = new Area();
        }
    }

    public void clear() {
        count = 0;
    }

    public double maxRise() {
        double rise = 0.0;
        for (int index = 0; index < count; index++) {
            rise = Math.max(rise, areas[index].y().max());
        }
        return rise;
    }

    public double maxFall() {
        double fall = 0.0;
        for (int index = 0; index < count; index++) {
            fall = Math.max(fall, -areas[index].y().min());
        }
        return fall;
    }

    public void addAll(PossibleVelocities velocities) {
        for (int index = 0; index < velocities.count; index++) {
            add(velocities.areas[index], velocities.applied[index], velocities.spins[index]);
        }
    }

    public void add(Area area, long applied, boolean spins) {
        for (int index = 0; index < count; index++) {
            if (same(index, applied, spins) && areas[index].sameAs(area)) {
                return;
            }
        }
        if (count >= MERGED_FROM) {
            merge();
            int same = indexOf(applied, spins, count);
            if (same < count) {
                areas[same].include(area);
                return;
            }
        }
        if (count == areas.length) {
            grow();
        }
        areas[count].set(area);
        this.applied[count] = applied;
        this.spins[count++] = spins;
    }

    private void grow() {
        areas = Arrays.copyOf(areas, count * 2);
        applied = Arrays.copyOf(applied, count * 2);
        spins = Arrays.copyOf(spins, count * 2);
        for (int index = count; index < areas.length; index++) {
            areas[index] = new Area();
        }
    }

    public void merge() {
        int merged = 0;
        for (int index = 0; index < count; index++) {
            int same = indexOf(applied[index], spins[index], merged);
            if (same == merged) {
                areas[merged].set(areas[index]);
                applied[merged] = applied[index];
                spins[merged++] = spins[index];
            } else {
                areas[same].include(areas[index]);
            }
        }
        count = merged;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public Area area(int index) {
        return areas[index];
    }

    public long applied(int index) {
        return applied[index];
    }

    public boolean spins(int index) {
        return spins[index];
    }

    private int indexOf(long applied, boolean spins, int end) {
        for (int index = 0; index < end; index++) {
            if (same(index, applied, spins)) {
                return index;
            }
        }
        return end;
    }

    private boolean same(int index, long applied, boolean spins) {
        return this.applied[index] == applied && this.spins[index] == spins;
    }
}
