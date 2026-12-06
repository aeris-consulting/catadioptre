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

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class AnnotationOptionsTest {

    @Test
    void shouldOnlyGenerateTheProxiesEnabledByTheAnnotation() {
        assertThat(Arrays.stream(TestableAnnotationOptions.class.getDeclaredMethods()).map(this::signature))
                .containsExactlyInAnyOrder(
                        "readOnly(1)",
                        "writeOnly(2)",
                        "clearWriteOnly(1)"
                );
    }

    @Test
    void shouldUseTheGeneratedProxies() {
        final AnnotationOptions instance = new AnnotationOptions();

        TestableAnnotationOptions.writeOnly(instance, "changed");

        assertThat(TestableAnnotationOptions.readOnly(instance)).isEqualTo("read");
        assertThat(instance.getWriteOnly()).isEqualTo("changed");
        TestableAnnotationOptions.clearWriteOnly(instance);
        assertThat(instance.getWriteOnly()).isNull();
    }

    private String signature(final Method method) {
        return method.getName() + "(" + method.getParameterCount() + ")";
    }
}
