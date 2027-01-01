package rook.minecraft

object PaperNetty {

    val releases =
        mapOf(
            "1.21.11" to "4.2.7.Final",
            "26.1.2" to "4.2.7.Final",
            "26.2" to "4.2.15.Final",
            "26.3" to "4.2.16.Final",
            "26.4" to "4.2.19.Final",
        )

    private val modules =
        listOf(
            "netty-buffer",
            "netty-codec-base",
            "netty-codec-compression",
            "netty-codec-haproxy",
            "netty-codec-http",
            "netty-common",
            "netty-handler",
            "netty-resolver",
            "netty-transport",
            "netty-transport-classes-epoll",
            "netty-transport-classes-kqueue",
            "netty-transport-native-unix-common",
        )

    fun coordinates(version: String): List<String> = modules.map { "io.netty:$it:$version" }
}
