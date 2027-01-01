package ac.rook.generator.extractor.game;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

public final class Names {
    private static final String MINECRAFT = "minecraft:";

    private Names() {}

    public static String of(Object identifier) {
        String name = identifier.toString();
        return name.startsWith(MINECRAFT) ? name.substring(MINECRAFT.length()) : name;
    }

    public static <T> String of(Registry<T> registry, T entry) {
        return of(registry.getResourceKey(entry).orElseThrow());
    }

    public static String of(ResourceKey<?> key) {
        //? if >=1.21.11 {
        return of(key.identifier());
        //?} else {
        /*return of(key.location());
        *///?}
    }

    public static String of(TagKey<?> tag) {
        return of(tag.location());
    }
}
