import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.0.21"
    kotlin("plugin.serialization") version "2.0.21"
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "ru.kozhanov"
version = "1.0.0"

val kotlinVersion = "2.0.21"
val ktorVersion = "3.0.1"
val logbackVersion = "1.5.7"
val micrometerVersion = "1.13.3"
val hikariVersion = "5.1.0"
val postgresVersion = "42.7.4"
val kotestVersion = "5.9.1"
val junitVersion = "5.10.2"

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform("io.ktor:ktor-bom:$ktorVersion"))

    implementation("io.ktor:ktor-server-netty-jvm")
    implementation("io.ktor:ktor-server-core-jvm")
    implementation("io.ktor:ktor-server-call-logging-jvm")
    implementation("io.ktor:ktor-server-content-negotiation-jvm")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm")


    implementation("io.ktor:ktor-server-metrics-micrometer-jvm")
    implementation("io.micrometer:micrometer-registry-prometheus:$micrometerVersion")


    implementation("com.zaxxer:HikariCP:$hikariVersion")
    implementation("org.postgresql:postgresql:$postgresVersion")


    implementation("ch.qos.logback:logback-classic:$logbackVersion")


    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")


    testImplementation("io.ktor:ktor-server-test-host-jvm")
    testImplementation("io.kotest:kotest-assertions-core:$kotestVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
}

kotlin {
    jvmToolchain(21)
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
    }
}

tasks.test {
    useJUnitPlatform()
}

application {
    mainClass.set("io.ktor.server.netty.EngineMain")
    applicationDefaultJvmArgs = listOf(
        "-Xms512m",
        "-Xmx512m",
        "-XX:+AlwaysPreTouch",
        "-Djava.net.preferIPv4Stack=true"
    )
}


tasks.shadowJar {
    archiveBaseName.set("app")
    archiveVersion.set("")
    archiveClassifier.set("")
    mergeServiceFiles()
    manifest {
        attributes["Main-Class"] = "io.ktor.server.netty.EngineMain"
    }
}


tasks.build {
    dependsOn(tasks.shadowJar)
}