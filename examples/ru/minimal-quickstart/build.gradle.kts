plugins {
    `java-library`
    application
}

description = "Минимальный quick-start: интеграция в 5 строк."

application {
    mainClass.set("example.MinimalQuickstart")
}

dependencies {
    implementation(project(":els-core"))
}
