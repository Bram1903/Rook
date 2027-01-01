package rook.checker.word

import com.sun.source.tree.ClassTree
import com.sun.source.tree.CompilationUnitTree
import com.sun.source.tree.MethodTree
import com.sun.source.tree.Tree
import com.sun.source.tree.VariableTree
import com.sun.source.util.TreePathScanner
import rook.checker.Reporter

class WordScanner(private val unit: CompilationUnitTree, private val reporter: Reporter) :
    TreePathScanner<Unit?, Unit?>() {

    fun scan() {
        unit.packageName?.let { checkName(it.toString(), unit) }
        scan(unit, null)
        unit.sourceFile.getCharContent(true).lineSequence().forEachIndexed { index, line ->
            val problem = commentIn(line)?.let(BannedWords::problemIn)
            if (problem != null) {
                reporter.error("comment on line ${index + 1}: $problem", unit)
            }
        }
    }

    override fun visitClass(tree: ClassTree, unused: Unit?): Unit? {
        checkName(tree.simpleName, tree)
        return super.visitClass(tree, null)
    }

    override fun visitMethod(tree: MethodTree, unused: Unit?): Unit? {
        val isOverride = tree.modifiers.annotations.any { it.annotationType.toString() == "Override" }
        if (!isOverride) {
            checkName(tree.name, tree)
        }
        return super.visitMethod(tree, null)
    }

    override fun visitVariable(tree: VariableTree, unused: Unit?): Unit? {
        checkName(tree.name, tree)
        return super.visitVariable(tree, null)
    }

    private fun checkName(name: CharSequence, tree: Tree) {
        BannedWords.problemIn(name)?.let { reporter.error("$name: $it", tree) }
    }

    private fun commentIn(line: String): String? {
        val text = line.trim()
        return when {
            text.startsWith("*") || text.startsWith("/*") || text.startsWith("//") -> text
            " // " in text -> text.substring(text.indexOf(" // "))
            else -> null
        }
    }
}
