plugins {
    id("l2-protocol.conventions")
}

description = "Lineage 2 login protocol revision c621: packet records, keys and the frame cipher of both sides"

dependencies {
    api(project(":l2-protocol-codec"))

    testImplementation(testFixtures(project(":l2-protocol-codec")))
}
