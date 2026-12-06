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
package io.aerisconsulting.catadioptre

import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.SourceFile
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Creates the Kotlin source file `Sample.kt` in the package `sample`, importing [Testable].
 */
internal fun sample(code: String): SourceFile =
    SourceFile.kotlin("Sample.kt", "package sample\n\nimport io.aerisconsulting.catadioptre.Testable\n\n${code.trimIndent()}\n")

/**
 * Lists the warnings of Catadioptre reported in [messages].
 */
internal fun catadioptreWarnings(messages: String): List<String> =
    messages.lines().filter { it.startsWith("w: ") && "[Catadioptre]" in it }

/**
 * Lists the paths of the files in [directory], relative to it.
 */
internal fun filesIn(directory: File): List<String> =
    directory.walk().filter(File::isFile).map { it.relativeTo(directory).invariantSeparatorsPath }.sorted().toList()

/**
 * Compiles [sources] with the Kotlin [proxies], as the tests of a project do, without annotation processing and
 * with the warnings as errors, so that a generated code that does not compile or is not clean fails the compilation.
 */
@OptIn(ExperimentalCompilerApi::class)
internal fun compileWithProxies(workingDir: File, sources: List<SourceFile>, proxies: File): JvmCompilationResult {
    return KotlinCompilation().apply {
        this.workingDir = workingDir
        this.sources = sources + proxies.walk().filter { it.extension == "kt" }.map { SourceFile.kotlin(it.name, it.readText()) }
        inheritClassPath = true
        allWarningsAsErrors = true
        messageOutputStream = ByteArrayOutputStream()
    }.compile()
}
