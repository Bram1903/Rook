plugins {
    id("rook.spotless")
    id("rook.stonecutter-format")
    alias(libs.plugins.fabric.loom.plain) apply false
}

spotless {
    java {
        target("extractor/src/**/*.java")
    }
}

tasks.spotlessApply {
    dependsOn(":extracted:spotlessApply", ":writer:spotlessApply")
}

tasks.register("generate") {
    description = "Writes the data of rook-protocol from Minecraft itself."
    dependsOn(":writer:generate")
}
