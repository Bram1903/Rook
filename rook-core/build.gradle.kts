plugins {
    id("rook.java")
    id("rook.build-info")
}

description = "The anticheat. Packets in, results out, with no Minecraft server on its classpath."

dependencies {
    compileOnly(libs.adventure.api)
    compileOnly(libs.jspecify)
    compileOnly(libs.adventure.logger.slf4j)
    implementation(projects.rookProtocol)
    compileOnly(libs.fastutil)

    testImplementation(libs.fastutil)
    testRuntimeOnly(libs.adventure.api)
    testRuntimeOnly(libs.adventure.logger.slf4j)
}

tasks.test {
    providers.gradleProperty("clientModelSeeds").orNull?.let { systemProperty("rook.clientModel.seeds", it) }
    providers.gradleProperty("clientModelTraced").orNull?.let { systemProperty("rook.clientModel.traced", it) }
    testLogging.showStandardStreams = providers.gradleProperty("clientModelTraced").isPresent
    providers.gradleProperty("entitySeeds").orNull?.let { systemProperty("rook.entity.seeds", it) }
}
