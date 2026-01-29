import org.jetbrains.dokka.gradle.DokkaTask

plugins {
    kotlin("jvm") version "2.2.20"
    id("java-library")
    id("maven-publish")
    id("signing")
    id("org.jetbrains.dokka") version "1.9.20"
    id("io.github.gradle-nexus.publish-plugin") version "2.0.0"
}

group = project.findProperty("GROUP") as String? ?: "org.asado.tools"
version = project.findProperty("VERSION_NAME") as String? ?: "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Used by production code (TempGitExtension) to access JUnit 5 extension APIs
    implementation("org.junit.jupiter:junit-jupiter-api:5.14.1")
    implementation("org.eclipse.jgit:org.eclipse.jgit:7.3.0.202506031305-r")
    implementation("com.github.javafaker:javafaker:1.0.2")

    // Test dependencies
    testImplementation(kotlin("test"))
    testImplementation("org.junit.platform:junit-platform-testkit:1.14.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.14.1")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(17)
}

// --- Publishing configuration for Maven Central (OSSRH) ---
val artifactName = project.findProperty("POM_ARTIFACT_ID") as String? ?: project.name
val artifactDescription = project.findProperty("POM_DESCRIPTION") as String? ?: "Temporary Git utilities and JUnit 5 extensions for Git-based tests"
val projectUrl = project.findProperty("POM_URL") as String? ?: "https://example.com/REPLACE_WITH_PROJECT_URL"
val scmUrl = project.findProperty("POM_SCM_URL") as String? ?: "https://example.com/REPLACE_WITH_REPO"
val scmConnection = project.findProperty("POM_SCM_CONNECTION") as String? ?: "scm:git:https://example.com/REPLACE_WITH_REPO.git"
val scmDevConnection = project.findProperty("POM_SCM_DEV_CONNECTION") as String? ?: scmConnection
val licenseName = project.findProperty("POM_LICENSE_NAME") as String? ?: "The Apache License, Version 2.0"
val licenseUrl = project.findProperty("POM_LICENSE_URL") as String? ?: "https://www.apache.org/licenses/LICENSE-2.0.txt"
val developerId = project.findProperty("POM_DEVELOPER_ID") as String? ?: "your-id"
val developerName = project.findProperty("POM_DEVELOPER_NAME") as String? ?: "Your Name"
val developerEmail = project.findProperty("POM_DEVELOPER_EMAIL") as String? ?: "you@example.com"

// Sources and Javadoc (Dokka) jars
val dokkaJavadoc by tasks.existing(DokkaTask::class)

val javadocJar by tasks.registering(Jar::class) {
    dependsOn(dokkaJavadoc)
    from(dokkaJavadoc.flatMap { it.outputDirectory })
    archiveClassifier.set("javadoc")
}

java {
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = project.group.toString()
            artifactId = artifactName
            version = project.version.toString()

            from(components["java"])
            artifact(tasks.named("sourcesJar"))
            artifact(javadocJar)

            pom {
                name.set((project.findProperty("POM_NAME") as String?) ?: artifactName)
                description.set(artifactDescription)
                url.set(projectUrl)
                licenses {
                    license {
                        name.set(licenseName)
                        url.set(licenseUrl)
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set(developerId)
                        name.set(developerName)
                        email.set(developerEmail)
                    }
                }
                scm {
                    url.set(scmUrl)
                    connection.set(scmConnection)
                    developerConnection.set(scmDevConnection)
                }
            }
        }
    }
}

signing {
    val signingKey = findProperty("SIGNING_KEY") as String?
    val signingPassword = findProperty("SIGNING_PASSWORD") as String?
    val isSnapshot = version.toString().endsWith("-SNAPSHOT")

    if (isSnapshot) {
        isRequired = false
        logger.lifecycle("Signing disabled for SNAPSHOT builds.")
    } else {
        require(!signingKey.isNullOrBlank()) {
            "Missing SIGNING_KEY for release build. Provide SIGNING_KEY and SIGNING_PASSWORD (if any)."
        }
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(publishing.publications)
        isRequired = true
    }
}

nexusPublishing {
    repositories {
        sonatype {
            // If your OSSRH account uses s01 (most newer accounts), these endpoints are correct.
            // If not, you can comment these out to use the default (oss.sonatype.org).
            nexusUrl.set(uri("https://s01.oss.sonatype.org/service/local/"))
            snapshotRepositoryUrl.set(uri("https://s01.oss.sonatype.org/content/repositories/snapshots/"))

            stagingProfileId.set(findProperty("SONATYPE_STAGING_PROFILE_ID") as String?) // optional with new API
            username.set(findProperty("OSSRH_USERNAME") as String?)
            password.set(findProperty("OSSRH_PASSWORD") as String?)
        }
    }
}
