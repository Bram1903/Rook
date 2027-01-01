package rook.checker

import com.sun.source.tree.CompilationUnitTree
import com.sun.source.tree.Tree
import com.sun.source.util.Trees
import javax.tools.Diagnostic

class Reporter(private val trees: Trees, private val unit: CompilationUnitTree) {

    fun error(message: String, tree: Tree) {
        trees.printMessage(Diagnostic.Kind.ERROR, message, tree, unit)
    }
}
