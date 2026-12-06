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
package io.aerisconsulting.catadioptre.nativetest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests using the Java proxies, to run on the JVM and in a native image.
 */
class CounterTest {

    @Test
    void shouldReadWriteAndClearPrivateFields() {
        final Counter counter = new Counter(2);

        assertEquals(2, TestableCounter.count(counter));
        assertSame(counter, TestableCounter.count(counter, 5));
        assertEquals(5, TestableCounter.count(counter));

        assertEquals("counter", TestableCounter.label(counter));
        assertSame(counter, TestableCounter.clearLabel(counter));
        assertNull(TestableCounter.label(counter));
    }

    @Test
    void shouldWritePrivateFinalField() {
        final Counter counter = new Counter(2);

        TestableCounter.initial(counter, 7);

        assertEquals(7, TestableCounter.initial(counter));
    }

    @Test
    void shouldReadAndWriteInheritedPrivateField() {
        final Counter counter = new Counter(2);

        assertEquals("parent", TestableParent.inheritedName(counter));
        TestableParent.inheritedName(counter, "child");
        assertEquals("child", TestableParent.inheritedName(counter));
    }

    @Test
    void shouldAccessPrivateStaticMembers() {
        assertEquals("#", TestableCounter.prefix());
        TestableCounter.prefix(">");
        assertEquals(">1", TestableCounter.format(1));
        TestableCounter.prefix("#");
    }

    @Test
    void shouldCallPrivateMethods() {
        final Counter counter = new Counter(2);

        assertEquals(6, TestableCounter.add(counter, 1, new Integer[]{1, 2}));
        assertEquals("<counter>!", TestableCounter.describe(counter, "<", List.of(">", "!")));
        TestableCounter.reset(counter);
        assertEquals(2, TestableCounter.count(counter));
    }
}
