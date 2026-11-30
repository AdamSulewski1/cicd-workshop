plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    application
    id("com.google.cloud.tools.jib") version "3.5.4"
}

group = "org.myproject"
version = "1.0.2"

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform("io.ktor:ktor-bom:3.6.2"))
    implementation("io.ktor:ktor-server-core")
    implementation("io.ktor:ktor-server-netty")
    implementation("io.ktor:ktor-server-content-negotiation")
    implementation("io.ktor:ktor-serialization-kotlinx-json")
    implementation("io.ktor:ktor-server-html-builder")
    implementation("io.ktor:ktor-server-status-pages")
    implementation("ch.qos.logback:logback-classic:1.6.8")

    testImplementation("io.ktor:ktor-server-test-host")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass = "org.myproject.MainKt"
}

tasks.test {
    useJUnitPlatform()
}

jib {
    from {
        image = "eclipse-temurin:17-jre"
    }
    to {
        image = "ghcr.io/adamsulewski1/cicd-workshop:$version"
    }
    container {
        mainClass = "org.myproject.MainKt"
        ports = listOf("8080")
        jvmFlags = listOf("-XX:MaxRAMPercentage=75")
        environment = mapOf("APP_VERSION" to version.toString())
        labels.set(mapOf("org.opencontainers.image.source" to "https://github.com/adamsulewski1/cicd-workshop"))
        user = "10001"
    }
}