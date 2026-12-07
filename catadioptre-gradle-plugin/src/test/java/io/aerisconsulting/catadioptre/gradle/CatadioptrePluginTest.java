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

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Functional tests of the {@link CatadioptrePlugin}, on the oldest supported version of Gradle and on the one running
 * the build.
 *
 * @author Eric Jessé
 */
class CatadioptrePluginTest {

    private static final String PLUGIN_VERSION = System.getProperty("catadioptre.test.pluginVersion");

    @TempDir
    Path projectDirectory;

    static Stream<String> gradleVersions() {
        return Stream.of(TestProject.minimumGradleVersion(), TestProject.CURRENT_GRADLE);
    }

    @ParameterizedTest(name = "Gradle {0}")
    @MethodSource("gradleVersions")
    void shouldConfigureJavaProject(final String gradleVersion) {
        final List<String> configuration = new TestProject(projectDirectory, gradleVersion)
                .buildScript("plugins {\n  id 'java'\n  id 'io.aeris-consulting.catadioptre'\n}")
                .inspect();

        assertThat(configuration).contains(
                "dependency:compileOnly=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:annotationProcessor=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:testImplementation=catadioptre-java:" + PLUGIN_VERSION,
                "testSource=build/generated/sources/annotationProcessor/java/catadioptre",
                "output:compileJava=build/generated/sources/annotationProcessor/java/catadioptre",
                "testResource=build/generated/sources/annotationProcessor/java/catadioptre-resources",
                "output:compileJava=build/generated/sources/annotationProcessor/java/catadioptre-resources"
        ).noneMatch(line -> line.contains("catadioptre-kotlin") || isGeneratedMainResource(line));
    }

    @ParameterizedTest(name = "Gradle {0}")
    @MethodSource("gradleVersions")
    void shouldConfigureKotlinProjectWithKsp(final String gradleVersion) {
        final List<String> configuration = new TestProject(projectDirectory, gradleVersion)
                .buildScript("plugins {\n  id 'org.jetbrains.kotlin.jvm'\n  id 'io.aeris-consulting.catadioptre'\n}")
                .inspect();

        assertThat(configuration).contains(
                "plugin:ksp=true",
                "plugin:kapt=false",
                "dependency:compileOnly=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:ksp=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:testImplementation=catadioptre-kotlin:" + PLUGIN_VERSION,
                "testSource=build/generated/catadioptre/kotlin",
                "output:kspKotlin=build/generated/catadioptre/kotlin",
                "testResource=build/generated/catadioptre/kotlin-resources",
                "output:kspKotlin=build/generated/catadioptre/kotlin-resources",
                // The Java sources of the project are processed by the Java compiler.
                "dependency:annotationProcessor=catadioptre-annotations:" + PLUGIN_VERSION,
                "testSource=build/generated/sources/annotationProcessor/java/catadioptre",
                "output:compileJava=build/generated/sources/annotationProcessor/java/catadioptre",
                "testResource=build/generated/sources/annotationProcessor/java/catadioptre-resources",
                "output:compileJava=build/generated/sources/annotationProcessor/java/catadioptre-resources"
        ).noneMatch(line -> line.startsWith("dependency:kapt") || isGeneratedMainResource(line));
    }

