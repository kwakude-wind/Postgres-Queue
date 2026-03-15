plugins {
    id("java")
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val testcontainersVersion = "1.19.7"

dependencies {
    implementation("io.github.resilience4j:resilience4j-retry:2.3.0")
    implementation("org.jdbi:jdbi3-core:3.49.6")
    implementation("org.slf4j:slf4j-simple:2.0.12")

    testImplementation("org.assertj:assertj-core:3.27.7")
    testImplementation("com.zaxxer:HikariCP:5.1.0")
    testImplementation("org.mockito:mockito-core:5.23.0")
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.postgresql:postgresql:42.7.3")
    testImplementation("org.testcontainers:junit-jupiter:$testcontainersVersion")
    testImplementation("org.testcontainers:postgresql:$testcontainersVersion")
}

tasks.test {
    useJUnitPlatform()
}