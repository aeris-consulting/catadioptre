/*
 * Copyright 2021 AERIS-Consulting e.U.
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
import org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED
import org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED
import org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED
import org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_ERROR
import org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_OUT
import org.gradle.api.tasks.testing.logging.TestLogEvent.STARTED
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jreleaser.model.Active
import org.jreleaser.model.Signing
import org.jreleaser.model.api.deploy.maven.MavenCentralMavenDeployer


plugins {
    java
    kotlin("jvm") version "2.3.21" apply false
    kotlin("kapt") version "2.3.21" apply false
    id("org.graalvm.buildtools.native") version "1.1.20" apply false
    `maven-publish`
    id("org.jreleaser") version "1.27.0"
    id("org.sonarqube") version "7.6.0.18749"
}

tasks.withType<Wrapper> {
    distributionType = Wrapper.DistributionType.BIN
}

/**
 * Version of the Java bytecode of all the artifacts, so that projects not yet migrated to a recent JDK can use them.
 */
val targetJavaVersion = 11

/**
 * Oldest version of Kotlin supported by the published libraries.
 */
val minimalKotlinVersion = "2.0.21"

/**
 * Version of the JVM running the tests, which can be changed with the Gradle property testJavaVersion
 * to verify the compatibility of Catadioptre with the supported Java versions.
 */
val testJavaVersion = providers.gradleProperty("testJavaVersion").map(String::toInt)

/**
 * Minimal version of Java to compile and run the tests in a GraalVM native image.
 */
val nativeImageJavaVersion = 17

allprojects {
    group = "io.aeris-consulting"
    version = File(rootDir, "project.version").readText().trim()

}

/**
 * Modules published by the main build, that the Gradle plugin adds as dependencies with their Maven coordinates.
 */
val publishedModules = listOf("catadioptre-annotations", "catadioptre-java", "catadioptre-kotlin")

