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
plugins {
    java
    kotlin("jvm")
    kotlin("kapt")
    id("org.graalvm.buildtools.native")
    // Applied after KAPT, to generate the proxies with KAPT.
    id("io.aeris-consulting.catadioptre")
}

description = "Module to run the tests using the Kotlin proxies generated with KAPT in a GraalVM native image, using the same sources and tests as kotlin-native-test"

val junitVersion = property("junitVersion") as String
val kotlinCoroutinesVersion = property("kotlinCoroutinesVersion") as String

val kotlinNativeTestSources = rootProject.layout.projectDirectory.dir("kotlin-native-test/src")

kotlin {
    sourceSets["main"].kotlin.srcDir(kotlinNativeTestSources.dir("main/kotlin"))
    sourceSets["test"].kotlin.srcDir(kotlinNativeTestSources.dir("test/kotlin"))
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$kotlinCoroutinesVersion")

    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
