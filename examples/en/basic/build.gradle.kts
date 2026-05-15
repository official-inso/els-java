plugins {
    `java-library`
    application
}

description = "Basic example covering capture, send, health, flush, graceful close."

application {
    mainClass.set("example.Basic")
}

dependencies {
    implementation(project(":els-core"))
}
