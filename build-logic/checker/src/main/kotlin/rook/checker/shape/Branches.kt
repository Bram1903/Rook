package rook.checker.shape

import com.sun.source.tree.ClassTree
import com.sun.source.tree.DoWhileLoopTree
import com.sun.source.tree.EnhancedForLoopTree
import com.sun.source.tree.ForLoopTree
import com.sun.source.tree.IfTree
import com.sun.source.tree.LambdaExpressionTree
import com.sun.source.tree.StatementTree
import com.sun.source.tree.WhileLoopTree
import com.sun.source.util.TreeScanner

/** The ifs and loops of one method. A lambda starts at its own first level, as the row of a table does. */
class Branches : TreeScanner<Unit?, Int>() {

    var count = 0
        private set

    var deepest = 0
        private set

    override fun visitIf(tree: IfTree, level: Int): Unit? {
        enter(tree.thenStatement, level)
        val otherwise = tree.elseStatement
        return scan(otherwise, if (otherwise is IfTree) level else level + 1)
    }

    override fun visitForLoop(tree: ForLoopTree, level: Int): Unit? = enter(tree.statement, level)

    override fun visitEnhancedForLoop(tree: EnhancedForLoopTree, level: Int): Unit? = enter(tree.statement, level)

    override fun visitWhileLoop(tree: WhileLoopTree, level: Int): Unit? = enter(tree.statement, level)

    override fun visitDoWhileLoop(tree: DoWhileLoopTree, level: Int): Unit? = enter(tree.statement, level)

    override fun visitLambdaExpression(tree: LambdaExpressionTree, level: Int): Unit? =
        super.visitLambdaExpression(tree, 0)

    override fun visitClass(tree: ClassTree, level: Int): Unit? = null

    private fun enter(body: StatementTree, level: Int): Unit? {
        count++
        deepest = maxOf(deepest, level + 1)
        return scan(body, level + 1)
    }
}
