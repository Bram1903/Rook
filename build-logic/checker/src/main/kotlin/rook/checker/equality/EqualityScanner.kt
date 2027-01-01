package rook.checker.equality

import com.sun.source.tree.BinaryTree
import com.sun.source.tree.NewClassTree
import com.sun.source.tree.Tree
import com.sun.source.util.TreePath
import com.sun.source.util.TreePathScanner
import com.sun.source.util.Trees
import javax.lang.model.element.TypeElement
import javax.lang.model.type.DeclaredType
import javax.lang.model.type.TypeKind
import javax.lang.model.type.TypeMirror
import rook.checker.Reporter

class EqualityScanner(private val trees: Trees, private val values: ValueTypes, private val reporter: Reporter) :
    TreePathScanner<Unit?, Unit?>() {

    override fun visitBinary(tree: BinaryTree, unused: Unit?): Unit? {
        val operator = OPERATORS[tree.kind]
        val operands = listOfNotNull(typeOf(tree.leftOperand), typeOf(tree.rightOperand))
        if (operator != null && operands.size == 2 && operands.none { it.kind == TypeKind.NULL }) {
            operands.firstOrNull(values::isValue)?.let {
                report("${nameOf(it)} is compared by value, use equals instead of $operator", tree)
            }
        }
        return super.visitBinary(tree, null)
    }

    override fun visitNewClass(tree: NewClassTree, unused: Unit?): Unit? {
        val key = identityKey(typeOf(tree))
        if (key != null && values.isValue(key)) {
            report("${nameOf(key)} is compared by value, use HashMap instead of IdentityHashMap", tree)
        }
        return super.visitNewClass(tree, null)
    }

    private fun identityKey(type: TypeMirror?): TypeMirror? {
        val element = (type as? DeclaredType)?.asElement() as? TypeElement ?: return null
        val isIdentityMap = element.qualifiedName.contentEquals("java.util.IdentityHashMap")
        return if (isIdentityMap) type.typeArguments.firstOrNull() else null
    }

    private fun typeOf(tree: Tree): TypeMirror? = trees.getTypeMirror(TreePath(currentPath, tree))

    private fun nameOf(type: TypeMirror): String = (type as DeclaredType).asElement().simpleName.toString()

    private fun report(message: String, tree: Tree) {
        if (!Suppression.covers(currentPath)) {
            reporter.error(message, tree)
        }
    }

    private companion object {
        val OPERATORS = mapOf(Tree.Kind.EQUAL_TO to "==", Tree.Kind.NOT_EQUAL_TO to "!=")
    }
}
