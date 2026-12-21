plugins {
    id("l2-protocol.conventions")
}

description = "Platform commands played through the packets of the Essence 557 client"

dependencies {
    api(project(":l2-protocol-game-scenario"))
    implementation(project(":l2-protocol-game-html"))
    implementation(project(":l2-protocol-game-p557-packet"))
}
