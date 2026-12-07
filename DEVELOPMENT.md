# Development notes

Implementation notes for the contributors to Catadioptre, one section per change. The user documentation is in the
folder `docs`.

## Build and compatibility (CAT-11)

- Catadioptre is built with Kotlin 2.3.21 and Gradle 9.9.3, and the artifacts target the Java 11 bytecode.
- The tests run by default on the JVM running Gradle. The Gradle property `testJavaVersion` runs them on another
  JVM, for example `./gradlew check -PtestJavaVersion=17`. The JDK is provisioned by the Foojay toolchain resolver
  when it is not installed.
- The CI matrix runs the tests on the Java LTS versions 11, 17, 21 and 25, the build itself running on Java 25.
- KAPT runs in K2 mode.
- The published modules (`catadioptre-*`) are compiled with the API and language versions 2.0 and
  `coreLibrariesVersion` 2.0.21, so that their metadata is readable by Kotlin 1.9 and later, and that they do not
  upgrade `kotlin-stdlib` and `kotlin-reflect` in the projects. The compiler stays on Kotlin 2.3: the language
  version 2.0 is deprecated by Kotlin 2.3, its warning is suppressed.
- The processors run in their own classpath: `kotlin-metadata-jvm` stays on the latest version, to read the
  metadata of the classes compiled with the latest Kotlin.
- Verified with consumer projects compiling and running proxies with Kotlin 1.9.25, 2.0.21, 2.1.21, 2.2.21 and
  2.3.21.

## Kotlin proxies with KSP (CAT-12)

- `catadioptre-annotations` contains a KSP symbol processor, generating the same extension functions as the KAPT
  processor, so that projects dropping KAPT keep using Catadioptre.
- Both processors describe the proxies with a common model (`ProxyFunction`, `ProxyProperty`), rendered by a single
  `ProxyGenerator`. The KAPT output is unchanged.
- KSP gives the Kotlin types as declared in the source code, which removes the limitations of the Kotlin metadata
  read by KAPT: `error.NonExistentClass`, `kotlin.Comparator` without type arguments, lost nullability.
- The proxies belong to the test sources, while KSP runs on the main ones: they are written into the directory given
  by the KSP argument `catadioptre.generated`, instead of the KSP outputs.
- The module `kotlin-test` runs the Kotlin tests with KSP, and `kotlin-kapt-test` runs the same sources and tests
  with KAPT.

## Kotlin member extensions (CAT-14)

- The reflection utils `invokeInvisibleExtension`, `coInvokeInvisibleExtension`, `getExtensionProperty`,
  `setExtensionProperty` and `clearExtensionProperty` take the extension receiver after the member name. The
  overloads are selected by the type of the receiver.
- `invokeInvisible` no longer considers the member extension functions, and the positional matching of the arguments
  ignores the instance and extension receiver parameters.
- The proxies (KAPT and KSP) take the extension receiver as first parameter, named `receiver`, unless a parameter
  already uses that name. Immutable extension properties only get a reader, since they have no backing field.
- With KAPT, the receiver of an extension property, dropped by KotlinPoet, is resolved from the Java signature and
  the Kotlin metadata.
- The members of anonymous classes remain unsupported, which is documented as a definitive limitation.

## Gradle plugin (CAT-13)

- The plugin `io.aeris-consulting.catadioptre`, in the included build `catadioptre-gradle-plugin`, adds the
  annotations, the processor and the reflection library for the tests, and adds the generated proxies to the test
  sources.
- Kotlin projects use KSP, applied when missing, or KAPT when `kotlin-kapt` is applied before Catadioptre and KSP is
  not.
- The directories of the proxies are outputs of the tasks running the processors (`compileJava`, `kspKotlin`,
  `kaptKotlin`), so they are restored from the build cache after a clean, and `kapt.useBuildCache = false` is no
  longer needed.
- The version of the libraries can be overridden with `catadioptre { version = "..." }` or the Gradle property
  `catadioptre.version`, to avoid being stuck with an erroneous release.
- The Gradle TestKit functional tests run on Gradle 8.13, the minimum required by the Kotlin Gradle plugin and KSP,
  and on the current Gradle, including an end-to-end Java build whose proxies are restored from the build cache.
  They are part of the `check` of the main build.
- The plugin is published to Maven Central with the other modules, and to the Gradle Plugin Portal with
  `publishPlugins`, which requires the properties `gradle.publish.key` and `gradle.publish.secret`.
- The test modules and the Gradle examples use the plugin.

## GraalVM reachability metadata (CAT-17)

- The processors write the reachability metadata with the proxies, through `ReflectionMetadata` in
  `catadioptre-annotations`, into `META-INF/native-image/catadioptre/<binary name of the class>`. One folder per class
  keeps the incremental processing of KSP consistent, as for the proxy files.
