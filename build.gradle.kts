import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SonatypeHost

plugins {
    alias(libs.plugins.vanniktech.mavenPublish) apply false
}

val javaTargetRelease: Int = 17
val publishPluginId: String = "com.vanniktech.maven.publish"

allprojects {
    group = providers.gradleProperty("group").get()
    version = providers.gradleProperty("version").get()
}

subprojects {
    apply(plugin = "java-library")

    // Note: sources/javadoc jars for `els-*` modules are produced by the
    // vanniktech-maven-publish plugin (it adds them automatically when
    // publishing is configured), so we don't add them via JavaPluginExtension
    // here to avoid duplicate-artifact errors.

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(javaTargetRelease)
        options.compilerArgs.addAll(
            listOf(
                "-Xlint:all,-serial,-processing,-options",
                "-Werror",
                "-parameters",
            )
        )
    }

    tasks.withType<Javadoc>().configureEach {
        (options as StandardJavadocDocletOptions).apply {
            addStringOption("Xdoclint:none", "-quiet")
            encoding = "UTF-8"
            charSet = "UTF-8"
            docEncoding = "UTF-8"
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
            showStandardStreams = false
            showStackTraces = true
        }
    }

    // Apply publishing config to library subprojects (not example subprojects, if added later).
    if (name.startsWith("els-")) {
        apply(plugin = publishPluginId)

        extensions.configure<MavenPublishBaseExtension> {
            publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL, automaticRelease = true)
            // Sign only when a key is provided (release workflow). Local
            // `publishToMavenLocal` and CI builds without signing secrets skip
            // it so contributors can inspect generated POMs without GPG.
            if (project.findProperty("signingInMemoryKey") != null) {
                signAllPublications()
            }
            coordinates(group.toString(), name, version.toString())

            pom {
                name.set(project.name)
                description.set(project.findProperty("pomDescription")?.toString() ?: "Official Java SDK for ELS (Error Logs Service)")
                url.set("https://github.com/official-inso/els-java")
                inceptionYear.set("2026")

                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("official-inso")
                        name.set("Inso Systems")
                        email.set("support@insoweb.ru")
                        organization.set("Inso Systems")
                        organizationUrl.set("https://insoweb.ru")
                    }
                }
                scm {
                    connection.set("scm:git:https://github.com/official-inso/els-java.git")
                    developerConnection.set("scm:git:git@github.com:official-inso/els-java.git")
                    url.set("https://github.com/official-inso/els-java")
                }
                issueManagement {
                    system.set("GitHub")
                    url.set("https://github.com/official-inso/els-java/issues")
                }
            }
        }
    }
}
