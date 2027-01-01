import rook.version.GenerateBuildInfo
import rook.version.gitVersion

plugins {
    java
    id("rook.spotless")
    id("rook.version")
}

val generateBuildInfo =
    tasks.register<GenerateBuildInfo>("generateBuildInfo") {
        description = "Generates BuildInfo."
        version = gitVersion()
        apiVersion = providers.gradleProperty("apiVersion")
        sources = layout.buildDirectory.dir("generated/build-info")
    }

sourceSets.main {
    java.srcDir(generateBuildInfo)
}

spotless {
    java {
        targetExclude("build/generated/**")
    }
}
