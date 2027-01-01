/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.mod;

import ac.rook.core.config.section.ConfigSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public record ModConfig(List<ListedMod> mods, List<ModKey> keys) {

    public static final ModConfig NONE = new ModConfig(List.of());

    private static final int MAX_MODS = 256;
    private static final int MAX_KEYS = 512;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9 _'-]{1,32}");

    public ModConfig(List<ListedMod> mods) {
        this(
                List.copyOf(mods),
                mods.stream().flatMap(mod -> mod.keys().stream()).toList());
    }

    public static ModConfig read(ConfigSection mods, ModConfig fallback) {
        List<String> names = mods.names().stream().sorted().toList();
        if (names.isEmpty()) {
            writeSettings(mods, fallback);
            return fallback;
        }
        List<ListedMod> read = new ArrayList<>();
        Map<Object, String> listedBy = new HashMap<>();
        int keys = 0;
        for (String name : names) {
            ListedMod mod = ListedMod.read(mods.section(name), ListedMod.named(name));
            if (!NAME.matcher(name).matches()) {
                mods.report(name, "the name may only contain up to 32 letters, digits, spaces, -, _ and '");
            } else if (read.size() == MAX_MODS) {
                mods.report(name, "past the " + MAX_MODS + " mods Rook reads");
            } else if (keys + mod.keys().size() > MAX_KEYS) {
                mods.report(name, "past the " + MAX_KEYS + " translations and keybinds Rook reads");
            } else {
                keys += mod.keys().size();
                read.add(withoutDuplicates(mods, mod, listedBy));
            }
        }
        return new ModConfig(read);
    }

    private static void writeSettings(ConfigSection mods, ModConfig config) {
        config.mods().forEach(mod -> ListedMod.read(mods.section(mod.name()), mod));
    }

    private static ListedMod withoutDuplicates(ConfigSection mods, ListedMod mod, Map<Object, String> listedBy) {
        return new ListedMod(
                mod.name(),
                mod.action(),
                removeDuplicates(mods, mod, mod.channels(), listedBy),
                removeDuplicates(mods, mod, mod.keys(), listedBy),
                removeDuplicates(mods, mod, mod.modIds(), listedBy));
    }

    private static <T> List<T> removeDuplicates(
            ConfigSection mods, ListedMod mod, List<T> listed, Map<Object, String> listedBy) {
        List<T> unique = new ArrayList<>(listed.size());
        for (T each : listed) {
            String other = listedBy.putIfAbsent(each, mod.name());
            if (other == null) {
                unique.add(each);
            } else if (!other.equals(mod.name())) {
                String name = each instanceof ModKey key ? key.name() : each.toString();
                mods.report(mod.name(), name + " is already listed by " + other);
            }
        }
        return unique;
    }
}
