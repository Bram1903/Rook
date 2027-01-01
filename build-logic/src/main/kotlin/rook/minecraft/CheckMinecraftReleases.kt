package rook.minecraft

import java.net.URLClassLoader
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import rook.CheckTask

@CacheableTask
abstract class CheckMinecraftReleases : CheckTask() {

    @get:Classpath abstract val protocol: ConfigurableFileCollection

    @get:Input val published: List<String> = MinecraftReleases.published

    @get:Input val withNetty: Set<String> = PaperNetty.releases.keys.toSet()

    override fun problems(): List<String> = buildList {
        val expected = protocolReleases().dropWhile { it != published.first() }
        if (expected != published) {
            add("MinecraftReleases is $published, expected $expected from rook-protocol")
        }
        if (!published.containsAll(withNetty)) {
            add("MinecraftReleases is missing ${withNetty - published.toSet()}")
        }
    }

    private fun protocolReleases(): List<String> =
        URLClassLoader(arrayOf(protocol.singleFile.toURI().toURL()), null).use { loader ->
            val releases = loader.loadClass("ac.rook.protocol.release.Release").getMethod("all").invoke(null)
            (releases as List<*>).map { it.toString() }
        }
}
