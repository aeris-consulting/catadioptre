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
package io.aerisconsulting.catadioptre.ksp

import assertk.all
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.doesNotContain
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode
import com.tschuchort.compiletesting.SourceFile
import com.tschuchort.compiletesting.configureKsp
import io.aerisconsulting.catadioptre.catadioptreWarnings
import io.aerisconsulting.catadioptre.compileWithProxies
import io.aerisconsulting.catadioptre.filesIn
import io.aerisconsulting.catadioptre.sample
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Verifies the diagnostics reported by [KspTestableProcessor] and the proxies it generates, when compiling sources
 * with KSP.
 */
@OptIn(ExperimentalCompilerApi::class)
internal class KspTestableProcessorTest {

    @TempDir
    lateinit var directory: File

    private val proxies by lazy { File(directory, "proxies") }

    @Test
    fun `should fail when the directory of the proxies is missing`() {
        val result = process(sample("class Sample { @Testable private val value = 1 }"), generatedDirectory = null)

        assertThat(result.exitCode).isEqualTo(ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("[Catadioptre] The KSP argument catadioptre.generated is missing")
        assertThat(filesIn(directory).filter { "Testable" in it }).isEmpty()
    }

    @Test
    fun `should report the annotated elements that are not members of classes`() {
        val result = process(sample("""
            @Testable
            fun topLevelFunction() = 1

            @Testable
            val topLevelProperty = 1

            @Testable
            class AnnotatedClass
            """))

        assertThat(result.exitCode).isEqualTo(ExitCode.OK)
        assertThat(catadioptreWarnings(result.messages)).all {
            transform { warnings -> warnings.map { it.substringAfter("Sample.kt:") } }.containsExactlyInAnyOrder(
                "6: [Catadioptre] No proxy could be generated for sample.topLevelFunction, because only the members of classes are supported",
                "9: [Catadioptre] No proxy could be generated for sample.topLevelProperty, because only the members of classes are supported",
                "12: [Catadioptre] No proxy could be generated for sample.AnnotatedClass, because only the members of classes are supported"
            )
        }
        assertThat(filesIn(proxies)).isEmpty()
    }

    @Test
    fun `should report the annotated members that are not properties or functions`() {
        val result = process(sample("""
            class Sample(@Testable value: Int) {
                @Testable
                constructor() : this(1)
            }
            """))

        assertThat(result.exitCode).isEqualTo(ExitCode.OK)
        assertThat(catadioptreWarnings(result.messages).map { it.substringAfter("Sample.kt:") }).containsExactlyInAnyOrder(
            "5: [Catadioptre] No proxy could be generated for the parameter value of the constructor of sample.Sample, because only the properties and functions are supported",
            "7: [Catadioptre] No proxy could be generated for the constructor of sample.Sample, because only the properties and functions are supported"
        )
        assertThat(filesIn(proxies)).isEmpty()
    }

    @Test
    fun `should report the members using private types`() {
        val result = process(sample("""
            class Sample {
                private class Hidden

                @Testable
                private fun usesHidden(value: Hidden) = value

                @Testable
                private var hidden: Hidden? = null
            }

            private class PrivateClass {
                @Testable
                private fun inPrivateClass() = 1
            }

            private class PrivateOuter {
                class PublicInner {
                    @Testable
                    private val inPrivateOuter = 1
                }
            }
            """))

        assertThat(result.exitCode).isEqualTo(ExitCode.OK)
        assertThat(catadioptreWarnings(result.messages).map { it.substringAfter("Sample.kt:") }).containsExactlyInAnyOrder(
            "9: [Catadioptre] No proxy could be generated for the function sample.Sample.usesHidden, because its class or one of the types it uses is private",
            "12: [Catadioptre] No proxy could be generated for the property sample.Sample.hidden, because its class or its type is private",
            "17: [Catadioptre] No proxy could be generated for the function sample.PrivateClass.inPrivateClass, because its class or one of the types it uses is private",
            "23: [Catadioptre] No proxy could be generated for the property sample.PrivateOuter.PublicInner.inPrivateOuter, because its class or its type is private"
        )
        assertThat(filesIn(proxies)).isEmpty()
    }

    @Test
    fun `should only generate clean proxies for the supported members`() {
        val source = sample("""
            class Sample {
                private class Hidden

                @Testable
                private var count = 1

                @Testable
                private fun twice(value: Int) = 2 * value

                @Testable
                private fun usesHidden(value: Hidden) = value
            }
            """)
        val result = process(source)

        assertThat(result.exitCode).isEqualTo(ExitCode.OK)
        assertThat(filesIn(proxies)).containsExactly("sample/catadioptre/TestableSample.kt")
        assertThat(File(proxies, "sample/catadioptre/TestableSample.kt").readText()).all {
            contains("fun Sample.count(): Int")
            contains("fun Sample.twice(`value`: Int): Int")
            doesNotContain("usesHidden")
        }

        val proxiesCompilation = compileWithProxies(File(directory, "compilation"), listOf(source), proxies)
        assertThat(proxiesCompilation.exitCode).isEqualTo(ExitCode.OK)
        val proxy = proxiesCompilation.classLoader.loadClass("sample.catadioptre.TestableSampleKt")
        val sample = proxiesCompilation.classLoader.loadClass("sample.Sample").getConstructor().newInstance()
        assertThat(proxy.getMethod("twice", sample.javaClass, Int::class.java).invoke(null, sample, 21)).isEqualTo(42)
        assertThat(proxy.getMethod("count", sample.javaClass).invoke(null, sample)).isEqualTo(1)
    }

    @Test
    fun `should name the proxies of the nested classes after their enclosing classes`() {
        val source = sample("""
            class Sample {
                class Nested {
                    @Testable
                    private val value = 1

                    class Deeper {
                        @Testable
                        private val value = 2
                    }
                }
            }
            """)
        val result = process(source)

        assertThat(result.exitCode).isEqualTo(ExitCode.OK)
        assertThat(catadioptreWarnings(result.messages)).isEmpty()
        assertThat(filesIn(proxies)).containsExactly(
            "sample/catadioptre/TestableSampleNested.kt",
            "sample/catadioptre/TestableSampleNestedDeeper.kt"
        )
        assertThat(compileWithProxies(File(directory, "compilation"), listOf(source), proxies).exitCode).isEqualTo(ExitCode.OK)
    }

    private fun process(source: SourceFile, generatedDirectory: File? = proxies): JvmCompilationResult {
        return KotlinCompilation().apply {
            workingDir = File(directory, "ksp")
            sources = listOf(source)
            inheritClassPath = true
            messageOutputStream = ByteArrayOutputStream()
            configureKsp {
                symbolProcessorProviders += KspTestableProcessorProvider()
                generatedDirectory?.let { processorOptions["catadioptre.generated"] = it.absolutePath }
            }
        }.compile()
    }
}
