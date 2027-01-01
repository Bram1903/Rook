package rook.jar

import java.net.URLClassLoader
import java.nio.file.Path
import org.gradle.api.Action
import org.gradle.api.Task
import org.gradle.api.file.FileCollection
import org.gradle.jvm.tasks.Jar

/** Runs `JarIntegrity` of rook-boot, so the jar gets the checksum in the form its own start expects. */
class AddChecksum(private val bootJar: FileCollection) : Action<Task> {

    override fun execute(task: Task) {
        val jar = (task as Jar).archiveFile.get().asFile.toPath()
        URLClassLoader(arrayOf(bootJar.singleFile.toURI().toURL()), null).use { loader ->
            loader.loadClass("ac.rook.jar.JarIntegrity").getMethod("addChecksum", Path::class.java).invoke(null, jar)
        }
    }
}