- Both formats are written: `reachability-metadata.json` for GraalVM for JDK 23 and later, `reflect-config.json` for
  the older versions. The legacy format requires `allowWrite` to write the final fields.
- Java declares the annotated fields and the methods with the binary names of their erased parameter types. Kotlin
  declares all the members of the class and its superclasses, since `kotlin-reflect` reads them all.
- The metadata is written in a directory next to the proxies, suffixed with `-resources`
  (`ReflectionMetadata.resourcesDirectoryOf`). The Gradle plugin adds it to the test resources, built by the task
  running the processor, and declares it as an output of that task. It is never part of the main resources.
- `catadioptre-kotlin` ships the static metadata required by `kotlin-reflect` itself, in
  `META-INF/native-image/io.aeris-consulting/catadioptre-kotlin`: `ReflectionFactoryImpl`, `kotlin.Metadata`, the
  `.kotlin_builtins` and `.kotlin_module` resources.
- The modules `java-native-test`, `kotlin-native-test` (KSP) and `kotlin-kapt-native-test` (KAPT, same sources) run
  their tests on the JVM with `check`, and in a native image with `./gradlew nativeTest`, which requires GraalVM
  (`GRAALVM_HOME` or `JAVA_HOME`). The root build configures the modules applying the Native Build Tools: they compile
  and run their JVM tests on Java 17 at least, as required by the JUnit support of the native images, and disable
  the metadata repository of the Native Build Tools, not supported by GraalVM for JDK 21. The CI runs them on
  GraalVM 25.
- `ReachabilityMetadataTest` in `java-test` and `kotlin-test` verifies the content of the metadata on the JVM.

## Variable arguments of primitive types (CAT-18)

- A Kotlin `vararg` of a non-nullable primitive type is compiled as a primitive array (`IntArray`, `LongArray`...),
  which is not an `Array<*>`. `DynamicCall.getArgument` passes the received array as is when it has the type of the
  parameter, and otherwise copies its elements, primitive arrays included, into an array of the parameter type.
- `PrimitiveVarargsTest` in `kotlin-test` covers the eight primitive types through the proxies, with KSP and KAPT.

## Static members and Kotlin objects (CAT-15)

- Java: the proxies of static members take no instance and no class type variable. Static getters, setters and
  clearers call `ReflectionFieldUtils.getStaticField/setStaticField/clearStaticField`, static methods call
  `ReflectionMethodUtils.executeInvisibleStatic`. Static setters return nothing. A static final field only gets a
  getter, since reflection cannot write it.
- Java varargs utilities: a single array argument is cast to `Object` in the generated call, otherwise it would be
  spread into the `Object...` parameter. This also fixes instance methods with a single array parameter.
- Kotlin: the members of `object` declarations and companion objects are proxied as extensions of the object. The
  file of a nested declaration is named after all its simple names (`TestableCounterCompanion`), to avoid clashes.
- The backing fields of object properties are static: `DynamicSetter` and `getProperty` use the Java field with a
  null receiver, because `kotlin-reflect` callables then expect no receiver. The immutable properties of objects only
  get a getter, their static final backing field cannot be written.
- Companion properties have their backing fields in the enclosing class: it is added to the related types of the
  reachability metadata.
- KAPT: the `@JvmStatic` bridges of a companion are static methods of the enclosing class, annotated as well. Static
  elements of non-object classes are ignored, except the `get<Name>$annotations` holders. `findProperty` compares the
  capitalized property names, to resolve `const val` like `LIMIT` from `getLIMIT$annotations`.
- Tests: `StaticMembersTest` in `java-test`, `SingletonsTest` in `kotlin-test` and `kotlin-kapt-test`, and the
  native test modules.

## Single annotation for Java and Kotlin (CAT-16)

- `@Testable` stays a Java annotation, so that the Java projects need no Kotlin library to compile: a Kotlin
  annotation class carries `kotlin.Metadata` and the Kotlin targets, which `javac` reports as warnings without the
  Kotlin standard library.
- It declares no `@Target` on purpose: Kotlin then applies its default targets, and an annotation without use-site
  target goes to the property rather than its backing field, as for the former `@KTestable`. On a property declared
  in the primary constructor, it goes to the constructor parameter: the KAPT processor maps the parameter to the
  property of the same name, KSP already reports the property.
- `@KTestable` is a deprecated `typealias`, resolved to `@Testable` in the KAPT stubs and when KSP looks for the
  annotated symbols. The KSP processor resolves the alias when reading the options of the annotation.
- Each element is processed by the processor of its language: the Java processor skips the elements of classes
  annotated with `kotlin.Metadata` (the KAPT stubs), the KAPT processor keeps only them (`SourceLanguage.isKotlin`),
  and the KSP processor keeps the symbols of `Origin.KOTLIN`. Neither annotation processor claims the annotation,
  so that both receive it.
