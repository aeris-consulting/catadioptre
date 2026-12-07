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
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;

/**
 * Project built with Gradle TestKit to verify the Catadioptre plugin, with the plugin under test in its classpath.
 *
 * @author Eric Jessé
 */
final class TestProject {

    /**
     * Version of Gradle running the build, used when no other version is specified.
     */
    static final String CURRENT_GRADLE = "current";

    /**
     * Task printing how the plugin configured the project, without resolving any dependency.
     */
    private static final String INSPECTION_TASK = String.join("\n",
            "tasks.register('inspectCatadioptre') {",
            "    def lines = []",
            "    ['compileOnly', 'annotationProcessor', 'testImplementation', 'ksp', 'kapt'].each { name ->",
            "        configurations.findByName(name)?.dependencies?.findAll { it.group == 'io.aeris-consulting' }?.each {",
            "            lines << \"dependency:$name=${it.name}:${it.version}\"",
            "        }",
            "    }",
            "    def relative = { File file -> projectDir.toPath().relativize(file.toPath()).toString().replace('\\\\', '/') }",
            "    sourceSets.test.java.srcDirs.each { lines << \"testSource=${relative(it)}\" }",
            "    sourceSets.test.resources.srcDirs.each { lines << \"testResource=${relative(it)}\" }",
            "    sourceSets.main.resources.srcDirs.each { lines << \"mainResource=${relative(it)}\" }",
            "    if (project.extensions.findByName('kotlin') != null) {",
            "        kotlin.sourceSets.test.kotlin.srcDirs.each { lines << \"testSource=${relative(it)}\" }",
            "    }",
            "    tasks.matching { it.name in ['compileJava', 'kspKotlin', 'kaptKotlin'] }.each { task ->",
            "        task.outputs.files.each { lines << \"output:${task.name}=${relative(it)}\" }",
            "    }",
            "    lines << \"plugin:ksp=${plugins.hasPlugin('com.google.devtools.ksp')}\"",
            "    lines << \"plugin:kapt=${plugins.hasPlugin('org.jetbrains.kotlin.kapt')}\"",
            "    if (project.extensions.findByName('kapt') != null) {",
            "        lines << \"kapt:mapDiagnosticLocations=${kapt.mapDiagnosticLocations}\"",
            "    }",
            "    doLast { lines.each { println 'CATADIOPTRE ' + it } }",
            "}",
            ""
    );

    private final Path directory;

    private final String gradleVersion;

    TestProject(final Path directory, final String gradleVersion) {
        this.directory = directory;
        this.gradleVersion = gradleVersion;
        write("settings.gradle", "rootProject.name = 'catadioptre-test'\n");
        if (!CURRENT_GRADLE.equals(gradleVersion)) {
            // The oldest versions of Gradle cannot run on the latest JVMs.
            final String javaHome = System.getProperty("catadioptre.test.minimumGradleJavaHome");
            write("gradle.properties", "org.gradle.java.home=" + javaHome.replace("\\", "/") + "\n");
        }
    }

    static String minimumGradleVersion() {
        return System.getProperty("catadioptre.test.minimumGradleVersion");
    }

    Path directory() {
        return directory;
    }

    TestProject write(final String relativePath, final String content) {
        final Path file = directory.resolve(relativePath);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return this;
    }

    /**
     * Writes the Groovy build script, adding the inspection task.
     */
    TestProject buildScript(final String content) {
        return write("build.gradle", content + "\n" + INSPECTION_TASK);
    }

    GradleRunner runner(final String... arguments) {
        final List<String> allArguments = new ArrayList<>(Arrays.asList(arguments));
        allArguments.add("--stacktrace");
        final GradleRunner runner = GradleRunner.create()
                .withProjectDir(directory.toFile())
                .withPluginClasspath()
                .withArguments(allArguments)
                .forwardOutput();
        return CURRENT_GRADLE.equals(gradleVersion) ? runner : runner.withGradleVersion(gradleVersion);
    }

    BuildResult build(final String... arguments) {
        return runner(arguments).build();
    }

    /**
     * Runs the inspection task and returns the configuration printed by it.
     */
    List<String> inspect(final String... arguments) {
        final List<String> allArguments = new ArrayList<>(Arrays.asList(arguments));
        allArguments.add(0, "inspectCatadioptre");
        allArguments.add("-q");
        return build(allArguments.toArray(new String[0])).getOutput().lines()
                .filter(line -> line.startsWith("CATADIOPTRE "))
                .map(line -> line.substring("CATADIOPTRE ".length()))
                .collect(Collectors.toList());
    }
}
