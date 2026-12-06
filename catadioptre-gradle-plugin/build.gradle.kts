/*
 * Copyright 2026 AERIS-Consulting e.U.
 *
 * AERIS-Consulting e.U. licenses this file to you under the Apache License, version 2.0 (the
 * "License"); you may not use this file except in compliance with the License. You may obtain a
 * copy of the License at:
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
import java.util.Properties

plugins {
    `java-gradle-plugin`
    `maven-publish`
    // Publishes the plugin to the Gradle Plugin Portal with the task publishPlugins, which requires the Gradle
    // properties gradle.publish.key and gradle.publish.secret. Maven Central receives it with the other modules.
    id("com.gradle.plugin-publish") version "2.2.1"
}

/*
 * The plugin is an included build of Catadioptre, in order to be applied by the examples and test modules.
 * It shares the version and the dependency versions of the main build.
 */
val catadioptreRoot: Directory = layout.projectDirectory.dir("..")
val mainBuildProperties = Properties().apply {
    catadioptreRoot.file("gradle.properties").asFile.inputStream().use(::load)
}
val kotlinVersion = "2.3.21"
val kspVersion = mainBuildProperties.getProperty("kspVersion")
val junitVersion = mainBuildProperties.getProperty("junitVersion")

/*
 * Oldest version of Gradle supported by the plugin, verified by the functional tests in addition to the version
 * running the build. Since it cannot run on the latest JVMs, the tests run it on Java 17.
 */
val minimumGradleVersion = "8.13"
val minimumGradleJavaVersion = 17

group = "io.aeris-consulting"
version = catadioptreRoot.file("project.version").asFile.readText().trim()
description = "Gradle plugin configuring a Java or Kotlin project to use Catadioptre"

java {
    withJavadocJar()
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

val kotlinGradlePlugin: Configuration = configurations.create("kotlinGradlePlugin")

dependencies {
    kotlinGradlePlugin("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinVersion")
    compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinVersion")
    // KSP is applied to the Kotlin projects that do not use KAPT.
    implementation("com.google.devtools.ksp:symbol-processing-gradle-plugin:$kspVersion")

    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.27.7")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.pluginUnderTestMetadata {
    // The Kotlin plugin, provided by the projects applying Catadioptre, is required by the functional tests.
    pluginClasspath.from(kotlinGradlePlugin)
}

tasks.test {
    useJUnitPlatform()
    systemProperty("catadioptre.test.minimumGradleVersion", minimumGradleVersion)
    systemProperty("catadioptre.test.pluginVersion", project.version.toString())
    val minimumGradleJavaHome = javaToolchains
        .launcherFor { languageVersion.set(JavaLanguageVersion.of(minimumGradleJavaVersion)) }
        .map { it.metadata.installationPath.asFile.absolutePath }
    // The JVM is only provisioned when the tests run.
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Dcatadioptre.test.minimumGradleJavaHome=${minimumGradleJavaHome.get()}")
    })
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

gradlePlugin {
    website = "https://catadioptre.aeris-consulting.io"
    vcsUrl = "https://github.com/aeris-consulting/catadioptre"
    plugins {
        create("catadioptre") {
            id = "io.aeris-consulting.catadioptre"
            implementationClass = "io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin"
            displayName = "Catadioptre"
            description = project.description
            tags = listOf("testing", "reflection", "kotlin", "java", "ksp", "kapt")
        }
    }
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("catadioptre-gradle-plugin.properties") {
        expand("version" to pluginVersion)
    }
}

publishing {
    repositories {
        maven {
            // Local repository to store the artifacts before they are released by JReleaser in the main build.
            name = "PreRelease"
            setUrl(catadioptreRoot.dir("build/staging-deploy"))
        }
    }
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("catadioptre-gradle-plugin")
            description.set(project.description)
            url.set("https://catadioptre.aeris-consulting.io")
            licenses {
                license {
                    name.set("Apache License, Version 2.0 (Apache-2.0)")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0")
                }
            }
            developers {
                developer {
                    id.set("ericjesse")
                    name.set("Eric Jessé")
                }
            }
            scm {
                connection.set("scm:git:https://github.com/aeris-consulting/catadioptre")
                url.set("https://github.com/aeris-consulting/catadioptre")
            }
        }
    }
}
