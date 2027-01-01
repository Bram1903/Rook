package rook.checker.equality

import javax.lang.model.element.ElementKind
import javax.lang.model.element.ExecutableElement
import javax.lang.model.element.TypeElement
import javax.lang.model.type.DeclaredType
import javax.lang.model.type.TypeMirror
import javax.lang.model.util.Elements

class ValueTypes(private val elements: Elements) {

    private val known = HashMap<TypeElement, Boolean>()

    fun isValue(type: TypeMirror): Boolean {
        val element = elementOf(type) ?: return false
        return known[element] ?: findIsValue(element).also { known[element] = it }
    }

    private fun findIsValue(element: TypeElement): Boolean =
        isInProtocol(element) &&
            (declaresEquality(element) || isValue(element.superclass) || element.interfaces.any(::isValue))

    private fun isInProtocol(element: TypeElement): Boolean {
        val name = elements.getPackageOf(element).qualifiedName.toString()
        return name == PROTOCOL || name.startsWith("$PROTOCOL.")
    }

    private fun declaresEquality(element: TypeElement): Boolean =
        element.kind == ElementKind.RECORD || element.enclosedElements.any { it is ExecutableElement && isEquals(it) }

    private fun isEquals(method: ExecutableElement): Boolean {
        val parameter = method.parameters.singleOrNull()?.asType()
        return method.simpleName.contentEquals("equals") &&
            parameter?.let(::elementOf)?.qualifiedName?.contentEquals("java.lang.Object") == true
    }

    private fun elementOf(type: TypeMirror): TypeElement? = (type as? DeclaredType)?.asElement() as? TypeElement

    private companion object {
        const val PROTOCOL = "ac.rook.protocol"
    }
}
