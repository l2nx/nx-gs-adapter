plugins {
    id("l2-protocol.conventions")
}

description = "Lineage 2 game protocol of the Essence 557 client: packet records and keys of both sides"

dependencies {
    api(project(":l2-protocol-codec"))

    testImplementation(testFixtures(project(":l2-protocol-codec")))
}
