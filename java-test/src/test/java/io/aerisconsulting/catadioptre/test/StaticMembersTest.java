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

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class StaticMembersTest {

    @Test
    void shouldReadWriteAndClearStaticField() {
        assertThat(TestableStaticMembers.label()).isEqualTo("static");

        TestableStaticMembers.label("changed");
        assertThat(TestableStaticMembers.label()).isEqualTo("changed");

        TestableStaticMembers.clearLabel();
        assertThat(TestableStaticMembers.label()).isNull();
        TestableStaticMembers.label("static");
    }

    @Test
    void shouldOnlyReadStaticFinalField() {
        assertThat(TestableStaticMembers.CONSTANT()).isEqualTo(42);
        // No setter nor clearer is generated, since a static final field cannot be written.
        assertThat(Arrays.stream(TestableStaticMembers.class.getMethods()).filter(m -> m.getName().endsWith("CONSTANT")))
                .hasSize(1);
    }

    @Test
    void shouldCallStaticMethods() {
        assertThat(TestableStaticMembers.add(1, 2)).isEqualTo(3);
        assertThat(TestableStaticMembers.listOf(new String[]{"a", "b"})).containsExactly("a", "b");

        TestableStaticMembers.counter(0);
        TestableStaticMembers.increment();
        assertThat(TestableStaticMembers.counter()).isEqualTo(1);
    }

    @Test
    void shouldCallMethodWithArrayAsSingleParameter() {
        assertThat(TestableStaticMembers.sum(new StaticMembers<String>(), new int[]{1, 2, 3})).isEqualTo(6);
    }

    @Test
    void shouldStillAccessInstanceMembersWithTheInstance() {
        final StaticMembers<String> instance = new StaticMembers<>();

        assertThat(TestableStaticMembers.instanceValue(instance, "value")).isSameAs(instance);
        assertThat(TestableStaticMembers.<StaticMembers<String>, String>instanceValue(instance)).isEqualTo("value");
    }
}
