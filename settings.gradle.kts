plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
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

// Built only on the operator's machine: it compiles against a local L2J Mobius checkout (GPLv3), never published.
if (providers.gradleProperty("mobiusEssenceDir").isPresent) {
    include(":nx-gs-mobius-essence")
}
