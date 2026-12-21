pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "nx-gs-adapter"

include(
    ":nx-gs-log",
    ":nx-gs-commons",
    ":nx-gs-adapter-api",
    ":nx-gs-kafka",
    ":nx-gs-adapter-core",
    ":nx-gs-db-sync-core",
    ":nx-gs-runtime-sync-core",
    ":nx-gs-gd-sync-core",
    ":nx-gs-db-migrations",
    ":nx-gs-db-migrator-liquibase5",
)

// The folders repeat their last segment (packet) and Gradle confuses projects of one group and name, so a protocol
// project is named after its artifact.
mapOf(
    "l2-protocol-codec" to "protocols/codec",
    "l2-protocol-login-c621-packet" to "protocols/login/c621/packet",
    "l2-protocol-game-p267-packet" to "protocols/game/p267/packet",
    "l2-protocol-game-p557-packet" to "protocols/game/p557/packet",
    "l2-protocol-game-p557-mapper" to "protocols/game/p557/mapper",
    "l2-protocol-game-html" to "protocols/game/html",
    "l2-protocol-game-scenario" to "protocols/game/scenario",
).forEach { (name, dir) ->
    include(":$name")
    project(":$name").projectDir = file(dir)
}
