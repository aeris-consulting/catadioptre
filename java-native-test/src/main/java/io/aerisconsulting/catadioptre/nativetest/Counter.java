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

import io.aerisconsulting.catadioptre.Testable;
import java.util.List;

/**
 * Class with private members of different kinds, to verify the reachability metadata of the Java proxies.
 */
public class Counter extends Parent {

    @Testable
    private static String prefix = "#";

    @Testable
    private static String format(final int value) {
        return prefix + value;
    }

    @Testable
    private final int initial;

    @Testable
    private int count;

    @Testable
    private String label = "counter";

    public Counter(final int initial) {
        this.initial = initial;
        this.count = initial;
    }

    @Testable
    private int add(final int value, final Integer... others) {
        count += value;
        for (final Integer other : others) {
            count += other;
        }
        return count;
    }

    @Testable
    private String describe(final String prefix, final List<String> suffixes) {
        return prefix + label + String.join("", suffixes);
    }

    @Testable
    private void reset() {
        count = initial;
    }
}
