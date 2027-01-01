import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    id("rook.java")
}

val release = sc.current.version

val obfuscated = sc.current.parsed < "26.1"
apply(plugin = if (obfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")

val loom = the<LoomGradleExtensionAPI>()
loom.serverOnlyMinecraftJar()

dependencies {
    "minecraft"("com.mojang:minecraft:$release")
    if (obfuscated) {
        "mappings"(loom.officialMojangMappings())
    }
    implementation(project(":extracted"))
    compileOnly(libs.jspecify)
}

tasks.withType<JavaCompile>().configureEach {
    // the libraries of the game carry annotations that are not on the classpath
    options.compilerArgs.add("-Xlint:-classfile")
    // ReflectionFactory makes the stand-ins, and javac warns of it with no lint to turn off
    options.compilerArgs.add("-XDignore.symbol.file")
}

tasks.matching { it.name.startsWith("spotless") }.configureEach { enabled = false }

tasks.register<JavaExec>("extract") {
    description = "Extracts what Rook needs of Minecraft $release."
    val extracted = rootProject.layout.buildDirectory.file("extracted/$release.bin")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "ac.rook.generator.extractor.Extractor"
    maxHeapSize = "3g"
    workingDir = temporaryDir
    args(release, extracted.get().asFile.path)
    outputs.file(extracted)
    mustRunAfter(sc.versions.map { it.project }.takeWhile { it != project.name }.map { ":extractor:$it:extract" })
}
