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

import java.util.Collections;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.process.CommandLineArgumentProvider;

/**
 * KSP argument providing the directory where the Catadioptre symbol processor writes the proxies,
 * declared as output of the KSP tasks, together with the one of the generated test resources.
 *
 * @author Eric Jessé
 */
public abstract class CatadioptreKspArguments implements CommandLineArgumentProvider {

    /**
     * Name of the KSP argument, read by the Catadioptre symbol processor.
     */
    static final String GENERATED_DIRECTORY_ARGUMENT = "catadioptre.generated";

    /**
     * Directory where the symbol processor writes the proxies, declared as an output of the KSP task to be cached.
     *
     * @return the directory of the generated proxies
     */
    @OutputDirectory
    public abstract DirectoryProperty getGeneratedDirectory();

    /**
     * Directory where the symbol processor writes the GraalVM reachability metadata of the proxies, next to
     * {@link #getGeneratedDirectory()}, declared as an output of the KSP task to be cached.
     *
     * @return the directory of the generated test resources
     */
    @OutputDirectory
    public abstract DirectoryProperty getGeneratedResourcesDirectory();

    @Override
    public Iterable<String> asArguments() {
        return Collections.singletonList(
                GENERATED_DIRECTORY_ARGUMENT + "=" + getGeneratedDirectory().get().getAsFile().getAbsolutePath()
        );
    }
}
