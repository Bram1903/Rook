/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.mod;

import ac.rook.core.config.section.ConfigSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public record ListedMod(String name, ModAction action, List<String> channels, List<ModKey> keys, List<String> modIds) {

    private static final String DEFAULT_NAMESPACE = "minecraft";

    public ListedMod {
        channels = List.copyOf(channels);
        keys = List.copyOf(keys);
        modIds = List.copyOf(modIds);
    }

    static ListedMod named(String name) {
        return new ListedMod(name, ModAction.FLAG, List.of(), List.of(), List.of());
    }

    static ListedMod read(ConfigSection mod, ListedMod fallback) {
        ModAction action = ModAction.read(mod, fallback.action());
        List<String> channels = texts(mod, "channels", fallback.channels()).stream()
                .map(ListedMod::withNamespace)
                .toList();
        List<ModKey> keys = new ArrayList<>();
        readKeys(mod, "translations", ModKey.Kind.TRANSLATION, fallback, keys);
        readKeys(mod, "keybinds", ModKey.Kind.KEYBIND, fallback, keys);
        List<String> modIds = texts(mod, "mod-ids", fallback.modIds()).stream()
                .map(id -> id.toLowerCase(Locale.ROOT))
                .toList();
        return new ListedMod(fallback.name(), action, channels, keys, modIds);
    }

    // Identifier.parse, for a name the client wrote
    public static String parseChannel(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        if (colon > 0) {
            return lower;
        }
        return DEFAULT_NAMESPACE + ":" + lower.substring(colon + 1);
    }

    public boolean matches(Set<String> clientChannels, Set<ModKey> clientKeys, Set<String> clientModIds) {
        return keys.stream().anyMatch(clientKeys::contains)
                || modIds.stream().anyMatch(clientModIds::contains)
                || clientChannels.stream().anyMatch(this::usesChannel);
    }

    private boolean usesChannel(String channel) {
        for (String listed : channels) {
            boolean wholeNamespace = listed.endsWith(":");
            if (wholeNamespace ? channel.startsWith(listed) : channel.equals(listed)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> texts(ConfigSection mod, String key, List<String> fallback) {
        return mod.list(key, key, fallback).stream()
                .map(String::strip)
                .filter(text -> !text.isEmpty())
                .toList();
    }

    private static String withNamespace(String listed) {
        String lower = listed.toLowerCase(Locale.ROOT);
        return lower.indexOf(':') < 0 ? lower + ":" : lower;
    }

    private static void readKeys(
            ConfigSection mod, String key, ModKey.Kind kind, ListedMod fallback, List<ModKey> keys) {
        List<String> names = fallback.keys().stream()
                .filter(each -> each.kind() == kind)
                .map(ModKey::name)
                .toList();
        texts(mod, key, names).forEach(name -> keys.add(new ModKey(kind, name)));
    }
}
