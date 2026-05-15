plugins {
    `java-library`
    application
}

description = "Долгоживущий worker с захватом сбоев scheduled-задач."

application {
    mainClass.set("example.Worker")
}

dependencies {
    implementation(project(":els-core"))
}
