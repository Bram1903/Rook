/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores;

public final class DisplaySlot {
    public static final DisplaySlot LIST = new DisplaySlot("list");
    public static final DisplaySlot SIDEBAR = new DisplaySlot("sidebar");
    public static final DisplaySlot BELOW_NAME = new DisplaySlot("below_name");
    public static final DisplaySlot TEAM_BLACK = new DisplaySlot("sidebar.team.black");
    public static final DisplaySlot TEAM_DARK_BLUE = new DisplaySlot("sidebar.team.dark_blue");
    public static final DisplaySlot TEAM_DARK_GREEN = new DisplaySlot("sidebar.team.dark_green");
    public static final DisplaySlot TEAM_DARK_AQUA = new DisplaySlot("sidebar.team.dark_aqua");
    public static final DisplaySlot TEAM_DARK_RED = new DisplaySlot("sidebar.team.dark_red");
    public static final DisplaySlot TEAM_DARK_PURPLE = new DisplaySlot("sidebar.team.dark_purple");
    public static final DisplaySlot TEAM_GOLD = new DisplaySlot("sidebar.team.gold");
    public static final DisplaySlot TEAM_GRAY = new DisplaySlot("sidebar.team.gray");
    public static final DisplaySlot TEAM_DARK_GRAY = new DisplaySlot("sidebar.team.dark_gray");
    public static final DisplaySlot TEAM_BLUE = new DisplaySlot("sidebar.team.blue");
    public static final DisplaySlot TEAM_GREEN = new DisplaySlot("sidebar.team.green");
    public static final DisplaySlot TEAM_AQUA = new DisplaySlot("sidebar.team.aqua");
    public static final DisplaySlot TEAM_RED = new DisplaySlot("sidebar.team.red");
    public static final DisplaySlot TEAM_LIGHT_PURPLE = new DisplaySlot("sidebar.team.light_purple");
    public static final DisplaySlot TEAM_YELLOW = new DisplaySlot("sidebar.team.yellow");
    public static final DisplaySlot TEAM_WHITE = new DisplaySlot("sidebar.team.white");

    private final String name;

    private DisplaySlot(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
