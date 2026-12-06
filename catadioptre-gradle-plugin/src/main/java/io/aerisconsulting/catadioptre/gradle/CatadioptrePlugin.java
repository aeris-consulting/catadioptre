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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.file.Directory;
import org.gradle.api.plugins.PluginManager;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSetContainer;

/**
 * Gradle plugin configuring a project to use Catadioptre: the annotations, the reflection library for the test
 * sources, the processor generating the proxies and the generated proxies added to the test sources.
 *
 * <ul>
 *     <li>Java projects use the annotation processor and the Java reflection library.</li>
 *     <li>Kotlin projects use the Kotlin reflection library and KSP, applied when missing. They use KAPT
 *     instead when the plugin kotlin-kapt is applied before Catadioptre and KSP is not.</li>
 * </ul>
 *
 * <p>The generated proxies are declared as outputs of the processing task, so that they are restored from the
 * build cache with the compiled classes.</p>
 *
 * <p>The libraries are added in the version of the plugin, unless overridden with {@link CatadioptreExtension#getVersion()}
 * or the Gradle property {@value CatadioptreExtension#VERSION_PROPERTY}.</p>
 *
 * @author Eric Jessé
 */
public class CatadioptrePlugin implements Plugin<Project> {

    static final String GROUP = "io.aeris-consulting";

    static final String JAVA_PLUGIN = "java";

    static final String KOTLIN_JVM_PLUGIN = "org.jetbrains.kotlin.jvm";

    static final String KAPT_PLUGIN = "org.jetbrains.kotlin.kapt";

    static final String KSP_PLUGIN = "com.google.devtools.ksp";

    /**
     * Directory where the Java annotation processor writes the proxies, next to the generated main sources.
     */
    static final String JAVA_PROXIES_DIRECTORY = "generated/sources/annotationProcessor/java/catadioptre";

    /**
     * Directory where the KAPT processor writes the proxies, next to the KAPT generated main sources.
     */
    static final String KAPT_PROXIES_DIRECTORY = "generated/source/kaptKotlin/catadioptre";

    static final String KAPT_JAVA_PROXIES_DIRECTORY = "generated/source/kapt/catadioptre";

    /**
     * Directory where the KSP processor writes the proxies, provided as KSP argument.
     */
    static final String KSP_PROXIES_DIRECTORY = "generated/catadioptre/kotlin";

    static final String PROXIES_OUTPUT_PROPERTY = "catadioptreProxies";

    static final String RESOURCES_OUTPUT_PROPERTY = "catadioptreResources";

    private static final String JAVA_PROXIES_OUTPUT_PROPERTY = "catadioptreJavaProxies";

    private static final String JAVA_RESOURCES_OUTPUT_PROPERTY = "catadioptreJavaResources";

    /**
     * Suffix of the directory where the processors write the GraalVM reachability metadata of the proxies,
     * next to the directory of the proxies.
     */
    private static final String RESOURCES_DIRECTORY_SUFFIX = "-resources";

    @Override
    public void apply(final Project project) {
        final CatadioptreExtension extension = project.getExtensions()
                .create(CatadioptreExtension.NAME, CatadioptreExtension.class);
        extension.getVersion().convention(
                project.getProviders().gradleProperty(CatadioptreExtension.VERSION_PROPERTY).orElse(readVersion())
        );
        // The coordinates are evaluated lazily, so that the version can be overridden after the plugin is applied.
        final Libraries libraries = new Libraries(extension.getVersion());
        final PluginManager pluginManager = project.getPluginManager();

        // The Kotlin projects are configured as soon as Kotlin is applied, because KSP and KAPT consider their
        // processors when configuring the compilations.
        pluginManager.withPlugin(KOTLIN_JVM_PLUGIN, kotlin -> {
            final DependencyHandler dependencies = project.getDependencies();
            dependencies.addProvider("compileOnly", libraries.annotations);
            dependencies.addProvider("testImplementation", libraries.of("catadioptre-kotlin"));
            // The Java sources of a Kotlin project get the Java proxies: KAPT runs the Java processor itself,
            // otherwise the Java compiler does.
            if (!pluginManager.hasPlugin(KSP_PLUGIN) && pluginManager.hasPlugin(KAPT_PLUGIN)) {
                KotlinConfiguration.configureKapt(project, libraries.annotations);
                addJavaProxies(project, KAPT_JAVA_PROXIES_DIRECTORY, "kaptKotlin");
            } else {
                pluginManager.apply(KSP_PLUGIN);
                KotlinConfiguration.configureKsp(project, libraries.annotations);
                dependencies.addProvider("annotationProcessor", libraries.annotations);
                addJavaProxies(project, JAVA_PROXIES_DIRECTORY, "compileJava");
            }
        });

        // A project is only known as a pure Java project once evaluated.
        project.afterEvaluate(evaluated -> {
            if (!pluginManager.hasPlugin(JAVA_PLUGIN)) {
                throw new GradleException(
                        "The Catadioptre plugin requires the plugin java or org.jetbrains.kotlin.jvm in the project " + project.getPath());
            }
            if (!pluginManager.hasPlugin(KOTLIN_JVM_PLUGIN)) {
                configureJava(project, libraries);
            }
        });
    }

