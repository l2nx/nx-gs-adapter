import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    `java-library`
    `maven-publish`
    signing
}

val libs = versionCatalogs.named("libs")

// The protocol modules release together under one protocols/vX.Y.Z tag and pin each other by this fallback; the
// publish workflow refuses a tag that differs from it.
version = findProperty("l2-protocol.version") as String? ?: "2.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withSourcesJar()
    withJavadocJar()
}

// Game server hosts load these modules in-process, and they run on Java 23.
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:-missing", "-quiet")
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(libs.findLibrary("lombok").get())
    annotationProcessor(libs.findLibrary("lombok").get())

    testImplementation(platform(libs.findLibrary("junit6-bom").get()))
    testImplementation(libs.findLibrary("junit6-jupiter").get())
    testImplementation(libs.findLibrary("assertj-core").get())
    testRuntimeOnly(libs.findLibrary("junit-platform-launcher").get())
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
    systemProperty("io.netty.leakDetection.level", "paranoid")
    // CI keeps only the console: a failure must carry its message, causes and stack, not just class and line.
    testLogging {
        events(TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }
}

publishing {
    repositories {
        maven {
            name = "l2nxOss"
            url = uri("https://artifacts.l2nx.online/repository/maven-oss/")
            credentials(PasswordCredentials::class)
        }
    }
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])

            pom {
                name = project.name
                description = providers.provider { project.description }
                url = "https://github.com/l2nx/nx-gs-adapter"

                licenses {
                    license {
                        name = "The Apache License, Version 2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                    }
                    if (fileTree("src/main").any { "SPDX-License-Identifier: MIT" in it.readText() }) {
                        license {
                            name = "The MIT License"
                            url = "https://opensource.org/license/mit"
                        }
                    }
                }

                developers {
                    developer {
                        id = "l2nx"
                        name = "L2NX contributors"
                        url = "https://github.com/l2nx"
                    }
                }

                scm {
                    connection = "scm:git:git://github.com/l2nx/nx-gs-adapter.git"
                    developerConnection = "scm:git:ssh://github.com:l2nx/nx-gs-adapter.git"
                    url = "https://github.com/l2nx/nx-gs-adapter"
                }
            }
        }
    }
}

signing {
    val signingKey = findProperty("signingKey") as String?
    val signingPassword = findProperty("signingPassword") as String?
    if (signingKey != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
    }
    // CI publishes the releases, so it refuses an unsigned one; a local publish may go unsigned.
    isRequired = providers.environmentVariable("CI").isPresent
    sign(publishing.publications["maven"])
}
