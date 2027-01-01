plugins {
    id("rook.java")
}

dependencies {
    implementation(project(":extracted"))
    implementation("ac.rook:rook-protocol")
    compileOnly(libs.jspecify)
}

val releases = rootProject.file("releases.txt")
val asked = providers.gradleProperty("releases").map { it.split(",") }.getOrElse(releases.readLines())

tasks.register<JavaExec>("generate") {
    dependsOn(asked.map { ":extractor:minecraft-${it.replace('.', '-')}:extract" })
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "ac.rook.generator.writer.Generator"
    args(
        releases,
        rootProject.layout.buildDirectory.dir("extracted").get().asFile,
        rootProject.file("names"),
        rootProject.file("../rook-protocol/src/main/resources"),
    )
}
