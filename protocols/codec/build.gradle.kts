plugins {
    id("l2-protocol.conventions")
    `java-test-fixtures`
}

description = "Lineage 2 wire codec: little-endian packet reader and writer, frames and cipher primitives over Netty buffers"

dependencies {
    api(libs.netty.buffer)

    testFixturesApi(platform(libs.junit6.bom))
    testFixturesApi(libs.junit6.jupiter)
    testFixturesImplementation(libs.junit.platform.launcher)
}
