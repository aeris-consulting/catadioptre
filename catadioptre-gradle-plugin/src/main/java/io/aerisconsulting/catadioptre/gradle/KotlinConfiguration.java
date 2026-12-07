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

import static io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin.KAPT_PROXIES_DIRECTORY;
import static io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin.KSP_PROXIES_DIRECTORY;
import static io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin.PROXIES_OUTPUT_PROPERTY;
import static io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin.RESOURCES_OUTPUT_PROPERTY;
import static io.aerisconsulting.catadioptre.gradle.CatadioptrePlugin.addTestResources;

import com.google.devtools.ksp.gradle.KspExtension;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension;
import org.jetbrains.kotlin.gradle.plugin.KaptExtension;

/**
 * Configuration of the Kotlin projects, isolated from {@link CatadioptrePlugin} so that the Kotlin and KSP classes
 * are only loaded in Kotlin projects.
 *
 * @author Eric Jessé
 */
final class KotlinConfiguration {

    private KotlinConfiguration() {
    }

    /**
     * Generates the proxies with KSP, into a directory provided as KSP argument.
     */
    static void configureKsp(final Project project, final Provider<String> annotations) {
        project.getDependencies().addProvider("ksp", annotations);

        final Provider<Directory> proxies = project.getLayout().getBuildDirectory().dir(KSP_PROXIES_DIRECTORY);
        final CatadioptreKspArguments arguments = project.getObjects().newInstance(CatadioptreKspArguments.class);
        arguments.getGeneratedDirectory().set(proxies);
        arguments.getGeneratedResourcesDirectory().set(addTestResources(project, KSP_PROXIES_DIRECTORY, "kspKotlin"));
        // The directories are outputs of the KSP tasks, since the arguments provider declares them.
        project.getExtensions().getByType(KspExtension.class).arg(arguments);
        addToTestSources(project, proxies);
    }

    /**
     * Generates the proxies with KAPT, the processor writing them next to the KAPT generated main sources.
     */
    static void configureKapt(final Project project, final Provider<String> annotations) {
        project.getDependencies().addProvider("kapt", annotations);
        // Reports the warnings of the processor at the Kotlin declarations instead of the Java stubs of KAPT.
        // Configured when the plugin is applied, so that the build script of the project can still disable it.
        project.getExtensions().getByType(KaptExtension.class).setMapDiagnosticLocations(true);

        final Provider<Directory> proxies = project.getLayout().getBuildDirectory().dir(KAPT_PROXIES_DIRECTORY);
        final Provider<Directory> resources = addTestResources(project, KAPT_PROXIES_DIRECTORY, "kaptKotlin");
        project.getTasks().matching(task -> task.getName().equals("kaptKotlin")).configureEach(task -> {
            task.getOutputs().dir(proxies).withPropertyName(PROXIES_OUTPUT_PROPERTY);
            task.getOutputs().dir(resources).withPropertyName(RESOURCES_OUTPUT_PROPERTY);
        });
        addToTestSources(project, proxies);
    }

    private static void addToTestSources(final Project project, final Provider<Directory> proxies) {
        project.getExtensions().getByType(KotlinJvmProjectExtension.class)
                .getSourceSets().getByName("test").getKotlin().srcDir(proxies);
    }
}
