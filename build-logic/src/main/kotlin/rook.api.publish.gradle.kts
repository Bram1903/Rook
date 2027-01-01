import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import rook.publish.platform.MavenCentral
import rook.publish.task.CheckApiRelease

plugins {
    `java-library`
    signing
    id("com.vanniktech.maven.publish")
}

val gpgKey = "signing.gnupg.keyName"

mavenPublishing {
    configure(JavaLibrary(JavadocJar.Javadoc(), SourcesJar.Sources()))
    publishToMavenCentral(automaticRelease = false)
    signAllPublications()

    pom {
        name = "Rook API"
        description = provider { project.description }
        url = "https://rook.ac"
        inceptionYear = "2026"
        licenses {
            license {
                name = "MIT License"
                url = "https://opensource.org/license/mit"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "Bram1903"
                name = "Bram"
                url = "https://github.com/Bram1903"
            }
        }
        scm {
            url = "https://github.com/Bram1903/Rook"
            connection = "scm:git:https://github.com/Bram1903/Rook.git"
            developerConnection = "scm:git:ssh://git@github.com/Bram1903/Rook.git"
        }
    }
}

val checkApiRelease =
    tasks.register<CheckApiRelease>("checkApiRelease") {
        description = "Checks that this API may go to Maven Central."
        module = "${project.group}:${project.name}"
        version = provider { project.version.toString() }
        released = providers.gradleProperty("apiReleased").map { it.trim() }
        workflow = providers.environmentVariable("CI").map { it.isNotEmpty() }.orElse(false)
        central = providers.gradleProperty("mavenCentral").orElse(MavenCentral.ADDRESS)
        root = rootProject.layout.projectDirectory
    }

tasks.named { it == "prepareMavenCentralPublishing" }.configureEach { dependsOn(checkApiRelease) }

// the tests of the API are those of the plugin that implements it
tasks.withType<PublishToMavenRepository>().configureEach {
    dependsOn(checkApiRelease, "check", ":rook-plugin:check")
}

// signs with the gpg of the machine and the key its commits are signed with, which may be on a hardware key
if (!providers.gradleProperty("signingInMemoryKey").isPresent) {
    val commitKey =
        providers
            .exec {
                commandLine("git", "config", "user.signingkey")
                isIgnoreExitValue = true
            }
            .standardOutput
            .asText
            .map { it.trim() }
    if (!providers.gradleProperty(gpgKey).isPresent && commitKey.get().isNotEmpty()) {
        extra[gpgKey] = commitKey.get()
    }
    signing.useGpgCmd()
}

gradle.taskGraph.whenReady {
    val released = allTasks.any { it is PublishToMavenRepository && it.project == project }
    tasks.withType<Sign>().configureEach { enabled = released }
    if (released) {
        tasks.configureEach {
            outputs.upToDateWhen { false }
            outputs.doNotCacheIf("it is published") { true }
        }
    }
}

tasks.jar {
    manifest {
        attributes("Automatic-Module-Name" to "ac.rook.api")
    }
}

tasks.withType<Jar>().configureEach {
    from(layout.projectDirectory.file("LICENSE")) {
        into("META-INF")
    }
}
