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
import io.aerisconsulting.catadioptre.test.catadioptre.booleans
import io.aerisconsulting.catadioptre.test.catadioptre.bytes
import io.aerisconsulting.catadioptre.test.catadioptre.chars
import io.aerisconsulting.catadioptre.test.catadioptre.doubles
import io.aerisconsulting.catadioptre.test.catadioptre.floats
import io.aerisconsulting.catadioptre.test.catadioptre.ints
import io.aerisconsulting.catadioptre.test.catadioptre.longs
import io.aerisconsulting.catadioptre.test.catadioptre.repeatedInts
import io.aerisconsulting.catadioptre.test.catadioptre.shorts
import io.aerisconsulting.catadioptre.test.catadioptre.suspendedInts
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

internal class PrimitiveVarargsTest {

    private val instance = PrimitiveVarargs()

    @Test
    internal fun `should call the functions with a vararg of each primitive type`() {
        assertThat(instance.ints("=", 1, 2)).isEqualTo("=1, 2")
        assertThat(instance.longs(1L, 2L)).isEqualTo("1, 2")
        assertThat(instance.shorts(1, 2)).isEqualTo("1, 2")
        assertThat(instance.bytes(1, 2)).isEqualTo("1, 2")
        assertThat(instance.doubles(1.5, 2.0)).isEqualTo("1.5, 2.0")
        assertThat(instance.floats(1.5f, 2f)).isEqualTo("1.5, 2.0")
        assertThat(instance.booleans(true, false)).isEqualTo("true, false")
        assertThat(instance.chars('a', 'b')).isEqualTo("a, b")
    }

    @Test
    internal fun `should call the functions with a primitive vararg without value`() {
        assertThat(instance.ints("=")).isEqualTo("=")
        assertThat(instance.longs()).isEqualTo("")
        assertThat(instance.chars()).isEqualTo("")
    }

    @Test
    internal fun `should call the functions with a primitive vararg as spread array`() {
        assertThat(instance.ints("=", *intArrayOf(3, 4))).isEqualTo("=3, 4")
        assertThat(instance.doubles(*doubleArrayOf(0.5))).isEqualTo("0.5")
    }

    @Test
    internal fun `should call the suspend function with a primitive vararg`() = runBlocking {
        assertThat(instance.suspendedInts(1, 2)).isEqualTo("1, 2")
        assertThat(instance.suspendedInts()).isEqualTo("")
    }

    @Test
    internal fun `should call the member extension function with a primitive vararg`() {
        assertThat(instance.repeatedInts("=", 1, 2)).isEqualTo("=1, 2")
        assertThat(instance.repeatedInts("=")).isEqualTo("=")
    }
}
