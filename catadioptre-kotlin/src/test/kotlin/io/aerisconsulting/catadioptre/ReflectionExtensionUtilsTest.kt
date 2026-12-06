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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

internal class ReflectionExtensionUtilsTest {

    @Test
    internal fun `should execute a member extension function selected by its receiver`() {
        val instance = MemberExtensionsObject()

        val onString: String = instance.invokeInvisibleExtension("repeatWithFactor", "a", "+")
        val onInt: String = instance.invokeInvisibleExtension("repeatWithFactor", 7, named("separator", "/"))

        assertThat(onString).isEqualTo("a+a")
        assertThat(onInt).isEqualTo("7/7")
    }

    @Test
    internal fun `should execute a member extension function with omitted argument`() {
        val instance = MemberExtensionsObject()

        val result: String = instance.invokeInvisibleExtension("repeatWithFactor", "a", omitted<String>())

        assertThat(result).isEqualTo("a-a")
    }

    @Test
    internal fun `should execute a member extension function on a null receiver`() {
        val instance = MemberExtensionsObject()

        val result: String = instance.invokeInvisibleExtension("orDefault", null)

        assertThat(result).isEqualTo("default")
    }

    @Test
    internal fun `should execute an inherited member extension function`() {
        val instance = MemberExtensionsObject()

        val result: Int = instance.invokeInvisibleExtension("inheritedTimesFactor", 21)

        assertThat(result).isEqualTo(42)
    }

    @Test
    internal fun `should execute a member extension function with a primitive vararg`() {
        val instance = MemberExtensionsObject()

        val result: Int = instance.invokeInvisibleExtension("plusAll", 1, intArrayOf(2, 3))
        val withoutValue: Int = instance.invokeInvisibleExtension("plusAll", 1, named("values", intArrayOf()))

        assertThat(result).isEqualTo(6)
        assertThat(withoutValue).isEqualTo(1)
    }

    @Test
    internal fun `should execute a suspend member extension function with a primitive vararg`() = runBlocking {
        val instance = MemberExtensionsObject()

        val result: Long = instance.coInvokeInvisibleExtension("suspendedPlusAll", 1, longArrayOf(2, 3))

        assertThat(result).isEqualTo(6L)
    }

    @Test
    internal fun `should execute a suspend member extension function`() = runBlocking {
        val instance = MemberExtensionsObject()

        val result: Int = instance.coInvokeInvisibleExtension("plusFactor", 40)

        assertThat(result).isEqualTo(42)
    }

    @Test
    internal fun `should not mix member extension and plain functions`() {
        val instance = MemberExtensionsObject()

        assertThat(instance.invokeInvisible<Int>("timesFactor", 21)).isEqualTo(42)
        assertThrows<IllegalArgumentException> { instance.invokeInvisibleExtension<Int>("timesFactor", 21) }
        assertThrows<IllegalArgumentException> { instance.invokeInvisible<String>("repeatWithFactor", "a") }
    }

    @Test
    internal fun `should read, write and clear a mutable member extension property`() {
        val instance = MemberExtensionsObject()

        assertThat(instance.setExtensionProperty("stored", "key", 42)).isEqualTo(instance)
        assertThat(instance.getExtensionProperty<Int?>("stored", "key")).isEqualTo(42)
        assertThat(instance.getExtensionProperty<Int?>("stored", "other")).isNull()

        instance.clearExtensionProperty("stored", "key")
        assertThat(instance.getExtensionProperty<Int?>("stored", "key")).isNull()
    }

    @Test
    internal fun `should read an immutable and an inherited member extension property`() {
        val instance = MemberExtensionsObject()

        assertThat(instance.getExtensionProperty<Int>("lengthTimesFactor", "abc")).isEqualTo(6)
        assertThat(instance.getExtensionProperty<Int>("inheritedLengthTimesFactor", "abcd")).isEqualTo(8)
    }

    @Test
    internal fun `should not write an immutable member extension property`() {
        val instance = MemberExtensionsObject()

        val exception = assertThrows<IllegalArgumentException> {
            instance.setExtensionProperty("lengthTimesFactor", "abc", 1)
        }
        assertThat(exception.message).isEqualTo("The extension property lengthTimesFactor is not mutable")
    }
}
