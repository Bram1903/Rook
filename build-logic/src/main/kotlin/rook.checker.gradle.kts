import rook.RookCheckerOptions
import rook.checker.RookChecker

plugins {
    java
}

val rookChecker = extensions.create<RookCheckerOptions>("rookChecker")

rookChecker.shape.convention(true)

rookChecker.api.convention(false)

// what the protocol itself compares with == it knows to be one object
if (path != ":rook-protocol") {
    // javac loads the checker from the processor path, and it needs Kotlin's own library there
    val checker =
        files(listOf(RookChecker::class, KotlinVersion::class).map { it.java.protectionDomain.codeSource.location })

    configurations
        .matching { it.name.endsWith("nnotationProcessor") }
        .configureEach { project.dependencies.add(name, checker) }

    tasks.withType<JavaCompile>().configureEach {
        val shape = if (rookChecker.shape.get()) " shape" else ""
        val api = if (rookChecker.api.get()) " api" else ""
        options.compilerArgs.add("-Xplugin:RookChecker$shape$api")
    }
}
