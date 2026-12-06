plugins {
    java
    kotlin("jvm")
}

buildscript {
    dependencies {
        classpath("org.jetbrains.dokka:dokka-base:2.0.0")
    }
}

description = "Reflection utils to use your private and protected functions and properties in Kotlin tests"

val junitVersion = property("junitVersion") as String
val assertkVersion = property("assertkVersion") as String
val mockkVersion = property("mockkVersion") as String
val kotlinCoroutinesVersion = property("kotlinCoroutinesVersion") as String


dependencies {
    compileOnly(kotlin("stdlib"))
    implementation(kotlin("reflect"))
    // Shares the classes common to Java and Kotlin, so that both libraries can be used in a same project.
    api(project(":catadioptre-java"))

    testImplementation("com.willowtreeapps.assertk:assertk:$assertkVersion")
    testImplementation("com.willowtreeapps.assertk:assertk-jvm:$assertkVersion")
    testImplementation("io.mockk:mockk:$mockkVersion")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${kotlinCoroutinesVersion}")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
