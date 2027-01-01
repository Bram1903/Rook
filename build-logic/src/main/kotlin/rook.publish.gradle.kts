import rook.jar.moduleJar
import rook.jar.shippedJar
import rook.minecraft.CheckMinecraftReleases
import rook.minecraft.MinecraftReleases
import rook.publish.CheckLoaderLink
import rook.publish.platform.modrinth.ModrinthPlatform
import rook.publish.task.PublishBuild
import rook.publish.task.PublishTask
import rook.publish.task.ReleaseBuild
import rook.publish.task.ReleaseLoader
import rook.publish.task.WithdrawBuild
import rook.version.gitVersion

plugins {
    base
}

val build = gitVersion()
val requested = providers.gradleProperty("build").map { it.trim() }.orElse("")

val isDryRun = providers.gradleProperty("dryRun").isPresent
val apiAddress = providers.gradleProperty("modrinthApi").orElse(ModrinthPlatform.API)
val ownerToken = providers.environmentVariable("MODRINTH_TOKEN")

tasks.withType<PublishTask>().configureEach {
    dryRun = isDryRun
    modrinthApi = apiAddress
    modrinthToken = ownerToken
    root = layout.projectDirectory
}

tasks.register<PublishBuild>("publishBuild") {
    description = "Publishes this build as an alpha."
    version = build
    minecraft = MinecraftReleases.published
    jar = layout.file(shippedJar(":rook-plugin"))
}

tasks.register<ReleaseBuild>("releaseBuild") {
    description = "Releases the newest alpha, or the build given with -Pbuild."
    this.build = requested
}

tasks.register<WithdrawBuild>("withdrawBuild") {
    description = "Withdraws the release given with -Pbuild."
    this.build = requested
}

tasks.register<ReleaseLoader>("publishLoader") {
    description = "Releases RookLoader on GitHub if its version is new."
    this.loaderVersion = providers.gradleProperty("loaderVersion")
    version = build
    jar = layout.file(shippedJar(":rook-loader"))
}

val checkMinecraftReleases =
    tasks.register<CheckMinecraftReleases>("checkMinecraftReleases") {
        description = "Checks the published Minecraft versions against rook-protocol."
        protocol.from(moduleJar(":rook-protocol"))
    }

val checkLoaderLink =
    tasks.register<CheckLoaderLink>("checkLoaderLink") {
        description = "Checks the loader link in README.md."
        readme = layout.projectDirectory.file("README.md")
        this.loaderVersion = providers.gradleProperty("loaderVersion")
    }

tasks.check {
    dependsOn(checkMinecraftReleases, checkLoaderLink)
}
