import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("rook.java")
}

val sharedJavaVersion = the<LibrariesForLibs>().versions.shared.java.get().toInt()

tasks.withType<JavaCompile>().configureEach {
    options.release = sharedJavaVersion
}