- The Gradle plugin configures the Java proxies in the Kotlin projects too: with KSP, the Java compiler runs the
  processor (`annotationProcessor`, proxies in `generated/sources/annotationProcessor/java/catadioptre`); with KAPT,
  KAPT runs it on the Java sources (proxies in `generated/source/kapt/catadioptre`, output of `kaptKotlin`).
- `catadioptre-java` and `catadioptre-kotlin` both declared `io.aerisconsulting.catadioptre.Argument` and
  `CatadioptreOriginalCauseException`, which shadowed each other in a project using both. `catadioptre-kotlin` now
  depends on `catadioptre-java`, reuses its exception, and its `Argument` moved to `io.aerisconsulting.catadioptre.kotlin`.
- `JavaVisibilityUtils` visits each type variable once: a type variable bounded by a type referencing itself
  (`SELF extends Base<SELF>`) caused a `StackOverflowError`.
- Tests: `MixedSourcesTest` in `kotlin-test` and `kotlin-kapt-test` (which now also compiles `kotlin-test/src/main/java`)
  covers a Java class in a Kotlin project, the absence of proxies in the other language, and the deprecated alias.

## Tests of the error paths and the annotation options (CAT-19)

- Takes over what was still relevant in the branch `techdebt/additional-tests-to-improve`, after measuring the
  coverage of `catadioptre-java` and `catadioptre-kotlin` with JaCoCo: the error paths, `Argument.ofNull`, the
  typed null arguments in Kotlin, the setter of a mutable Kotlin property, and the options of `@Testable` on the Java
  fields (`AnnotationOptionsTest` in `java-test`).
- Not taken over: the Java proxies written with the `Filer` (they would move to the main sources), the tests of the
  processors with compile-testing (they need that change and duplicate the test modules), and the unit tests of the
  internal classes `Argument`, `Parameter` and `Finders`, whose behaviours are tested through the public API.

## Failure reporting of the processors (CAT-20)

- `catadioptre-annotations` compiles sources with the processors in its tests: javac (`javax.tools`) for
  `JavaTestableProcessor`, kotlin-compile-testing (`dev.zacsweers.kctfork` 0.12.1, the version built for Kotlin 2.3)
  for KAPT and KSP. The compiler and KSP are aligned on the versions of the build. KAPT accesses the internals of
  javac: the test task opens the packages of `jdk.compiler`.
- The Gradle TestKit tests of the plugin cannot do it: the libraries of the current version are not published.
- Each test asserts the warnings of Catadioptre with the position of the element, that no proxy is generated for the
  rejected members, and that the generated proxies compile with the warnings as errors and run.
- Fixed: the crash of KAPT on the top-level declarations (`toTypeSpec` on a file facade, detected with the kind of
  `kotlin.Metadata`), the elements silently ignored by KAPT (classes, constructors, fields) and KSP (plain constructor
  parameters), the members of a class nested in a private class (the effective visibility now considers the enclosing
  types in `JavaVisibilityUtils` and `KotlinVisibilityUtils`), and the descriptions of constructors.
- The messages are aligned across the processors: "No proxy could be generated for ..., because ...".
- Removed the noise of KAPT: the note for each collected type, and the note in the pure Java builds, where the Kotlin
  processor cannot initialize. A warning is reported when Kotlin elements are annotated but the Kotlin tools are
  missing.
- KAPT reports the positions in its Java stubs, unless `kapt { mapDiagnosticLocations = true }` is set.

## Locations of the KAPT diagnostics (CAT-21)

- The plugin sets `mapDiagnosticLocations` of the `KaptExtension` when it configures KAPT, so that the warnings of
  the processor point to the Kotlin declarations, as with KSP, instead of the Java stubs of KAPT.
- It is set when the plugin is applied: a `kapt { }` block of the project, evaluated later, can disable it.

## Names of the Java proxies of the nested classes (CAT-22)

- The Java proxy class of a nested class concatenates the simple names of the enclosing classes, as `ProxyGenerator`
  already does for the Kotlin proxy files: `Outer.Inner` gives `TestableOuterInner`. Only the innermost name was used,
  which conflicted with the proxies of a class of the package with the same name.

## Publication of the Gradle plugin (CAT-24)

- The workflow `gradle-plugin-portal.yml` publishes the plugin to the Gradle Plugin Portal when a tag `v<version>` is
  pushed, or on demand from such a tag. It refuses the snapshot versions and the tags not matching `project.version`,
  and runs the tests of the plugin first.
- The API key of the portal is provided by the repository secrets `GRADLE_PUBLISH_KEY` and `GRADLE_PUBLISH_SECRET`,
  read by `publishPlugins` from the environment variables of the same name.
- A version cannot be published twice to the portal: create a new version to fix a published plugin.
