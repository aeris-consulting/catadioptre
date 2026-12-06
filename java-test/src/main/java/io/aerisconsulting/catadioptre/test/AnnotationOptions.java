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

/**
 * Fields whose proxies are restricted by the options of the annotation.
 */
@SuppressWarnings("unused")
public class AnnotationOptions {

    @Testable(setter = false, clearer = false)
    private String readOnly = "read";

    @Testable(getter = false)
    private String writeOnly = "write";

    public String getWriteOnly() {
        return writeOnly;
    }
}
