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
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isSameAs
import assertk.assertions.isTrue
import io.aerisconsulting.catadioptre.test.catadioptre.LIMIT
import io.aerisconsulting.catadioptre.test.catadioptre.clearLabel
import io.aerisconsulting.catadioptre.test.catadioptre.clearLastName
import io.aerisconsulting.catadioptre.test.catadioptre.counter
import io.aerisconsulting.catadioptre.test.catadioptre.decorated
import io.aerisconsulting.catadioptre.test.catadioptre.entries
import io.aerisconsulting.catadioptre.test.catadioptre.increment
import io.aerisconsulting.catadioptre.test.catadioptre.label
import io.aerisconsulting.catadioptre.test.catadioptre.lastName
import io.aerisconsulting.catadioptre.test.catadioptre.names
import io.aerisconsulting.catadioptre.test.catadioptre.prefix
import io.aerisconsulting.catadioptre.test.catadioptre.register
import io.aerisconsulting.catadioptre.test.catadioptre.registerLater
import io.aerisconsulting.catadioptre.test.catadioptre.returnTwo
import io.aerisconsulting.catadioptre.test.catadioptre.twice
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

internal class SingletonsTest {

    @Test
    internal fun `should read, write and clear the properties of an object`() {
        assertThat(Registry.entries(mutableListOf("a"))).isSameAs(Registry)
        assertThat(Registry.entries()).containsExactly("a")
        assertThat(Registry.prefix()).isEqualTo("entry-")

        assertThat(Registry.lastName("a")).isSameAs(Registry)
        assertThat(Registry.lastName()).isEqualTo("a")
        Registry.clearLastName()
        assertThat(Registry.lastName()).isNull()
    }

    @Test
    internal fun `should only read the immutable properties of an object`() {
        val proxies = Class.forName("io.aerisconsulting.catadioptre.test.catadioptre.TestableRegistryKt").methods
            .map { it.name }

        assertThat(proxies.none { it == "clearPrefix" }).isTrue()
        assertThat(proxies.count { it == "prefix" }).isEqualTo(1)
    }

    @Test
    internal fun `should call the functions of an object`() = runBlocking {
        Registry.entries(mutableListOf())

        assertThat(Registry.register("one")).isEqualTo(1)
        assertThat(Registry.registerLater("two")).isEqualTo(2)
        assertThat(Registry.entries()).containsExactly("entry-one", "entry-two")
        assertThat(Registry.decorated("three")).isEqualTo("entry-three")
    }

    @Test
    internal fun `should access the members of a companion object`() {
        assertThat(WithCompanion.counter(5)).isSameAs(WithCompanion)
        assertThat(WithCompanion.increment()).isEqualTo(6)
        assertThat(WithCompanion.counter()).isEqualTo(6)

        assertThat(WithCompanion.label()).isEqualTo("companion")
        WithCompanion.clearLabel()
        assertThat(WithCompanion.label()).isNull()

        assertThat(WithCompanion.LIMIT()).isEqualTo(10)
        assertThat(WithCompanion.names()).containsExactly("one", "two")
        assertThat(WithCompanion.twice(21)).isEqualTo(42)
    }

    @Test
    internal fun `should call the function of the companion object of a generic class`() {
        assertThat(AbstractCatadioptreExample.returnTwo()).isEqualTo(2.0)
    }
}
