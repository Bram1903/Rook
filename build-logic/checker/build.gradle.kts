import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
}

description = "Fails a compile on names, shapes and comparisons this codebase does not use."

val javaVersion = libs.versions.java.get()
val sharedJavaVersion = libs.versions.shared.java.get()

kotlin {
    jvmToolchain(javaVersion.toInt())
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(sharedJavaVersion)
        freeCompilerArgs.add("-Xjdk-release=$sharedJavaVersion")
        allWarningsAsErrors = true
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = sharedJavaVersion.toInt()
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
