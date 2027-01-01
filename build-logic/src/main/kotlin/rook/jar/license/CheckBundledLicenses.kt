package rook.jar.license

import java.util.zip.ZipFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import rook.CheckTask

@CacheableTask
abstract class CheckBundledLicenses : CheckTask() {

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val jar: RegularFileProperty

    @get:Input abstract val code: SetProperty<BundledCode>

    override fun problems(): List<String> {
        val entries = ZipFile(jar.get().asFile).use { zip -> zip.entries().asSequence().map { it.name }.toList() }
        return LicenseRules(entries, code.get()).problems()
    }
}
