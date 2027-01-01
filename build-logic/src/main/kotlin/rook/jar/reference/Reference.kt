package rook.jar.reference

import java.lang.classfile.ClassModel
import java.lang.classfile.constantpool.ClassEntry
import java.lang.classfile.constantpool.MemberRefEntry

sealed interface Reference {

    val from: String
    val type: String

    data class ToClass(override val from: String, override val type: String) : Reference {
        override fun toString(): String = "$type <- $from"
    }

    data class ToMember(
        override val from: String,
        override val type: String,
        val name: String,
        val descriptor: String,
    ) : Reference {
        override fun toString(): String = "$type.$name$descriptor <- $from"
    }
}

fun ClassModel.references(): List<Reference> {
    val from = thisClass().asInternalName()
    return constantPool().mapNotNull { entry ->
        when (entry) {
            is ClassEntry -> Reference.ToClass(from, elementType(entry))
            is MemberRefEntry ->
                Reference.ToMember(
                    from,
                    elementType(entry.owner()),
                    entry.name().stringValue(),
                    entry.type().stringValue(),
                )
            else -> null
        }
    }
}

private fun elementType(entry: ClassEntry): String {
    val name = entry.asInternalName()
    return if (name.startsWith("[")) name.trimStart('[').removePrefix("L").removeSuffix(";") else name
}
