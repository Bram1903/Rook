/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

// the ids of one player's pings: the first, and one down from there on, wrapped within their range. A recording may
// have them start elsewhere and count up, or by an odd step and be shuffled, as Rook once sent them
public record PingIds(int first, int second, int step, IdRange range) {

    public static final PingIds STANDARD = down(-65_536, new IdRange(Integer.MIN_VALUE, -65_536));

    static PingIds down(int first, IdRange range) {
        return new PingIds(first, first - 1, -1, range);
    }

    public static PingIds read(String text) {
        String[] parts = text.split(" ");
        return new PingIds(
                Integer.parseInt(parts[0]),
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2]),
                new IdRange(Integer.parseInt(parts[3]), Integer.parseInt(parts[4])));
    }

    public String text() {
        return first + " " + second + " " + step + " " + range.lowest() + " " + range.highest();
    }

    public int id(long number) {
        if (number == 1) {
            return first;
        }
        return counts() ? range.wrap(second + step * (number - 2)) : ShuffledIds.id(range, second, step, number - 2);
    }

    public int bundledId(long number) {
        return range.wrap(first + number);
    }

    public long bundledNumber(int id) {
        return range.contains(id) ? Math.floorMod((long) id - first, range.size()) : 0;
    }

    public boolean sentBy(long number, int id) {
        if (number <= 0 || !range.contains(id)) {
            return false;
        }
        long place = counts()
                ? Math.floorMod(step * ((long) id - second), range.size())
                : ShuffledIds.place(range, second, step, id);
        return id == first || place + 2 <= number;
    }

    private boolean counts() {
        return Math.abs(step) == 1;
    }
}
