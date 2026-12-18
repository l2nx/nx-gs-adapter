plugins {
    id("l2-protocol.conventions")
}

description = "Lineage 2 game protocol of the High Five client (protocol 267 to 273): packet records and keys of both sides"

dependencies {
    api(project(":l2-protocol-codec"))

    testImplementation(testFixtures(project(":l2-protocol-codec")))
}
