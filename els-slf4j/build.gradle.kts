plugins {
    `java-library`
}

description = "Inso ELS — SLF4J / Logback appender"
ext["pomDescription"] = "Logback appender for Inso ELS: routes SLF4J / Logback log events to ELS with MDC enrichment and log-level mapping."

dependencies {
    api(project(":els-core"))
    api(libs.slf4j.api)
    implementation(libs.logback.classic)

    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertj)
}
