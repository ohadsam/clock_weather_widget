plugins {
    kotlin("jvm") version "2.1.20"
    kotlin("plugin.serialization") version "2.1.20"
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(libs.serialization.json)
    testImplementation(kotlin("test"))
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
    // the repo-hygiene tests read docs, app sources/resources and workflows: declare them so edits there re-run the tests (and are never served from the cache)
    inputs.dir(rootProject.layout.projectDirectory.dir("app/src")).optional()
    inputs.dir(rootProject.layout.projectDirectory.dir("wear/src")).optional()
    inputs.dir(rootProject.layout.projectDirectory.dir("docs")).optional()
    inputs.dir(rootProject.layout.projectDirectory.dir(".github")).optional()
    inputs.files(rootProject.layout.projectDirectory.files("README.md", "AGENT.md", "CLAUDE.md", "app/build.gradle.kts", "wear/build.gradle.kts"))
    testLogging { events("failed"); showStandardStreams = false; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
