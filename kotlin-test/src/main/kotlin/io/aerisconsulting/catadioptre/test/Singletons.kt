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

import io.aerisconsulting.catadioptre.KTestable

/**
 * Object declaration with invisible members.
 */
@Suppress("unused", "RedundantSuspendModifier")
object Registry {

    @KTestable
    private var entries: MutableList<String> = mutableListOf()

    @KTestable
    private val prefix: String = "entry-"

    @KTestable
    private var lastName: String? = null

    @KTestable
    private fun register(name: String): Int {
        entries += prefix + name
        lastName = name
        return entries.size
    }

    @KTestable
    private suspend fun registerLater(name: String): Int = register(name)

    @KTestable
    private fun String.decorated(): String = prefix + this
}

/**
 * Class with invisible members in its companion object.
 */
@Suppress("unused")
class WithCompanion {

    companion object {

        @KTestable
        private var counter: Int = 0

        @KTestable
        private var label: String? = "companion"

        @KTestable
        private const val LIMIT: Int = 10

        @KTestable
        private val names: List<String> = listOf("one", "two")

        @KTestable
        private fun increment(): Int = ++counter

        @KTestable
        @JvmStatic
        private fun twice(value: Int): Int = value * 2
    }
}
