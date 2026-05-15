plugins {
    `java-library`
    application
}

description = "Spring Boot 3 MVC demo with Inso ELS auto-configuration."

application {
    mainClass.set("example.SpringBootApp")
}

dependencies {
    implementation(project(":els-spring-boot-starter"))
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.actuator)
}
