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
package io.aerisconsulting.catadioptre.nativetest

import io.aerisconsulting.catadioptre.nativetest.catadioptre.add
import io.aerisconsulting.catadioptre.nativetest.catadioptre.addLater
import io.aerisconsulting.catadioptre.nativetest.catadioptre.clearLabel
import io.aerisconsulting.catadioptre.nativetest.catadioptre.count
import io.aerisconsulting.catadioptre.nativetest.catadioptre.created
import io.aerisconsulting.catadioptre.nativetest.catadioptre.describe
import io.aerisconsulting.catadioptre.nativetest.catadioptre.mode
import io.aerisconsulting.catadioptre.nativetest.catadioptre.modeLength
import io.aerisconsulting.catadioptre.nativetest.catadioptre.decorate
import io.aerisconsulting.catadioptre.nativetest.catadioptre.inheritedName
import io.aerisconsulting.catadioptre.nativetest.catadioptre.initial
import io.aerisconsulting.catadioptre.nativetest.catadioptre.label
import io.aerisconsulting.catadioptre.nativetest.catadioptre.reset
import io.aerisconsulting.catadioptre.nativetest.catadioptre.timesCount
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/**
 * Tests using the Kotlin proxies, to run on the JVM and in a native image.
 */
internal class CounterTest {

    @Test
    fun `should read, write and clear the private properties`() {
        val counter = Counter(2)

        assertEquals(2, counter.count())
        assertSame(counter, counter.count(5))
        assertEquals(5, counter.count())
        assertEquals(2, counter.initial())

        assertEquals("counter", counter.label())
        assertSame(counter, counter.clearLabel())
        assertNull(counter.label())
    }

    @Test
    fun `should read and write the inherited private property`() {
        val counter = Counter(2)

        assertEquals("parent", counter.inheritedName())
        counter.inheritedName("child")
        assertEquals("child", counter.inheritedName())
    }

    @Test
    fun `should call the private functions`() = runBlocking {
        val counter = Counter(2)

        assertEquals(6, counter.add(1, 1, 2))
        assertEquals(10, counter.addLater(4))
        counter.reset()
        assertEquals(2, counter.count())
    }

    @Test
    fun `should access the private members of a companion object and of an object`() {
        assertSame(Counter, Counter.created(3))
        assertEquals(3, Counter.created())
        assertEquals("#2", Counter.describe(2))

        Settings.mode("native")
        assertEquals("native", Settings.mode())
        assertEquals(6, Settings.modeLength())
    }

    @Test
    fun `should use the private member extensions`() {
        val counter = Counter(3)

        assertEquals("<counter>", counter.decorate("<", ">"))
        assertEquals(12, counter.timesCount(4))
    }
}
