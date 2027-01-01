// applied after rook.spotless, so these steps run on palantir's output
plugins {
    id("com.diffplug.spotless")
}

spotless {
    java {
        // palantir writes a space into Stonecutter's //? and moves the */ of a disabled branch off its directive line
        replaceRegex("stonecutter directive", "// \\?", "//?")
        replaceRegex("stonecutter disabled branch end", "\\n[ \\t]*\\*/\\n([ \\t]*)//\\?", "\n$1*///?")
    }
}
