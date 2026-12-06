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

@Suppress("kotlin:S1144", "RedundantSuspendModifier", "unused")
open class MemberExtensions(protected val factor: Int = 2) {

    private val storage = mutableMapOf<String, Int>()

    @KTestable
    private fun String.repeatWithFactor(separator: String): String = List(factor) { this }.joinToString(separator)

    @KTestable
    private fun Int.repeatWithFactor(separator: String): String = List(factor) { "$this" }.joinToString(separator)

    @KTestable
    protected suspend fun Int.plusFactor(): Int = this + factor

    @KTestable
    private fun <T> List<T>.atFactor(): T = this[factor]

    /**
     * The proxy cannot name the parameter of the extension receiver "receiver", which is already used.
     */
    @KTestable
    private fun String.concat(receiver: String): String = this + receiver

    @KTestable
    private var String.stored: Int?
        get() = storage[this]
        set(value) {
            if (value == null) storage.remove(this) else storage[this] = value
        }

    @KTestable
    private val String.lengthTimesFactor: Int
        get() = length * factor

    /**
     * Members of anonymous classes are not supported, since their type cannot be named in a proxy:
     * the annotation is ignored and does not break the compilation.
     */
    private val anonymous = object {
        @KTestable
        private fun hidden() = factor
    }
}
