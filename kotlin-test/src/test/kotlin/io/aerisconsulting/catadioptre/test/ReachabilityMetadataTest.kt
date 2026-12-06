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
import assertk.assertions.contains
import assertk.assertions.isNotNull
import org.junit.jupiter.api.Test

/**
 * Verifies the GraalVM reachability metadata generated with the proxies, which is available in the test resources.
 */
internal class ReachabilityMetadataTest {

    @Test
    internal fun `should declare all the members of the class and its superclasses for the Kotlin reflection`() {
        val metadata = read("${InternalType::class.java.name}/reachability-metadata.json")

        assertThat(metadata).contains(
            """
            |    {
            |      "type": "io.aerisconsulting.catadioptre.test.InternalType",
            |      "allDeclaredFields": true,
            |      "allDeclaredMethods": true,
            |      "allDeclaredConstructors": true
            |    },
            |    {
            |      "type": "io.aerisconsulting.catadioptre.test.AbstractCatadioptreExample",
            |      "allDeclaredFields": true,
            |      "allDeclaredMethods": true,
            |      "allDeclaredConstructors": true
            |    }
            """.trimMargin()
        )
    }

    @Test
    internal fun `should write the legacy format for the older GraalVM versions`() {
        val metadata = read("${MemberExtensions::class.java.name}/reflect-config.json")

        assertThat(metadata).contains("\"name\": \"io.aerisconsulting.catadioptre.test.MemberExtensions\"")
    }

    private fun read(resource: String): String {
        val input = ReachabilityMetadataTest::class.java.getResourceAsStream("/META-INF/native-image/catadioptre/$resource")
        assertThat(input, resource).isNotNull()
        return input!!.use { it.readBytes().decodeToString() }
    }
}
