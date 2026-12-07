# Catadioptre

## Easily work with private members when testing in Java and Kotlin

**Catadioptre** is a lightweight library to work with private and protected members in Java and Kotlin using reflection
and
generated "proxies" methods.

With **Catadioptre**, you can:

* read or write private and protected properties / fields,
* execute private and protected functions / methods,
* generate "proxy" methods at compilation-time to easily access to the private members in your tests.

**Catadioptre** supports variable, optional and named arguments in functions as well as `suspend` functions for Kotlin.

## Should I really test my private methods?

Yes and no. A private methods is always part of the implementation of a bigger unit. Best practices encourage to test
the feature, not the implementation. Therefore, conventions consist in testing the implementation of a private method
through the public ones.

But let's be honest. Often enough, this makes the testing of the feature more complex: you have to provide all the
inputs combinations
for all the use-cases to cover all the decision branches and use cases.

So, what are the options?

* Convert those private pieces into "features", by moving them to dedicated classes as public units.
* Verify that the convenient pieces of code are called in the execution workflow and that those pieces behave as
  expected for all the use-cases they support.

The first solution is a commonly used practice, but has a serious drawback: it exposes private pieces of code, (
potentially) strength the coupling and reduces the consistency of your code.
The second solution requires complex logic to access the private units. That's where **Catadioptre** helps you.

## Why using reflection and not byte-code manipulation?

