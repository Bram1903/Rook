plugins {
    `kotlin-dsl`
    alias(libs.plugins.spotless)
}

description = "The conventions every module of Rook is built with, and how Rook is published."

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
}

dependencies {
    implementation(projects.checker)
    implementation(libs.plugin.spotless)
    implementation(libs.plugin.run.paper)
    implementation(libs.plugin.yml.paper)
    implementation(libs.plugin.shadow)
    implementation(libs.plugin.japicmp)
    implementation(libs.plugin.maven.publish)
    // the version catalog, which Gradle gives to build scripts but not to these plugins
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj)
    testRuntimeOnly(libs.junit.platform.launcher)
}

spotless {
    val ktfmt = libs.versions.ktfmt.get()
    kotlin {
        target("src/*/kotlin/rook/**/*.kt", "checker/src/*/kotlin/**/*.kt")
        ktfmt(ktfmt).kotlinlangStyle().configure { it.setMaxWidth(120) }
    }
    kotlinGradle {
        target("*.gradle.kts", "checker/*.gradle.kts", "src/main/kotlin/*.gradle.kts")
        ktfmt(ktfmt).kotlinlangStyle().configure { it.setMaxWidth(120) }
    }
}

tasks.test {
    useJUnitPlatform()
}

tasks.check {
    dependsOn(":checker:check")
}
