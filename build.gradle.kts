plugins {
    kotlin("jvm") version "2.2.20"
}

group = "org.asado.tools"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Used by production code (TempGitExtension) to access JUnit 5 extension APIs
    implementation("org.junit.jupiter:junit-jupiter-api:5.14.1")
    implementation("org.eclipse.jgit:org.eclipse.jgit:7.3.0.202506031305-r")
    implementation("com.github.javafaker:javafaker:1.0.2")

    // Test dependencies
    implementation(kotlin("test"))
    testImplementation("org.junit.platform:junit-platform-testkit:1.14.1")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}