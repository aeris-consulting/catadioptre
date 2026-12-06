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
import assertk.assertions.isNull
import assertk.assertions.isSameAs
import io.aerisconsulting.catadioptre.test.catadioptre.atFactor
import io.aerisconsulting.catadioptre.test.catadioptre.clearStored
import io.aerisconsulting.catadioptre.test.catadioptre.concat
import io.aerisconsulting.catadioptre.test.catadioptre.lengthTimesFactor
import io.aerisconsulting.catadioptre.test.catadioptre.plusFactor
import io.aerisconsulting.catadioptre.test.catadioptre.repeatWithFactor
import io.aerisconsulting.catadioptre.test.catadioptre.stored
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

internal class MemberExtensionsTest {

    @Test
    internal fun `should execute the member extension functions selected by their receiver`() {
        val instance = MemberExtensions()

        assertThat(instance.repeatWithFactor("a", "+")).isEqualTo("a+a")
        assertThat(instance.repeatWithFactor(7, "/")).isEqualTo("7/7")
    }

    @Test
    internal fun `should execute the suspend member extension function`() = runBlocking {
        val instance = MemberExtensions()

        assertThat(instance.plusFactor(40)).isEqualTo(42)
    }

    @Test
    internal fun `should execute the generic member extension function`() {
        val instance = MemberExtensions()

        val result: String = instance.atFactor(listOf("zero", "one", "two"))

        assertThat(result).isEqualTo("two")
    }

    @Test
    internal fun `should execute the member extension function with a parameter called receiver`() {
        val instance = MemberExtensions()

        assertThat(instance.concat(_receiver = "left", receiver = "right")).isEqualTo("leftright")
    }

    @Test
    internal fun `should write, read and clear the mutable member extension property`() {
        val instance = MemberExtensions()

        assertThat(instance.stored("key", 42)).isSameAs(instance)
        assertThat(instance.stored("key")).isEqualTo(42)
        assertThat(instance.stored("other")).isNull()

        assertThat(instance.clearStored("key")).isSameAs(instance)
        assertThat(instance.stored("key")).isNull()
    }

    @Test
    internal fun `should read the immutable member extension property`() {
        val instance = MemberExtensions()

        assertThat(instance.lengthTimesFactor("abc")).isEqualTo(6)
    }
}
