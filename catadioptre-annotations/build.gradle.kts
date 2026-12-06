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
    java
    kotlin("jvm")
}

description = "Generates code to use your private and protected members in tests, for Java and Kotlin"

val kspVersion = property("kspVersion") as String
val junitVersion = property("junitVersion") as String
val assertkVersion = property("assertkVersion") as String

dependencies {
    compileOnly(kotlin("stdlib"))
    compileOnly(project(":catadioptre-kotlin"))
    implementation(project(":catadioptre-java"))
    implementation("com.squareup:kotlinpoet:2.3.0")
    implementation("com.squareup:kotlinpoet-metadata:2.3.0")
    implementation("com.squareup:kotlinpoet-ksp:2.3.0")
    // The KSP API is provided by KSP when running the symbol processor.
    compileOnly("com.google.devtools.ksp:symbol-processing-api:$kspVersion")
    implementation("com.squareup:kotlinpoet-javapoet:2.2.0")
    implementation("org.jetbrains.kotlin:kotlin-metadata-jvm:2.3.21")
    implementation("com.squareup:javapoet:1.13.0")

    // Compiles sources in the tests, with the processors, to verify the reported diagnostics and the generated code.
    testImplementation("dev.zacsweers.kctfork:core:0.12.1")
    testImplementation("dev.zacsweers.kctfork:ksp:0.12.1")
    // Aligns the compiler and KSP with the versions of the build.
    testImplementation(kotlin("compiler-embeddable"))
    testImplementation(kotlin("annotation-processing-embeddable"))
    testImplementation("com.google.devtools.ksp:symbol-processing-api:$kspVersion")
    testImplementation("com.google.devtools.ksp:symbol-processing-aa-embeddable:$kspVersion")
    testImplementation("com.google.devtools.ksp:symbol-processing-common-deps:$kspVersion")
    testImplementation(project(":catadioptre-kotlin"))
    testImplementation("com.willowtreeapps.assertk:assertk:$assertkVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    // KAPT, running in the tests, accesses the internals of javac.
    jvmArgs(listOf("api", "code", "comp", "file", "jvm", "main", "parser", "processing", "tree", "util").map {
        "--add-opens=jdk.compiler/com.sun.tools.javac.$it=ALL-UNNAMED"
    })
}
