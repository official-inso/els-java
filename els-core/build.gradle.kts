plugins {
    `java-library`
}

description = "Inso ELS — core SDK"

ext["pomDescription"] = "High-performance Java SDK for ELS (Error Logs Service). Async batching, retry, disk buffering, zero runtime dependencies."

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertj)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.wiremock)
}
