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
package io.aerisconsulting.catadioptre.test

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import io.aerisconsulting.catadioptre.test.catadioptre.count
import io.aerisconsulting.catadioptre.test.catadioptre.increment
import io.aerisconsulting.catadioptre.test.catadioptre.initial
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Verifies that the Java and Kotlin sources of a same project are processed once, by the processor of their language.
 */
internal class MixedSourcesTest {

    @Test
    internal fun `should access the members of a Java class with the Java proxies`() {
        val instance = JavaInKotlinProject()

        TestableJavaInKotlinProject.label(instance, "changed")

        assertThat(TestableJavaInKotlinProject.label(instance)).isEqualTo("changed")
        assertThat(TestableJavaInKotlinProject.twice(instance, 21)).isEqualTo(42)
    }

    @Test
    internal fun `should generate only the proxies of the language of the class`() {
        val packageName = JavaInKotlinProject::class.java.packageName

        assertThat(Class.forName("$packageName.TestableJavaInKotlinProject")).isNotNull()
        assertThat(Class.forName("$packageName.catadioptre.TestableRegistryKt")).isNotNull()
        // No Java proxy for the Kotlin classes, no Kotlin proxy for the Java classes.
        assertThrows<ClassNotFoundException> { Class.forName("$packageName.TestableRegistry") }
        assertThrows<ClassNotFoundException> { Class.forName("$packageName.catadioptre.TestableJavaInKotlinProjectKt") }
    }

    @Test
    internal fun `should still support the deprecated annotation`() {
        val instance = DeprecatedAnnotation(2)

        assertThat(instance.initial()).isEqualTo(2)
        assertThat(instance.increment()).isEqualTo(3)
        assertThat(instance.count()).isEqualTo(3)
    }
}
