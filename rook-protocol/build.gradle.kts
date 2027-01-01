plugins {
    id("rook.java")
}

description = "Reads, changes and sends the packets of a Paper server's players."

dependencies {
    compileOnly(libs.jspecify)
    compileOnly(libs.paper.api)
    compileOnly(libs.netty.all)
    compileOnly(libs.log4j.api)
    compileOnly(libs.viaversion.api)

    testImplementation(libs.netty.all)
    testImplementation(libs.paper.api)
}
