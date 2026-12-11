plugins {
    `java-library`
    `maven-publish`
    signing
}

version = findProperty("${project.name}.version") as String? ?: "0.10.1"

java {
    withSourcesJar()
    withJavadocJar()
}

// Resource-only jar; the release level only sets the JVM attribute consumers resolve against.
tasks.withType<JavaCompile> {
    options.release.set(8)
}

repositories {
    mavenCentral()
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
            artifactId = "nx-gs-db-migrations"

            pom {
                name.set("nx-gs-db-migrations")
                description.set("Liquibase changelog of the adapter-owned l2nx_* tables in the game-server database")
                url.set("https://github.com/l2nx/nx-gs-adapter")

                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }

                developers {
                    developer {
                        id.set("n1rmata")
                        name.set("Kiryl Valiushka")
                        email.set("kiryl.valiushka@gmail.com")
                    }
                }

                scm {
                    connection.set("scm:git:git://github.com/l2nx/nx-gs-adapter.git")
                    developerConnection.set("scm:git:ssh://github.com:l2nx/nx-gs-adapter.git")
                    url.set("https://github.com/l2nx/nx-gs-adapter")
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
    isRequired = signingKey != null
    sign(publishing.publications["maven"])
}
