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
package io.aerisconsulting.catadioptre.graalvm;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * GraalVM reachability metadata declaring the members the proxies of a class access by reflection,
 * so that the tests using the proxies can run in a native image.
 *
 * <p>The metadata is written in the directory of the generated test resources, in a folder dedicated to the class
 * whose members are proxied, so that the incremental processing of a class does not affect the others.
 * Two files are written: {@value #UNIFIED_FILE_NAME} for GraalVM 23 and later, and {@value #LEGACY_FILE_NAME}
 * for the older versions.</p>
 *
 * @author Eric Jessé
 */
public final class ReflectionMetadata {

    /**
     * File of the reachability metadata, read by GraalVM for JDK 23 and later.
     */
    public static final String UNIFIED_FILE_NAME = "reachability-metadata.json";

    /**
     * File of the reflection configuration, read by all GraalVM versions.
     */
    public static final String LEGACY_FILE_NAME = "reflect-config.json";

    /**
     * Folder of the native image configuration, relative to the root of the resources.
     */
    public static final String METADATA_FOLDER = "META-INF/native-image/catadioptre";

    private static final String RESOURCES_DIRECTORY_SUFFIX = "-resources";

    private final Map<String, TypeMetadata> types = new LinkedHashMap<>();

    /**
     * Determines the directory of the generated test resources, from the one of the generated proxies.
     * The Catadioptre Gradle plugin adds it to the test resources.
     *
     * @param proxiesDirectory the directory where the proxies are generated
     * @return the directory where the reachability metadata is written
     */
    public static File resourcesDirectoryOf(final File proxiesDirectory) {
        return new File(proxiesDirectory.getParentFile(), proxiesDirectory.getName() + RESOURCES_DIRECTORY_SUFFIX);
    }

    /**
     * Declares a type accessed by reflection.
     *
     * @param binaryName the binary name of the type, as returned by {@link Class#getName()}
     * @return the metadata of the type, to complete
     */
    public TypeMetadata type(final String binaryName) {
        return types.computeIfAbsent(binaryName, TypeMetadata::new);
    }

    /**
     * Specifies whether no type was declared.
     *
     * @return {@code true} when there is nothing to write
     */
    public boolean isEmpty() {
        return types.isEmpty();
    }

    /**
     * Writes the metadata files into the folder dedicated to {@code proxiedType}.
     *
     * @param resourcesDirectory the root directory of the generated resources
     * @param proxiedType        binary name of the class whose members are proxied
     */
    public void writeTo(final File resourcesDirectory, final String proxiedType) {
        if (isEmpty()) {
            return;
        }
        final File folder = new File(resourcesDirectory, METADATA_FOLDER + "/" + proxiedType);
        try {
            Files.createDirectories(folder.toPath());
            write(new File(folder, UNIFIED_FILE_NAME), "{\n  \"reflection\": " + toJson("    ", false) + "\n}\n");
            write(new File(folder, LEGACY_FILE_NAME), toJson("  ", true) + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(final File file, final String content) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write(content);
        }
    }

    private String toJson(final String indent, final boolean legacy) {
        return types.values().stream()
                .map(type -> type.toJson(indent, legacy))
                .collect(Collectors.joining(",\n", "[\n", "\n" + indent.substring(2) + "]"));
    }

    private static String quote(final String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * Members of a type accessed by reflection.
     */
    public static final class TypeMetadata {

        private final String name;

        private boolean allDeclaredMembers;

        private final Set<String> fields = new LinkedHashSet<>();

        // Methods by signature, to declare each overload once.
        private final Map<String, String> methods = new LinkedHashMap<>();

        private TypeMetadata(final String name) {
            this.name = name;
        }

        /**
         * Declares all the fields, methods and constructors of the type, as required by the Kotlin reflection.
         *
         * @return this metadata
         */
        public TypeMetadata allDeclaredMembers() {
            allDeclaredMembers = true;
            return this;
        }

        /**
         * Declares a field read or written by reflection.
         *
         * @param fieldName the name of the field
         * @return this metadata
         */
        public TypeMetadata field(final String fieldName) {
            fields.add(fieldName);
            return this;
        }

        /**
         * Declares a method invoked by reflection.
         *
         * @param methodName     the name of the method
         * @param parameterTypes the binary names of the erased types of the parameters
         * @return this metadata
         */
        public TypeMetadata method(final String methodName, final List<String> parameterTypes) {
            methods.put(methodName + parameterTypes, "{ \"name\": " + quote(methodName) + ", \"parameterTypes\": "
                    + parameterTypes.stream().map(ReflectionMetadata::quote).collect(Collectors.joining(", ", "[", "]"))
                    + " }");
            return this;
        }

        private String toJson(final String indent, final boolean legacy) {
            final String memberIndent = indent + "  ";
            final List<String> attributes = new ArrayList<>();
            attributes.add(memberIndent + (legacy ? "\"name\": " : "\"type\": ") + quote(name));
            if (allDeclaredMembers) {
                attributes.add(memberIndent + "\"allDeclaredFields\": true");
                attributes.add(memberIndent + "\"allDeclaredMethods\": true");
                attributes.add(memberIndent + "\"allDeclaredConstructors\": true");
            }
            if (!fields.isEmpty()) {
                // The legacy format requires an explicit permission to write the final fields.
                final String writable = legacy ? ", \"allowWrite\": true" : "";
                attributes.add(fields.stream()
                        .map(field -> memberIndent + "  { \"name\": " + quote(field) + writable + " }")
                        .collect(Collectors.joining(",\n", memberIndent + "\"fields\": [\n",
                                "\n" + memberIndent + "]")));
            }
            if (!methods.isEmpty()) {
                attributes.add(methods.values().stream()
                        .map(method -> memberIndent + "  " + method)
                        .collect(Collectors.joining(",\n", memberIndent + "\"methods\": [\n",
                                "\n" + memberIndent + "]")));
            }
            return attributes.stream().collect(Collectors.joining(",\n", indent + "{\n", "\n" + indent + "}"));
        }
    }
}