subprojects {
    apply(plugin = "java")
    apply(plugin = "maven-publish")

    // Uses the modules of the build instead of the artifacts that the Gradle plugin adds as dependencies.
    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            publishedModules.forEach { module ->
                substitute(module("io.aeris-consulting:$module")).using(project(":$module"))
            }
        }
    }

    repositories {
        mavenLocal()
        mavenCentral()
    }

    publishing {
        repositories {
            maven {
                // Local repository to store the artifacts before they are released by JReleaser.
                name = "PreRelease"
                setUrl(rootProject.layout.buildDirectory.dir("staging-deploy"))
            }
        }
    }

    java {
        withJavadocJar()
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(targetJavaVersion)
    }

    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions {
                jvmTarget.set(JvmTarget.fromTarget("$targetJavaVersion"))
                javaParameters.set(true)
            }
            if (project.name.startsWith("catadioptre-")) {
                // The published libraries are on the classpath of the projects: they are compiled for the oldest
                // supported Kotlin version and depend on its standard and reflection libraries, so that the
                // projects are not forced to upgrade Kotlin.
                coreLibrariesVersion = minimalKotlinVersion
                tasks.named<KotlinCompile>("compileKotlin") {
                    compilerOptions {
                        apiVersion.set(KotlinVersion.KOTLIN_2_0)
                        languageVersion.set(KotlinVersion.KOTLIN_2_0)
                        // Language version 2.0 is deprecated but still supported.
                        freeCompilerArgs.add("-Xsuppress-version-warnings")
                    }
                }
            }
        }
    }

    if (testJavaVersion.isPresent) {
        val javaToolchains = extensions.getByType<JavaToolchainService>()
        tasks.withType<Test>().configureEach {
            javaLauncher.set(javaToolchains.launcherFor {
                languageVersion.set(JavaLanguageVersion.of(testJavaVersion.get()))
            })
        }
    }

    // Modules running the tests in a GraalVM native image.
    plugins.withId("org.graalvm.buildtools.native") {
        // GraalVM and the JUnit support of the native images require Java 17.
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(nativeImageJavaVersion)
        }
        plugins.withId("org.jetbrains.kotlin.jvm") {
            extensions.configure<KotlinJvmProjectExtension> {
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget("$nativeImageJavaVersion"))
                }
            }
        }
        if (testJavaVersion.isPresent && testJavaVersion.get() < nativeImageJavaVersion) {
            val javaToolchains = extensions.getByType<JavaToolchainService>()
            tasks.withType<Test>().configureEach {
                javaLauncher.set(javaToolchains.launcherFor {
                    languageVersion.set(JavaLanguageVersion.of(nativeImageJavaVersion))
                })
            }
        }
        // The reachability metadata of the tests is the one generated by Catadioptre: the metadata repository of
        // the third-party libraries is not required, and is not supported by GraalVM for JDK 21.
        (extensions.getByType<org.graalvm.buildtools.gradle.dsl.GraalVMExtension>() as ExtensionAware).extensions
            .configure<org.graalvm.buildtools.gradle.dsl.GraalVMReachabilityMetadataRepositoryExtension> {
                enabled.set(false)
            }
        tasks.withType<AbstractPublishToMaven>().configureEach {
            enabled = false
        }
    }
    val project = this

    afterEvaluate {
        publishing {
            publications {
                create<MavenPublication>("maven") {
                    from(components["java"])
                    pom {
                        name.set(project.name)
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
        }
    }

    tasks {
        withType<Jar> {
            archiveBaseName.set(project.name)
        }

        val replacedPropertiesInResources = mapOf("project.version" to project.version)
        withType<ProcessResources> {
            filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to replacedPropertiesInResources)
        }

        named<Test>("test") {
            ignoreFailures = System.getProperty("ignoreUnitTestFailures", "false").toBoolean()
        }

        withType<Test> {
            useJUnitPlatform()
            testLogging {
                events(FAILED, STANDARD_ERROR)
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL

                debug {
                    events(STARTED, STANDARD_OUT, FAILED, SKIPPED, PASSED, STANDARD_ERROR)
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }

                info {
                    events(FAILED, SKIPPED, PASSED, STANDARD_ERROR)
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }
            }
        }
    }
}

jreleaser {
    gitRootSearch.set(true)

    release {
        // One least one enabled release provider is mandatory, so let's use Github and disable
        // all the options.
        github {
            skipRelease.set(true)
            skipTag.set(true)
            uploadAssets.set(Active.NEVER)
            token.set("dummy")
        }
    }

    val enableSign = findProperty("aeris.sign") != "false"
    if (enableSign) {
        signing {
            active.set(Active.ALWAYS)
            mode.set(Signing.Mode.MEMORY)
            armored = true
        }
    }

    deploy {
        maven {
            mavenCentral {
                register("aeris-releases") {
                    active.set(Active.RELEASE)
                    namespace.set("io.aeris-consulting")
                    applyMavenCentralRules.set(true)
                    stage.set(MavenCentralMavenDeployer.Stage.UPLOAD)
                    stagingRepository(layout.buildDirectory.dir("staging-deploy").get().asFile.path)
                }
            }
        }
    }
}

val testTasks = subprojects.flatMap {
    val testTasks = mutableListOf<Test>()
    (it.tasks.findByName("test") as Test?)?.apply {
        testTasks.add(this)
    }
    testTasks
}

tasks.register("testReport", TestReport::class) {
    group = "verification"
    description = "Generates a global report for the tests."
    destinationDirectory.set(layout.buildDirectory.dir("reports/tests"))
    testResults.from(testTasks.map { it.binaryResultsDirectory })
}

tasks {
    withType<AbstractPublishToMaven> {
        enabled = false
    }

    named("check") {
        // The functional tests of the Gradle plugin are part of the verification of Catadioptre.
        dependsOn(gradle.includedBuild("catadioptre-gradle-plugin").task(":check"))
    }

    named("publish") {
        // The Gradle plugin is published with the libraries, to be released together by JReleaser.
        dependsOn(gradle.includedBuild("catadioptre-gradle-plugin").task(":publish"))
    }
}

sonarqube {
    properties {
        property("sonar.projectKey", "aeris-consulting_catadioptre")
        property("sonar.organization", "aeris-consulting")
        property("sonar.host.url", "https://sonarcloud.io")
    }
}