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
package io.aerisconsulting.catadioptre.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Verifies the GraalVM reachability metadata generated with the proxies, which is available in the test resources.
 */
class ReachabilityMetadataTest {

    private static final String FOLDER = "/META-INF/native-image/catadioptre/";

    @Test
    void shouldDeclareTheFieldsAndMethodsAccessedByTheProxies() throws IOException {
        final String metadata = read(FOLDER + AbstractCatadioptreExample.class.getName() + "/reachability-metadata.json");

        assertThat(metadata)
                .contains("\"type\": \"io.aerisconsulting.catadioptre.test.AbstractCatadioptreExample\"")
                .contains("{ \"name\": \"typedProperty\" }")
                .contains("{ \"name\": \"divideSum\", \"parameterTypes\": [\"double\", \"java.lang.Double[]\"] }")
                .doesNotContain("allDeclared");
    }

    @Test
    void shouldAllowToWriteTheFieldsInTheLegacyFormat() throws IOException {
        final String metadata = read(FOLDER + AbstractCatadioptreExample.class.getName() + "/reflect-config.json");

        assertThat(metadata)
                .contains("\"name\": \"io.aerisconsulting.catadioptre.test.AbstractCatadioptreExample\"")
                .contains("{ \"name\": \"typedProperty\", \"allowWrite\": true }")
                .contains("{ \"name\": \"divideSum\", \"parameterTypes\": [\"double\", \"java.lang.Double[]\"] }");
    }

    @Test
    void shouldDeclareTheErasureOfTheGenericParameters() throws IOException {
        final String metadata = read(FOLDER + WithGeneric.class.getName() + "/reachability-metadata.json");

        assertThat(metadata).contains("{ \"name\": \"filterMap\", \"parameterTypes\": [\"java.util.Map\"] }");
    }

    private static String read(final String resource) throws IOException {
        try (InputStream input = ReachabilityMetadataTest.class.getResourceAsStream(resource)) {
            assertThat(input).as(resource).isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
