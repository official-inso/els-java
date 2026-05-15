rootProject.name = "els-java"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

include(
    "els-core",
    "els-spring-boot-starter",
    "els-slf4j",
)

// ----- examples (not published to Maven Central) -----
val exampleScenarios = listOf(
    "minimal-quickstart",
    "basic",
    "spring-boot-mvc",
    "slf4j-logback",
    "worker",
    "filtering",
)
for (scenario in exampleScenarios) {
    for (locale in listOf("en", "ru")) {
        val name = "example-$locale-$scenario"
        include(name)
        project(":$name").projectDir = file("examples/$locale/$scenario")
    }
}
