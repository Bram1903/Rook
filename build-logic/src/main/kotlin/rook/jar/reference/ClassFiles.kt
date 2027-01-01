package rook.jar.reference

import java.io.File
import java.lang.classfile.ClassFile
import java.lang.classfile.ClassModel
import java.util.zip.ZipFile

class ClassFiles private constructor(private val models: Map<String, ClassModel>) {

    val all: Collection<ClassModel>
        get() = models.values

    fun find(name: String): ClassModel? = models[name]

    companion object {

        fun read(jars: Iterable<File>): ClassFiles =
            ClassFiles(jars.flatMap(::read).associateBy { it.thisClass().asInternalName() })

        private fun read(jar: File): List<ClassModel> =
            ZipFile(jar).use { zip ->
                zip.entries()
                    .asSequence()
                    .filter { it.name.endsWith(".class") && !it.name.startsWith("META-INF/") }
                    .map { entry -> zip.getInputStream(entry).use { ClassFile.of().parse(it.readBytes()) } }
                    .toList()
            }
    }
}
