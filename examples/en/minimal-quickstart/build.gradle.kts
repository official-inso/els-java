plugins {
    `java-library`
    application
}

description = "Minimal quick-start: 5-line plain Java integration."

application {
    mainClass.set("example.MinimalQuickstart")
}

dependencies {
    implementation(project(":els-core"))
}
