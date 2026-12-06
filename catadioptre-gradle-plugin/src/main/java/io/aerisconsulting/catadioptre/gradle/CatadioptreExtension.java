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
package io.aerisconsulting.catadioptre.gradle;

import org.gradle.api.provider.Property;

/**
 * Configuration of the Catadioptre plugin, available as {@code catadioptre { }} in the build scripts.
 *
 * @author Eric Jessé
 */
public abstract class CatadioptreExtension {

    /**
     * Name of the extension in the build scripts.
     */
    static final String NAME = "catadioptre";

    /**
     * Name of the Gradle property overriding the version of the Catadioptre libraries, for example in gradle.properties.
     */
    static final String VERSION_PROPERTY = "catadioptre.version";

    /**
     * Version of the Catadioptre libraries (annotations, processors and reflection utils) added to the project.
     *
     * <p>It defaults to the Gradle property {@value #VERSION_PROPERTY} when set, to the version of the plugin otherwise.
     * Overriding it lets you use a fixed version of the libraries without changing the version of the plugin.</p>
     *
     * @return the version of the Catadioptre libraries
     */
    public abstract Property<String> getVersion();
}
