plugins {
    `java-library`
    application
}

description = "SLF4J / Logback appender пример — направляет logger-вызовы в ELS."

application {
    mainClass.set("example.LogbackDemo")
}

dependencies {
    implementation(project(":els-slf4j"))
    implementation(libs.logback.classic)
}