    private void configureJava(final Project project, final Libraries libraries) {
        final DependencyHandler dependencies = project.getDependencies();
        dependencies.addProvider("compileOnly", libraries.annotations);
        dependencies.addProvider("annotationProcessor", libraries.annotations);
        dependencies.addProvider("testImplementation", libraries.of("catadioptre-java"));
        addJavaProxies(project, JAVA_PROXIES_DIRECTORY, "compileJava");
    }

    /**
     * Adds the Java proxies generated by {@code processingTask} into {@code proxiesDirectory} to the test sources.
     * The reflection library they use is provided by catadioptre-java, which catadioptre-kotlin depends on.
     */
    private static void addJavaProxies(final Project project, final String proxiesDirectory,
                                       final String processingTask) {
        final Provider<Directory> proxies = project.getLayout().getBuildDirectory().dir(proxiesDirectory);
        final Provider<Directory> resources = addTestResources(project, proxiesDirectory, processingTask);
        project.getExtensions().getByType(SourceSetContainer.class).getByName("test").getJava().srcDir(proxies);
        project.getTasks().matching(task -> task.getName().equals(processingTask)).configureEach(task -> {
            task.getOutputs().dir(proxies).withPropertyName(JAVA_PROXIES_OUTPUT_PROPERTY);
            task.getOutputs().dir(resources).withPropertyName(JAVA_RESOURCES_OUTPUT_PROPERTY);
        });
    }

    /**
     * Adds the directory where the processor writes the GraalVM reachability metadata of the proxies to the test
     * resources, so that the tests can run in a native image, without adding it to the main resources.
     *
     * @param project          the configured project
     * @param proxiesDirectory the directory of the proxies, relative to the build directory
     * @param processingTask   the name of the task running the processor, which generates the resources
     * @return the directory of the generated resources
     */
    static Provider<Directory> addTestResources(final Project project, final String proxiesDirectory,
                                                final String processingTask) {
        final Provider<Directory> resources =
                project.getLayout().getBuildDirectory().dir(proxiesDirectory + RESOURCES_DIRECTORY_SUFFIX);
        project.getExtensions().getByType(SourceSetContainer.class).getByName("test").getResources()
                .srcDir(project.files(resources).builtBy(processingTask));
        return resources;
    }

    /**
     * Coordinates of the Catadioptre libraries, in the configured version.
     */
    static final class Libraries {

        private final Provider<String> version;

        final Provider<String> annotations;

        Libraries(final Provider<String> version) {
            this.version = version;
            this.annotations = of("catadioptre-annotations");
        }

        Provider<String> of(final String artifact) {
            return version.map(value -> GROUP + ":" + artifact + ":" + value);
        }
    }

    private static String readVersion() {
        try (InputStream input = CatadioptrePlugin.class.getResourceAsStream("/catadioptre-gradle-plugin.properties")) {
            final Properties properties = new Properties();
            properties.load(input);
            return properties.getProperty("version");
        } catch (IOException e) {
            throw new UncheckedIOException("The version of Catadioptre could not be read", e);
        }
    }
}
