plugins {
    `java-library`
    application
}

description = "Combined BeforeSend / BeforeSendAsync / sampling / MinLevel filtering example."

application {
    mainClass.set("example.Filtering")
}

dependencies {
    implementation(project(":els-core"))
}
