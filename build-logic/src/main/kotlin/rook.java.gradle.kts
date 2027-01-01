import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    `java-library`
    id("rook.checker")
    id("rook.spotless")
}

val libs = the<LibrariesForLibs>()
val javaVersion = libs.versions.java.get().toInt()

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

dependencies {
    compileOnly(libs.jetbrains.annotations)
    testCompileOnly(libs.jetbrains.annotations)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    testCompileOnly(libs.lombok)
    testAnnotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj)
    testRuntimeOnly(libs.junit.platform.launcher)
}

pluginManager.withPlugin("java-test-fixtures") {
    dependencies {
        "testFixturesCompileOnly"(libs.lombok)
        "testFixturesAnnotationProcessor"(libs.lombok)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = Charsets.UTF_8.name()
    options.release = javaVersion
    options.compilerArgs.addAll(
        listOf("-parameters", "-Xmaxerrs", "2000", "-Xlint:all,-serial,-processing,-this-escape")
    )
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    failOnNoDiscoveredTests = false
    maxHeapSize = "2g"
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceIn(1, 4)
}

tasks.withType<Jar>().configureEach {
    isReproducibleFileOrder = true
    isPreserveFileTimestamps = false
}