    @ParameterizedTest(name = "Gradle {0}")
    @MethodSource("gradleVersions")
    void shouldConfigureKotlinProjectWithKaptWhenAppliedBefore(final String gradleVersion) {
        final List<String> configuration = new TestProject(projectDirectory, gradleVersion)
                .buildScript("plugins {\n  id 'org.jetbrains.kotlin.jvm'\n  id 'org.jetbrains.kotlin.kapt'\n"
                        + "  id 'io.aeris-consulting.catadioptre'\n}")
                .inspect();

        assertThat(configuration).contains(
                "plugin:ksp=false",
                "plugin:kapt=true",
                "kapt:mapDiagnosticLocations=true",
                "dependency:compileOnly=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:kapt=catadioptre-annotations:" + PLUGIN_VERSION,
                "dependency:testImplementation=catadioptre-kotlin:" + PLUGIN_VERSION,
                "testSource=build/generated/source/kaptKotlin/catadioptre",
                "output:kaptKotlin=build/generated/source/kaptKotlin/catadioptre",
                "testResource=build/generated/source/kaptKotlin/catadioptre-resources",
                "output:kaptKotlin=build/generated/source/kaptKotlin/catadioptre-resources",
                // The Java sources of the project are processed by KAPT.
                "testSource=build/generated/source/kapt/catadioptre",
                "output:kaptKotlin=build/generated/source/kapt/catadioptre",
                "testResource=build/generated/source/kapt/catadioptre-resources",
                "output:kaptKotlin=build/generated/source/kapt/catadioptre-resources"
        ).noneMatch(line -> line.startsWith("dependency:ksp") || line.startsWith("dependency:annotationProcessor")
                || isGeneratedMainResource(line));
    }

    /**
     * The GraalVM reachability metadata of the proxies must not be packaged with the main resources.
     */
    private static boolean isGeneratedMainResource(final String line) {
        return line.startsWith("mainResource=") && line.contains("catadioptre");
    }

    @Test
    void shouldPreferKspWhenKaptAndKspAreApplied() {
        final List<String> configuration = new TestProject(projectDirectory, TestProject.CURRENT_GRADLE)
                .buildScript("plugins {\n  id 'org.jetbrains.kotlin.jvm'\n  id 'org.jetbrains.kotlin.kapt'\n"
                        + "  id 'com.google.devtools.ksp'\n  id 'io.aeris-consulting.catadioptre'\n}")
                .inspect();

        assertThat(configuration)
                .contains("dependency:ksp=catadioptre-annotations:" + PLUGIN_VERSION, "kapt:mapDiagnosticLocations=false")
                .noneMatch(line -> line.startsWith("dependency:kapt"));
    }

    @Test
    void shouldKeepTheMappingOfTheKaptDiagnosticsDisabledByTheProject() {
        final List<String> configuration = new TestProject(projectDirectory, TestProject.CURRENT_GRADLE)
                .buildScript("plugins {\n  id 'org.jetbrains.kotlin.jvm'\n  id 'org.jetbrains.kotlin.kapt'\n"
                        + "  id 'io.aeris-consulting.catadioptre'\n}\nkapt { mapDiagnosticLocations = false }")
                .inspect();

        assertThat(configuration).contains("kapt:mapDiagnosticLocations=false");
    }

    @ParameterizedTest(name = "Gradle {0}")
    @MethodSource("gradleVersions")
    void shouldOverrideVersionWithExtension(final String gradleVersion) {
        final List<String> configuration = new TestProject(projectDirectory, gradleVersion)
                .buildScript("plugins {\n  id 'org.jetbrains.kotlin.jvm'\n  id 'io.aeris-consulting.catadioptre'\n}\n"
                        + "catadioptre {\n  version = '0.9.9'\n}")
                // The extension takes precedence over the Gradle property.
                .inspect("-Pcatadioptre.version=0.8.8");

        assertThat(configuration).contains(
                "dependency:compileOnly=catadioptre-annotations:0.9.9",
                "dependency:ksp=catadioptre-annotations:0.9.9",
                "dependency:testImplementation=catadioptre-kotlin:0.9.9"
        ).noneMatch(line -> line.contains(PLUGIN_VERSION) || line.contains("0.8.8"));
    }

    @Test
    void shouldOverrideVersionWithExtensionInKotlinDsl() {
        final TestProject project = new TestProject(projectDirectory, TestProject.CURRENT_GRADLE);
        project.write("build.gradle.kts", String.join("\n",
                "plugins {",
                "    java",
                "    id(\"io.aeris-consulting.catadioptre\")",
                "}",
                "catadioptre {",
                "    version = \"0.9.9\"",
                "}",
                "tasks.register(\"printVersions\") {",
                "    val versions = configurations[\"annotationProcessor\"].dependencies.map { it.version }",
                "    doLast { println(\"CATADIOPTRE \" + versions) }",
                "}"
        ));

        assertThat(project.build("printVersions", "-q").getOutput()).contains("CATADIOPTRE [0.9.9]");
    }

