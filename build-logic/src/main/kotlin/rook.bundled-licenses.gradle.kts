import rook.jar.license.BundledCode
import rook.jar.license.BundledLicenses
import rook.jar.license.CheckBundledLicenses
import rook.jar.license.WriteLicenseIndex

plugins {
    java
    id("com.gradleup.shadow")
}

val bundledLicenses = extensions.create<BundledLicenses>("bundledLicenses")

val writeLicenseIndex =
    tasks.register<WriteLicenseIndex>("writeLicenseIndex") {
        description = "Writes the index of bundled licenses."
        code = bundledLicenses.code
        index = layout.buildDirectory.file("generated/licenses/README.md")
    }

tasks.shadowJar {
    from(BundledCode.ROOK_LICENSES.map(rootProject::file))
    into(BundledCode.LICENSES) {
        from(writeLicenseIndex)
        BundledCode.entries.forEach { bundled ->
            from(
                bundledLicenses.code.map {
                    if (bundled in it) listOf(rootProject.file(bundled.source)) else emptyList()
                }
            ) {
                into(bundled.directory)
            }
        }
    }
}

val checkBundledLicenses =
    tasks.register<CheckBundledLicenses>("checkBundledLicenses") {
        description = "Checks the licenses of bundled code."
        jar = tasks.shadowJar.flatMap { it.archiveFile }
        code = bundledLicenses.code
    }

tasks.check {
    dependsOn(checkBundledLicenses)
}
