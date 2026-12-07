plugins {
    java
}

val mobiusDir = file(providers.gradleProperty("mobiusEssenceDir").get())
val mobiusCommit = property("mobius.commit") as String

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(27)) }
}

repositories {
    mavenCentral()
}

sourceSets {
    create("mobius") {
        java.setSrcDirs(listOf(mobiusDir.resolve("java")))
    }
}

val mobiusLibs = fileTree(mobiusDir.resolve("dist/libs")) { include("*.jar"); exclude("*-sources.jar") }

dependencies {
    "mobiusImplementation"(mobiusLibs)

    implementation(sourceSets["mobius"].output)
    implementation(mobiusLibs)
    implementation(project(":nx-gs-adapter-api"))
    implementation(project(":nx-gs-gd-sync-core"))
    implementation(project(":nx-gs-kafka"))
    implementation(project(":nx-gs-adapter-core"))
    implementation(libs.gson)
    implementation(libs.kafka.clients)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.kafka)
}

tasks.named<JavaCompile>("compileMobiusJava") {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-nowarn")
}

val verifyMobiusCommit by tasks.registering {
    val dir = mobiusDir
    val expected = mobiusCommit
    doLast {
        val head = providers.exec { commandLine("git", "-C", dir.path, "rev-parse", "HEAD") }
            .standardOutput.asText.get().trim()
        check(head.startsWith(expected)) { "Mobius checkout $dir is at $head, the module is pinned to $expected" }
    }
}
tasks.named("compileJava") { dependsOn(verifyMobiusCommit) }

val essenceClientDir = providers.gradleProperty("essenceClientDir")

tasks.test {
    useJUnitPlatform()
    workingDir = mobiusDir.resolve("dist/game")
    maxHeapSize = "4g"
    // The display tests read the official client's system directory; queried at execution, so only a test run
    // needs the property.
    inputs.property("essenceClientDir", essenceClientDir)
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-DessenceClientDir=${essenceClientDir.get()}") })
}

// ./gradlew :nx-gs-mobius-essence:exportEssenceCatalog --args="--dry-run <dir> --client en=<system>/eu"
tasks.register<JavaExec>("exportEssenceCatalog") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("app.l2nx.gs.mobius.essence.export.EssenceCatalogExport")
    workingDir = mobiusDir.resolve("dist/game")
    maxHeapSize = "4g"
}
