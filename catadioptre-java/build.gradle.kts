plugins {
    java
}

description = "Reflection utils to use your private and protected methods and fields in Java tests"

val junitVersion = property("junitVersion") as String

dependencies {
    testImplementation("org.mockito:mockito-core:5.25.0")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
