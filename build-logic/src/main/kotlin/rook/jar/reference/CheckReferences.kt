package rook.jar.reference

import java.lang.classfile.ClassModel
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Nested
import rook.CheckTask

@CacheableTask
abstract class CheckReferences : CheckTask() {

    @get:InputFile @get:Classpath abstract val jar: RegularFileProperty

    @get:Nested abstract val servers: ListProperty<ServerLibraries>

    override fun problems(): List<String> {
        val shipped = ClassFiles.read(listOf(jar.get().asFile))
        val references = shipped.all.filterNot(::isLibrary).flatMap(ClassModel::references)
        return problems("the jar", references.filter(::isIntoJar), ReferenceResolver(shipped)) +
            servers.get().flatMap { server ->
                val resolver = ReferenceResolver(shipped, ClassFiles.read(server.jars))
                problems(server.release.get(), references.filter(::isIntoNetty), resolver)
            }
    }

    private fun problems(where: String, references: List<Reference>, resolver: ReferenceResolver): List<String> {
        logger.info("{} references checked against {}", references.size, where)
        if (references.isEmpty()) {
            return listOf("found no references to $where")
        }
        return references.filterNot(resolver::resolves).map { "missing in $where: $it" }.distinct().sorted()
    }

    /** Rook's own members are checked by its compiler, and what a library misses may be optional to it. */
    private fun isIntoJar(reference: Reference): Boolean =
        reference.type.startsWith(if (reference is Reference.ToClass) ROOK else LIBRARIES)

    private fun isIntoNetty(reference: Reference): Boolean = reference.type.startsWith(NETTY)

    private fun isLibrary(model: ClassModel): Boolean = model.thisClass().asInternalName().startsWith(LIBRARIES)

    private companion object {
        const val ROOK = "ac/rook/"
        const val LIBRARIES = "ac/rook/libs/"
        const val NETTY = "io/netty/"
    }
}
