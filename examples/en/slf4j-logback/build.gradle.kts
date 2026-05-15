plugins {
    `java-library`
    application
}

description = "SLF4J / Logback appender example — routes logger calls to ELS."

application {
    mainClass.set("example.LogbackDemo")
}

dependencies {
    implementation(project(":els-slf4j"))
    implementation(libs.logback.classic)
}
