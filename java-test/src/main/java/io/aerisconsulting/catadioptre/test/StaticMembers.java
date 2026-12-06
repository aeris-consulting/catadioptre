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

import io.aerisconsulting.catadioptre.Testable;
import java.util.Arrays;
import java.util.List;

/**
 * Class with static members, accessed without instance.
 */
@SuppressWarnings("unused")
public class StaticMembers<T> {

    @Testable
    private static String label = "static";

    @Testable
    private static final int CONSTANT = 42;

    @Testable
    private static int counter;

    @Testable
    private T instanceValue;

    @Testable
    private static int add(final int left, final int right) {
        return left + right;
    }

    @Testable
    @SafeVarargs
    private static <V> List<V> listOf(final V... values) {
        return Arrays.asList(values);
    }

    @Testable
    private int sum(final int... values) {
        return Arrays.stream(values).sum();
    }

    @Testable
    protected static void increment() {
        counter++;
    }
}