To make private members accessible outside a class and generate "proxy" methods for it, we could have used code
generation and manipulation libraries like the excellent [ByteBuddy](https://bytebuddy.net/).

But this would have implied to:

* Make your tests more verbose, with additional statements comparable to the creation of mocks and stubs,
* Keep the annotations into the binary classes, making the usage of **Catadioptre** visible at runtime and shipped with
  your production code,
* Manipulate the byte code of your production classes, and potentially introducing differences between the "tested"
  and "actual" version of the classes.

Considering all those impacts, we preferred to apply the following strategy:

* Use reflection to access the private units: this is indeed a bit slower, but keeps the tested code untouched.
* Generate "proxy" methods at compile-time in an isolated source path: the annotations of the private units to test are
  not kept into the binary and the generated classes are not shipped with your production code.

## Why the name Catadioptre?

As describe just above, **Catadioptre** is using reflection to serve its purpose and in French, a "catadioptre" is a
reflector you generally use on bicycles or road security equipments.

## How to use Catadioptre?

In order to provide the best experience possible with your language of choice, we created two sets of utils, that
provide equivalent features but in an idiomatic way.

You can discover how to use Catadioptre **[for Java](./java.md)** or **[for Kotlin](./kotlin.md)**.

You will also find examples in the GitHub repository for both languages, using Gradle and Maven.

## Catadioptre, mocks, stubs and spies

The generated functions and methods are just "facilities" to access to the private and protected members of a class in
your tests.
Hence, they are not used by the main code and are not relevant to mock, stub or spy your instances.

We encourage you to evaluate the absolute necessity to stub or verify a protected or private method in your tests and
use
a mocking library that supports such feature, like [mockk for Kotlin](https://mockk.io/)

## Visibility of classes to generate code

The visibility of the generated code is constrained by the one of the class declaring the testable members.

Classes with a visibility less than `package-protected` are not supported.

**WARNING:** When generating the proxies for Kotlin with Maven, internal classes are not supported. There is no known
issue with Gradle.

## Running the tests in a GraalVM native image

The proxies access the private members by reflection, which a GraalVM native image only allows for the members
declared in its reachability metadata. Catadioptre generates this metadata together with the proxies, so that the
tests using them also run in a native image, for example with the task `nativeTest` of the
[GraalVM Native Build Tools](https://graalvm.github.io/native-build-tools/latest/gradle-plugin.html), used by Micronaut
for the native tests.

The metadata is written into `META-INF/native-image/catadioptre/<class name>`, in the formats of GraalVM for JDK 23 and
later (`reachability-metadata.json`) and of the older versions (`reflect-config.json`). It only declares what the
proxies access: the annotated fields and methods for Java, all the members of the class and its superclasses for
Kotlin, which the Kotlin reflection requires. The library `catadioptre-kotlin` provides the metadata required by the
Kotlin reflection itself.

With Gradle, the [Catadioptre plugin](./java.md#with-gradle) adds the metadata to the test resources, and never to the
main ones: it is not packaged with your application. With Maven, add the folder of the generated resources to the test
resources, see the documentation [for Java](./java.md#configure-the-build) or [for Kotlin](./kotlin.md#configure-the-build).

Mocking libraries generating bytecode at runtime, like MockK or Mockito, do not work in a native image, whatever
Catadioptre generates: the tests using them can only run on a JVM.

## Changes

### Version 1.0.0

#### Breaking changes

- **Kotlin 1.9 or later is required**, Kotlin 1.8 is no longer supported. The libraries are compiled for Kotlin 2.0
  and Java 11, and do not upgrade the Kotlin libraries of your project.
- **The Kotlin `Argument` moves** from the package `io.aerisconsulting.catadioptre` to
  `io.aerisconsulting.catadioptre.kotlin`: update its imports.
- **`invokeInvisible` no longer calls the member extension functions**: use `invokeInvisibleExtension` instead, which
  takes the extension receiver after the name of the function.
- **The Java proxies of the static members no longer take an instance** as first parameter: remove it from the calls.
- **The Java proxies of a nested class are named after its enclosing classes**, like the Kotlin ones: the proxies of
  `Outer.Inner` move from `TestableInner` to `TestableOuterInner`.

#### Deprecations

- `@KTestable` is deprecated: use `@Testable`, now the single annotation for Java and Kotlin.

#### New features

- The Gradle plugin `io.aeris-consulting.catadioptre`, published on the Gradle Plugin Portal, configures Catadioptre in
  one line for Java and Kotlin, with Gradle 8.13 or later. The generated proxies are restored from the build cache,
  and the version of the libraries can be overridden.
- The Kotlin proxies are generated with KSP as well, keeping the types exactly as declared in the source code. KAPT
  is supported in K2 mode.
- Support of the Kotlin extension functions and properties declared as private or protected members of a class.
- Support of the static members in Java and of the members of the Kotlin objects and companion objects.
- Generation of the GraalVM reachability metadata of the proxies, to run the tests in a native image.
- The annotated members that cannot be proxied are reported with a warning at their declaration, instead of being
  ignored, failing the build or generating proxies that do not compile. With KAPT, the Gradle plugin maps the
  warnings to the Kotlin declarations.
- Built with Kotlin 2.3 and Gradle 9, tested on Java 11 to 25.

#### Fixes

- Calls of the Kotlin functions having a variable argument of a primitive type, like `vararg values: Int`.

#### Upgrade from 0.6

1. With Gradle, replace the dependencies, the `kapt` configuration, the generated source directories and
   `kapt.useBuildCache = false` with the Gradle plugin, see [Java](./java.md#with-gradle) and
   [Kotlin](./kotlin.md#with-gradle). With Maven, update the version.
2. Replace `@KTestable` with `@Testable`.
3. Fix the code affected by the breaking changes above. The compiler reports them, except the calls of member
   extension functions with `invokeInvisible`, which fail when the tests run.

### Version 0.6.5

Kotlin proxy functions generation:

- Replaces the types recognized as error.NonExistentClass in Kotlin metadata by the types visible in the Java signature.
- Improves the support of kotlin.Comparator for which Kotlin metadata does not carry any type argument.

### Version 0.6.4

Kotlin proxy functions generation:

- Fixes the mapping from Kotlin to Java type when it is nullable.
- Disables the Kotlin annotation processor when no Kotlin environment is present.

### Version 0.6.3

Kotlin proxy functions generation:

- Fixes the infinite loop on types with themselves as type arguments.

### Version 0.6.2

Kotlin proxy functions generation:

- Removes the unexpected annotations from Kotlin proxy functions.

### Version 0.6.1

Kotlin proxy functions generation:

- Fixes the generation of proxy methods for Kotlin properties when the type is implied from assignment.

### Version 0.6.0

- Better support of the Kotlin functions, keeps the varargs arguments and the Kotlin types (collections, numbers,
strings) and adds support for suspend functions.

## Versions compatibilities

| Catadioptre | Java  | Kotlin      | KSP           | Gradle plugin |
|-------------|-------|-------------|---------------|---------------|
| 1.0.+       | 11-25 | 1.9.+-2.3.+ | 1.0.20+, 2.0+ | Gradle 8.13+  |
| 0.6.+       | 11-21 | 1.8.+-2.3.+ | -             | -             |
| 0.5.+       | <= 11 | 1.8.+-1.9.+ | -             | -             |

The Java versions are the ones running the code using Catadioptre, the libraries are compiled for Java 11.
The libraries are compiled for Kotlin 2.0 and do not upgrade the Kotlin libraries of the projects.
The Gradle plugin requires Gradle 8.13 or later, the minimum version supported by KSP, running on Java 17 or later.
It applies KSP 2.3, which requires Kotlin 2.2.10 or later: with an older version of Kotlin, apply `kotlin-kapt`
before the plugin to use KAPT.

## Further currently known limitations

We are still in the development phase and improving the library as fast as we can. Here are known limitations:

* Integration with Maven is not optimal, it requires a manual configuration of the processor and of the generated
  sources
* Members in anonymous classes are not supported, and will never be since their type cannot be named in a proxy

We are heavily working to remove those limitations and improve your experience as much as possible.