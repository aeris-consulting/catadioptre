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
