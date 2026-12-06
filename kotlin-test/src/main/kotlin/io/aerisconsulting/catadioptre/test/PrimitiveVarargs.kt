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
 * Functions with a variable argument of each primitive type, compiled as a primitive array.
 */
@Suppress("unused", "RedundantSuspendModifier")
class PrimitiveVarargs {

    @KTestable
    private fun ints(prefix: String, vararg values: Int): String = prefix + values.joinToString()

    @KTestable
    private fun longs(vararg values: Long): String = values.joinToString()

    @KTestable
    private fun shorts(vararg values: Short): String = values.joinToString()

    @KTestable
    private fun bytes(vararg values: Byte): String = values.joinToString()

    @KTestable
    private fun doubles(vararg values: Double): String = values.joinToString()

    @KTestable
    private fun floats(vararg values: Float): String = values.joinToString()

    @KTestable
    private fun booleans(vararg values: Boolean): String = values.joinToString()

    @KTestable
    private fun chars(vararg values: Char): String = values.joinToString()

    @KTestable
    private suspend fun suspendedInts(vararg values: Int): String = values.joinToString()

    @KTestable
    private fun String.repeatedInts(vararg values: Int): String = this + values.joinToString()
}