    @ParameterizedTest(name = "Gradle {0}")
    @MethodSource("gradleVersions")
    void shouldOverrideVersionWithGradleProperty(final String gradleVersion) {
        final List<String> configuration = new TestProject(projectDirectory, gradleVersion)
                .buildScript("plugins {\n  id 'java'\n  id 'io.aeris-consulting.catadioptre'\n}")
                .inspect("-Pcatadioptre.version=0.8.8");

        assertThat(configuration).contains(
                "dependency:compileOnly=catadioptre-annotations:0.8.8",
                "dependency:annotationProcessor=catadioptre-annotations:0.8.8",
                "dependency:testImplementation=catadioptre-java:0.8.8"
        );
    }

    @Test
    void shouldFailWithoutJavaOrKotlinPlugin() {
        final BuildResult result = new TestProject(projectDirectory, TestProject.CURRENT_GRADLE)
                .buildScript("plugins {\n  id 'io.aeris-consulting.catadioptre'\n}")
                .runner("help")
                .buildAndFail();

        assertThat(result.getOutput()).contains(
                "The Catadioptre plugin requires the plugin java or org.jetbrains.kotlin.jvm in the project :");
    }

    /**
     * Builds a Java project with the published version 0.6.5 of the libraries, resolved from Maven Central, to verify
     * that the proxies are generated, compiled with the tests and restored from the build cache after a clean.
     */
    @Test
    void shouldGenerateJavaProxiesAndRestoreThemFromBuildCache() {
        final TestProject project = new TestProject(projectDirectory, TestProject.CURRENT_GRADLE)
                .write("settings.gradle", String.join("\n",
                        "rootProject.name = 'catadioptre-test'",
                        "buildCache { local { directory = new File(rootDir, 'build-cache') } }"
                ))
                .write("src/main/java/example/Greeter.java", String.join("\n",
                        "package example;",
                        "import io.aerisconsulting.catadioptre.Testable;",
                        "class Greeter {",
                        "    @Testable",
                        "    private String greet(String name) { return \"Hello \" + name; }",
                        "}"
                ))
                .write("src/test/java/example/GreeterTest.java", String.join("\n",
                        "package example;",
                        "import org.junit.jupiter.api.Assertions;",
                        "import org.junit.jupiter.api.Test;",
                        "class GreeterTest {",
                        "    @Test",
                        "    void shouldGreet() {",
                        "        Assertions.assertEquals(\"Hello you\", TestableGreeter.greet(new Greeter(), \"you\"));",
                        "    }",
                        "}"
                ))
                .buildScript(String.join("\n",
                        "plugins {",
                        "  id 'java'",
                        "  id 'io.aeris-consulting.catadioptre'",
                        "}",
                        "catadioptre { version = '0.6.5' }",
                        "repositories { mavenCentral() }",
                        "dependencies {",
                        "  testImplementation 'org.junit.jupiter:junit-jupiter:5.14.1'",
                        "  testRuntimeOnly 'org.junit.platform:junit-platform-launcher'",
                        "}",
                        "tasks.named('test') { useJUnitPlatform() }"
                ));
        final Path proxy = project.directory()
                .resolve("build/generated/sources/annotationProcessor/java/catadioptre/example/TestableGreeter.java");

        assertThat(project.build("test", "--build-cache").task(":test").getOutcome()).isEqualTo(TaskOutcome.SUCCESS);
        assertThat(proxy).exists();

        project.build("clean");
        assertThat(proxy).doesNotExist();

        final BuildResult restored = project.build("compileJava", "--build-cache");
        assertThat(restored.task(":compileJava").getOutcome()).isEqualTo(TaskOutcome.FROM_CACHE);
        assertThat(proxy).exists();
        assertThat(project.build("test", "--rerun", "--build-cache").task(":test").getOutcome())
                .isEqualTo(TaskOutcome.SUCCESS);
    }
}
