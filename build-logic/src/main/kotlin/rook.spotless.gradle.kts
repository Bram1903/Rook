import com.diffplug.gradle.spotless.SpotlessTask
import com.diffplug.spotless.LineEnding
import org.gradle.accessors.dm.LibrariesForLibs
import rook.format.LicenseHeader

plugins {
    id("com.diffplug.spotless")
    id("rook.repositories")
}

val libs = the<LibrariesForLibs>()
val license = LicenseHeader.of(project)

spotless {
    lineEndings = LineEnding.UNIX

    java {
        palantirJavaFormat(libs.versions.palantir.java.format.get())
        removeUnusedImports()
        importOrder("", "javax", "java", "\\#")
        trimTrailingWhitespace()
        endWithNewline()
        toggleOffOn()
        license?.let { licenseHeader(it.text, LicenseHeader.JAVA) }
    }

    license?.let {
        format("javaInfo") {
            target(LicenseHeader.INFO_FILES)
            licenseHeader(it.text, LicenseHeader.INFO)
        }
    }
}

// Spotless closes every cached formatter classloader from clean's doLast, so a clean finishing next to a
// running format under --parallel leaves that format holding a dead classloader
val cleanTasks = rootProject.allprojects.map { target -> target.tasks.matching { it.name == "clean" } }

tasks.withType<SpotlessTask>().configureEach {
    mustRunAfter(cleanTasks)
}
