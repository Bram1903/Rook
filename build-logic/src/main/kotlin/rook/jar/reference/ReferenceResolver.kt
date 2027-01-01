package rook.jar.reference

import java.lang.classfile.ClassFile
import java.lang.classfile.ClassModel

class ReferenceResolver(private vararg val sources: ClassFiles) {

    private val jdk = HashMap<String, ClassModel?>()

    fun resolves(reference: Reference): Boolean =
        when (reference) {
            is Reference.ToClass -> find(reference.type) != null
            is Reference.ToMember -> declares(reference.type, reference)
        }

    private fun declares(type: String, member: Reference.ToMember): Boolean {
        val model = find(type) ?: return false
        val above = listOfNotNull(model.superclass().orElse(null)) + model.interfaces()
        return hasMember(model, member) || above.any { declares(it.asInternalName(), member) }
    }

    private fun hasMember(model: ClassModel, member: Reference.ToMember): Boolean =
        if (member.descriptor.startsWith("(")) {
            model.methods().any {
                it.methodName().equalsString(member.name) && it.methodType().equalsString(member.descriptor)
            }
        } else {
            model.fields().any {
                it.fieldName().equalsString(member.name) && it.fieldType().equalsString(member.descriptor)
            }
        }

    private fun find(type: String): ClassModel? =
        sources.firstNotNullOfOrNull { it.find(type) } ?: jdk.getOrPut(type) { readJdk(type) }

    private fun readJdk(type: String): ClassModel? =
        ClassLoader.getPlatformClassLoader().getResourceAsStream("$type.class")?.use {
            ClassFile.of().parse(it.readBytes())
        }
}
