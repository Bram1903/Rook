package rook.checker.equality

import com.sun.source.tree.AnnotationTree
import com.sun.source.tree.ClassTree
import com.sun.source.tree.MethodTree
import com.sun.source.tree.ModifiersTree
import com.sun.source.tree.Tree
import com.sun.source.tree.VariableTree
import com.sun.source.util.TreePath

/** A declaration that means the objects is marked with the key of Error Prone's same check. */
object Suppression {

    private const val KEY = "\"ReferenceEquality\""
    private val ANNOTATIONS = setOf("SuppressWarnings", "java.lang.SuppressWarnings")

    fun covers(path: TreePath): Boolean = path.any { tree -> modifiersOf(tree)?.annotations.orEmpty().any(::isMark) }

    private fun modifiersOf(tree: Tree): ModifiersTree? =
        when (tree) {
            is ClassTree -> tree.modifiers
            is MethodTree -> tree.modifiers
            is VariableTree -> tree.modifiers
            else -> null
        }

    private fun isMark(annotation: AnnotationTree): Boolean =
        annotation.annotationType.toString() in ANNOTATIONS && KEY in annotation.arguments.toString()
}
