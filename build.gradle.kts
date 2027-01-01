plugins {
    base
    id("rook.publish")
    alias(libs.plugins.paperweight.userdev) apply false
}

description = "Rook, the free anticheat for Minecraft"

tasks.check {
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}

// a task named on the command line never reaches an included build
tasks.register("spotlessApply") {
    description = "Formats build-logic too."
    dependsOn(gradle.includedBuild("build-logic").task(":spotlessApply"))
}

tasks.register("spotlessCheck") {
    description = "Checks the format of build-logic too."
    dependsOn(gradle.includedBuild("build-logic").task(":spotlessCheck"))
}
