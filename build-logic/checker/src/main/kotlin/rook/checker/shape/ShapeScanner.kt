package rook.checker.shape

import com.sun.source.tree.ClassTree
import com.sun.source.tree.MethodTree
import com.sun.source.tree.Tree
import com.sun.source.tree.VariableTree
import com.sun.source.util.TreePathScanner
import javax.lang.model.element.Modifier
import rook.checker.Reporter

class ShapeScanner(private val reporter: Reporter) : TreePathScanner<Unit?, Unit?>() {

    override fun visitClass(tree: ClassTree, unused: Unit?): Unit? {
        var previous = FieldOrder.CONSTANT
        var belowMethod = false
        for (member in tree.members) {
            if (member is MethodTree) {
                belowMethod = true
            } else if (member is VariableTree && !isComponent(tree, member)) {
                val order = FieldOrder.of(member.modifiers.flags)
                if (belowMethod) {
                    reporter.error("${member.name}: fields go above methods", member)
                } else if (order < previous) {
                    reporter.error("${member.name}: order fields as constants, final, other", member)
                }
                previous = order
            }
        }
        return super.visitClass(tree, null)
    }

    override fun visitMethod(tree: MethodTree, unused: Unit?): Unit? {
        val isConstructor = tree.returnType == null
        if (!isConstructor && tree.parameters.size > MAX_PARAMETERS) {
            reporter.error("${tree.name}: at most $MAX_PARAMETERS parameters", tree)
        }
        val branches = Branches().apply { scan(tree.body, 0) }
        if (branches.deepest > MAX_DEPTH) {
            reporter.error("${tree.name}: at most $MAX_DEPTH levels of if and loops", tree)
        }
        if (branches.count > MAX_BRANCHES) {
            reporter.error("${tree.name}: at most $MAX_BRANCHES ifs and loops in a method", tree)
        }
        return super.visitMethod(tree, null)
    }

    private fun isComponent(type: ClassTree, field: VariableTree): Boolean =
        when (type.kind) {
            Tree.Kind.RECORD -> Modifier.STATIC !in field.modifiers.flags
            Tree.Kind.ENUM -> type.simpleName.contentEquals(field.type?.toString().orEmpty())
            else -> false
        }

    private companion object {
        const val MAX_PARAMETERS = 7
        const val MAX_DEPTH = 3
        const val MAX_BRANCHES = 10
    }
}
