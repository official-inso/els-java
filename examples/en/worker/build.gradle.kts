plugins {
    `java-library`
    application
}

description = "Standalone worker that runs scheduled jobs and captures failures."

application {
    mainClass.set("example.Worker")
}

dependencies {
    implementation(project(":els-core"))
}
