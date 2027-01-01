package rook.checker

import java.net.URI
import javax.tools.Diagnostic
import javax.tools.DiagnosticCollector
import javax.tools.JavaFileObject
import javax.tools.SimpleJavaFileObject
import javax.tools.ToolProvider

/** Compiles sources with the checker, as a module of Rook is. */
object TestCompiler {

    /** The errors of [sources], each with its line. */
    fun errors(vararg sources: String, shape: Boolean = false, api: Boolean = false): List<String> {
        val diagnostics = DiagnosticCollector<JavaFileObject>()
        val options =
            listOf(
                "-proc:none",
                "-implicit:none",
                "-Xplugin:RookChecker" + (if (shape) " shape" else "") + if (api) " api" else "",
                "-processorpath",
                System.getProperty("java.class.path"),
                "-d",
                System.getProperty("java.io.tmpdir"),
            )
        val files = sources.map(::Source)
        ToolProvider.getSystemJavaCompiler().getTask(null, null, diagnostics, options, null, files).call()
        return diagnostics.diagnostics
            .filter { it.kind == Diagnostic.Kind.ERROR }
            .map { "${it.lineNumber}: ${it.getMessage(null)}" }
    }

    private class Source(private val text: String) :
        SimpleJavaFileObject(URI.create("string:///${path(text)}.java"), JavaFileObject.Kind.SOURCE) {

        override fun getCharContent(ignoreEncodingErrors: Boolean): CharSequence = text
    }

    private fun path(text: String): String {
        val packageName = Regex("package ([\\w.]+);").find(text)?.groupValues?.get(1)
        val type = Regex("(?:class|record|interface) (\\w+)").find(text)!!.groupValues[1]
        return listOfNotNull(packageName, type).joinToString("/") { it.replace('.', '/') }
    }
}
