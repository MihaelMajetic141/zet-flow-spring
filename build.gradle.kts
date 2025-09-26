plugins {
    kotlin("jvm") version "1.9.25"
    kotlin("plugin.serialization") version "1.9.25"
    kotlin("plugin.spring") version "1.9.25"
    id("org.springframework.boot") version "3.5.4"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "hr"
version = "0.0.1-SNAPSHOT"
description = "zet-live-spring"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
//    implementation("org.springframework.boot:spring-boot-starter")
//    implementation("org.jetbrains.kotlin:kotlin-reflect")
//    testImplementation("org.springframework.boot:spring-boot-starter-test")
//    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
//    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
//
//    implementation("org.springframework.boot:spring-boot-starter-web")
//
//    implementation("com.google.transit:gtfs-realtime-bindings:0.0.4")
//    implementation("com.opencsv:opencsv:5.12.0")
//    implementation("com.google.protobuf:protobuf-java:3.25.5") // For GTFS bindings
//
//    implementation("org.springframework:spring-web:6.2.9")
//    implementation("org.springframework:spring-websocket:6.2.9")
//    // https://mvnrepository.com/artifact/org.jetbrains.kotlinx/kotlinx-serialization-json-jvm
//    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.7.3")
//    implementation(group = "org.mobilitydata", name = "gtfs-realtime-bindings", version = "0.0.8")
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-websocket") // Replaces individual spring-web, spring-websocket
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3") // Use -json (not -json-jvm explicitly)
    implementation("org.mobilitydata:gtfs-realtime-bindings:0.0.8") // Keep only this GTFS binding
    implementation("com.google.protobuf:protobuf-java:3.25.5")
    implementation("com.opencsv:opencsv:5.12.0") // Align with your working version
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}


kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}
