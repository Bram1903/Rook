package rook.checker.api

import com.sun.source.tree.ClassTree
import com.sun.source.tree.CompilationUnitTree
import com.sun.source.tree.IdentifierTree
import com.sun.source.tree.MethodTree
import com.sun.source.tree.Tree
import com.sun.source.tree.VariableTree
import com.sun.source.util.TreePath
import com.sun.source.util.TreePathScanner
import com.sun.source.util.Trees
import javax.lang.model.element.Element
import javax.lang.model.element.Modifier
import rook.checker.Reporter

/** Finds a stable part of the API that needs an experimental type, which would change with it. */
class StableScanner(private val trees: Trees, private val reporter: Reporter) : TreePathScanner<Unit?, Unit?>() {

    override fun visitCompilationUnit(tree: CompilationUnitTree, unused: Unit?): Unit? =
        if (tree.packageName.toString().endsWith(".internal")) null else scan(tree.typeDecls, null)

    override fun visitClass(tree: ClassTree, unused: Unit?): Unit? {
        if (isStable()) {
            check(tree.simpleName, listOfNotNull(tree.extendsClause) + tree.implementsClause + tree.typeParameters)
            scan(tree.members, null)
        }
        return null
    }

    override fun visitMethod(tree: MethodTree, unused: Unit?): Unit? {
        if (isStable()) {
            val parameters = tree.parameters.map { it.type }
            check(tree.name, listOfNotNull(tree.returnType) + parameters + tree.throws + tree.typeParameters)
        }
        return null
    }

    override fun visitVariable(tree: VariableTree, unused: Unit?): Unit? {
        if (isStable()) {
            check(tree.name, listOfNotNull(tree.type))
        }
        return null
    }

    private fun isStable(): Boolean {
        val element = trees.getElement(currentPath) ?: return false
        return element.modifiers.any { it in VISIBLE } && !isExperimental(element)
    }

    private fun check(name: CharSequence, signature: List<Tree>) {
        val path = currentPath
        val types =
            object : TreePathScanner<Unit?, Unit?>() {
                override fun visitIdentifier(tree: IdentifierTree, unused: Unit?): Unit? {
                    if (trees.getElement(currentPath)?.let(::isExperimental) == true) {
                        reporter.error("$name: ${tree.name} is experimental, so what uses it is too", tree)
                    }
                    return null
                }
            }
        signature.forEach { types.scan(TreePath(path, it), null) }
    }

    private companion object {
        const val EXPERIMENTAL = "org.jetbrains.annotations.ApiStatus.Experimental"
        val VISIBLE = setOf(Modifier.PUBLIC, Modifier.PROTECTED)

        fun isExperimental(element: Element): Boolean =
            element.annotationMirrors.any { it.annotationType.toString() == EXPERIMENTAL }
    }
}
