plugins {
    id("java")
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://repo.spring.io/milestone") }
}

val testcontainersVersion = "1.19.7"

dependencies {
    implementation("jakarta.annotation:jakarta.annotation-api:3.0.0")
    implementation("org.springframework.boot:spring-boot-starter:4.1.0-M4")
    implementation("org.springframework:spring-context:7.0.6")
    implementation("org.springframework:spring-beans:7.0.6")
    implementation(project(":queue-framework-core"))
    implementation("org.jdbi:jdbi3-core:3.49.6")
    implementation("jakarta.inject:jakarta.inject-api:2.0.1")

    testImplementation(platform("org.springframework.boot:spring-boot-dependencies:3.4.0"))
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.assertj:assertj-core:3.27.7")
    testImplementation("com.zaxxer:HikariCP:5.1.0")
    testImplementation("org.mockito:mockito-core:5.23.0")
    testImplementation("org.postgresql:postgresql:42.7.3")
    testImplementation("org.testcontainers:junit-jupiter:$testcontainersVersion")
    testImplementation("org.testcontainers:postgresql:$testcontainersVersion")
}

tasks.test {
    useJUnitPlatform()
}