plugins {
    `java-library`
    application
}

description = "Комбинированный BeforeSend / BeforeSendAsync / sampling / MinLevel."

application {
    mainClass.set("example.Filtering")
}

dependencies {
    implementation(project(":els-core"))
}
