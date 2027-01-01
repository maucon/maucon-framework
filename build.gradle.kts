plugins {
    kotlin("jvm") version "2.5.0"
    `java-library`
    `maven-publish`
}

group = "de.maucon"
version = "3.0.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("reflect"))
    implementation("io.github.classgraph:classgraph:6.0.4")
    api("org.slf4j:slf4j-api:2.0.20")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    testImplementation(kotlin("test"))
    testImplementation("ch.qos.logback:logback-classic:1.6.10")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(25)
}

tasks.register("printVersion") {
    doLast {
        println(version)
    }
}

tasks.register<Jar>("sourcesJar") {
    archiveClassifier.set("sources")
    from(sourceSets.main.get().allSource)
}

publishing {
    publications {
        create<MavenPublication>("gpr") {
            from(components["java"])

            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            artifact(tasks["sourcesJar"])

            pom {
                name.set("maucon-framework")
                description.set(
                    "Lightweight Kotlin/JVM framework for dependency injection, command and query handling, " +
                            "event publishing, and repository stereotypes."
                )
                url.set("https://github.com/maucon/maucon-framework")

                licenses {
                    license {
                        name.set("GNU General Public License v3.0")
                        url.set("https://www.gnu.org/licenses/gpl-3.0.html")
                    }
                }

                developers {
                    developer {
                        id.set("maucon")
                        name.set("maucon")
                        url.set("https://github.com/maucon")
                    }
                }

                scm {
                    connection.set("scm:git:https://github.com/maucon/maucon-framework.git")
                    developerConnection.set("scm:git:ssh://git@github.com/maucon/maucon-framework.git")
                    url.set("https://github.com/maucon/maucon-framework")
                }
            }
        }
    }

    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/maucon/maucon-framework")

            credentials {
                username = "maucon"
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}
