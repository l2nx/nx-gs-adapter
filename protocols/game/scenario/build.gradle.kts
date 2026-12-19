plugins {
    id("l2-protocol.conventions")
}

description = "How platform commands are played through client packets: the contract every game protocol's mapper implements"

dependencies {
    api(project(":nx-gs-adapter-api"))
    api(libs.jspecify)
}
