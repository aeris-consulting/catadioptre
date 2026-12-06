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
package io.aerisconsulting.catadioptre

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

internal class ReflectionPropertyUtilsTest {

    @Test
    internal fun `should set the property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance.setProperty("value", 456)

        // then
        assertThat(instance.visibleValue).isEqualTo(456)
    }

    @Test
    internal fun `should set the property with infix function`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance withProperty "value" being 456

        // then
        assertThat(instance.visibleValue).isEqualTo(456)
    }

    @Test
    internal fun `should clear the property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance clearProperty "value"

        // then
        assertThat(instance.visibleValue).isNull()
    }

    @Test
    internal fun `should set the null property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance.setProperty("value", null)

        // then
        assertThat(instance.visibleValue).isNull()
    }

    @Test
    internal fun `should get the property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        val value: Int = instance getProperty "value"

        // then
        assertThat(value).isEqualTo(123)
    }

    @Test
    internal fun `should set the inherited property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance.setProperty("inheritedValue", 1451)

        // then
        assertThat(instance.visibleInheritedValue).isEqualTo(1451)
    }

    @Test
    internal fun `should get the inherited property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        val value: Int = instance.getProperty("inheritedValue")

        // then
        assertThat(value).isEqualTo(789)
    }

    @Test
    internal fun `should read, write and clear the properties of an object`() {
        val singleton = SingletonWithInvisibleMembers

        assertThat(singleton.getProperty<String?>("value")).isEqualTo("initial")
        assertThat(singleton.getProperty<Int>("constant")).isEqualTo(42)

        singleton.setProperty("value", "changed")
        assertThat(singleton.getProperty<String?>("value")).isEqualTo("changed")

        singleton.clearProperty("value")
        assertThat(singleton.getProperty<String?>("value")).isNull()
        singleton.setProperty("value", "initial")
    }

    @Test
    internal fun `should read, write and clear the properties of a companion object`() {
        val companion = ClassWithInvisibleCompanionMembers.Companion

        assertThat(companion.getProperty<String?>("value")).isEqualTo("companion")

        companion.setProperty("value", "changed")
        assertThat(companion.getProperty<String?>("value")).isEqualTo("changed")

        companion.clearProperty("value")
        assertThat(companion.getProperty<String?>("value")).isNull()
        companion.setProperty("value", "companion")
    }

    @Test
    internal fun `should set a mutable property`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        instance.setProperty("counter", 12)

        // then
        assertThat(instance.visibleCounter).isEqualTo(12)
        assertThat(instance.getProperty<Int>("counter")).isEqualTo(12)
    }

    @Test
    internal fun `should fail when the property does not exist`() {
        // given
        val instance = ReflectionUtilsObject()

        // when
        val readFailure = assertThrows<IllegalArgumentException> { instance.getProperty<Int>("unknown") }
        val writeFailure = assertThrows<IllegalArgumentException> { instance.setProperty("unknown", 1) }

        // then
        assertThat(readFailure.message).isEqualTo("The property unknown could not be found")
        assertThat(writeFailure.message).isEqualTo("The property unknown could not be found")
    }
}
