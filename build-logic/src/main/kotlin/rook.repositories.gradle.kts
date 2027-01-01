// here and not in the settings, where paperweight's own repositories would each give a warning
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.viaversion.com") {
        content { includeGroupByRegex("com\\.viaversion.*") }
    }
    maven("https://repo.extendedclip.com/releases/") {
        content { includeGroup("me.clip") }
    }
    maven("https://jitpack.io") {
        content {
            includeGroup("com.gitlab.ruany")
            includeGroup("com.github.DevLeoko.AdvancedBan")
        }
    }
}
