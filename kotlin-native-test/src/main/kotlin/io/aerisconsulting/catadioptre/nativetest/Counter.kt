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

import io.aerisconsulting.catadioptre.KTestable
import kotlinx.coroutines.delay

/**
 * Class with private members of different kinds, to verify the reachability metadata of the Kotlin proxies.
 */
@Suppress("unused", "RedundantSuspendModifier")
class Counter(@KTestable private val initial: Int) : Parent() {

    @KTestable
    private var count: Int = initial

    @KTestable
    private var label: String? = "counter"

    @KTestable
    private fun add(value: Int, vararg others: Int): Int {
        count += value + others.sum()
        return count
    }

    @KTestable
    private suspend fun addLater(value: Int): Int {
        delay(1)
        count += value
        return count
    }

    @KTestable
    private fun reset() {
        count = initial
    }

    @KTestable
    private fun String.decorate(suffix: String): String = "$this$label$suffix"

    @KTestable
    private val Int.timesCount: Int
        get() = this * count

    companion object {

        @KTestable
        private var created: Int = 0

        @KTestable
        private fun describe(value: Int): String = "#$value"
    }
}

/**
 * Object with private members, to verify the reachability metadata of the objects.
 */
@Suppress("unused")
object Settings {

    @KTestable
    private var mode: String = "default"

    @KTestable
    private fun modeLength(): Int = mode.length
}
