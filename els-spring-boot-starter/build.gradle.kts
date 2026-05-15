plugins {
    `java-library`
}

description = "Inso ELS — Spring Boot 3 starter"
ext["pomDescription"] = "Spring Boot 3 starter for Inso ELS: auto-configuration, MVC exception resolver, Actuator health indicator, @ConfigurationProperties binding."

dependencies {
    api(project(":els-core"))

    compileOnly(libs.spring.boot.autoconfigure)
    compileOnly(libs.spring.boot.starter.web)
    compileOnly(libs.spring.boot.starter.actuator)

    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertj)
    testImplementation(libs.spring.boot.starter.web)
    testImplementation(libs.spring.boot.starter.actuator)
    testImplementation(libs.spring.boot.starter.test) {
        exclude(group = "org.junit.vintage", module = "junit-vintage-engine")
    }
}
