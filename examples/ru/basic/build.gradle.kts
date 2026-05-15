plugins {
    `java-library`
    application
}

description = "Базовый пример: capture, send, health, flush, graceful close."

application {
    mainClass.set("example.Basic")
}

dependencies {
    implementation(project(":els-core"))
}
