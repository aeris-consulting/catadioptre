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
plugins {
    kotlin("jvm")
    // Configures the annotations, KSP, the reflection library and the generated sources.
    id("io.aeris-consulting.catadioptre")
}

description =
    "Catadioptre example in Kotlin for Gradle with Kotlin DSL - Tests and demos the application of the annotations"

val junitVersion = property("junitVersion") as String
val assertkVersion = property("assertkVersion") as String

dependencies {
    testImplementation("com.willowtreeapps.assertk:assertk:$assertkVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<AbstractPublishToMaven> {
    enabled = false
}
