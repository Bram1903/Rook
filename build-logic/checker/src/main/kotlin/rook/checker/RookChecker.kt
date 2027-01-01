package rook.checker

import com.sun.source.util.JavacTask
import com.sun.source.util.Plugin
import com.sun.source.util.TaskEvent
import com.sun.source.util.TaskListener
import com.sun.source.util.Trees
import rook.checker.api.StableScanner
import rook.checker.equality.EqualityScanner
import rook.checker.equality.ValueTypes
import rook.checker.shape.ShapeScanner
import rook.checker.word.WordScanner

class RookChecker : Plugin {

    override fun getName(): String = "RookChecker"

    override fun init(task: JavacTask, vararg args: String) {
        val trees = Trees.instance(task)
        val values = ValueTypes(task.elements)
        val checksShape = "shape" in args
        val checksApi = "api" in args
        task.addTaskListener(
            object : TaskListener {
                override fun finished(event: TaskEvent) {
                    val unit = event.compilationUnit ?: return
                    val reporter = Reporter(trees, unit)
                    when (event.kind) {
                        TaskEvent.Kind.PARSE -> {
                            WordScanner(unit, reporter).scan()
                            if (checksShape) {
                                ShapeScanner(reporter).scan(unit, null)
                            }
                        }
                        TaskEvent.Kind.ANALYZE -> {
                            EqualityScanner(trees, values, reporter).scan(unit, null)
                            if (checksApi) {
                                StableScanner(trees, reporter).scan(unit, null)
                            }
                        }
                        else -> {}
                    }
                }
            }
        )
    }
}
