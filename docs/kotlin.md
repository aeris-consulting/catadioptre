# Catadioptre for Kotlin

## Table of contents

* [Import the dependencies](#import-the-dependencies)
* [Generate extension functions to access your private members in tests](#generate-extension-functions-to-access-your-private-members-in-tests)
* [Setting a private or protected property](#setting-a-private-or-protected-property)
* [Getting a private or protected property](#getting-a-private-or-protected-property)
* [Executing a private or protected function](#executing-a-private-or-protected-function)
* [Working with the member extensions](#working-with-the-member-extensions)

## Import the dependencies

You can directly get the dependency from Maven Central.

_With Gradle and the Groovy DSL_
```groovy
testImplementation 'io.aeris-consulting:catadioptre-kotlin:1.0.0'

// For the code generation, with KSP...
compileOnly 'io.aeris-consulting:catadioptre-annotations:1.0.0'
ksp 'io.aeris-consulting:catadioptre-annotations:1.0.0'
// ... or with KAPT.
kapt 'io.aeris-consulting:catadioptre-annotations:1.0.0'
```

_With Gradle and the Kotlin DSL_

```kotlin
testImplementation("io.aeris-consulting:catadioptre-kotlin:1.0.0")

// For the code generation, with KSP...
compileOnly("io.aeris-consulting:catadioptre-annotations:1.0.0")
ksp("io.aeris-consulting:catadioptre-annotations:1.0.0")
// ... or with KAPT.
kapt("io.aeris-consulting:catadioptre-annotations:1.0.0")
```

_With Maven_
```
<dependency>
  <groupId>io.aeris-consulting</groupId>
  <artifactId>catadioptre-kotlin</artifactId>
  <version>1.0.0</version>
  <scope>test</scope>
</dependency>

<!-- For the code generation. -->
<dependency>
  <groupId>io.aeris-consulting</groupId>
  <artifactId>catadioptre-annotations</artifactId>
  <version>1.0.0</version>
  <scope>provided</scope>
</dependency>
  [...]
<execution>
  <id>kapt</id>
  <goals>
    <goal>kapt</goal>
  </goals>
  <configuration>
    <sourceDirs>
      <sourceDir>src/main/kotlin</sourceDir>
      <sourceDir>src/main/java</sourceDir>
    </sourceDirs>
    <annotationProcessorPaths>
      <annotationProcessorPath>
        <groupId>io.aeris-consulting</groupId>
        <artifactId>catadioptre-annotations</artifactId>
        <version>1.0.0</version>
      </annotationProcessorPath>
    </annotationProcessorPaths>
  </configuration>
</execution>
```

You can find more on [Maven Central](https://search.maven.org/search?q=g:io.aeris-consulting%20AND%20a:catadioptre*).

## Generate extension functions to access your private members in tests

### Configure the build

To facilitate the access to the private members in a test context, Catadioptre generates for you extended functions, that
route the calls to the private members using reflection.

Whereas those extensions are meant to be only used in a testing context, you can use them for production by adapting the
configuration documented below.

Those extensions are generated either by a symbol processor for [KSP](https://kotlinlang.org/docs/ksp-overview.html),
or by an annotation processor for [KAPT](https://kotlinlang.org/docs/kapt.html). Both generate the same functions.
See [here](#import-the-dependencies) how to add the required dependency.

#### With KSP

KSP runs on the main sources but the proxies belong to the test sources: the processor writes them into the directory
provided with the KSP argument `catadioptre.generated`, that you add to the test sources.

_With Gradle and the Groovy DSL_
```groovy
def catadioptreProxies = layout.buildDirectory.dir("generated/catadioptre/kotlin")
ksp {
    arg("catadioptre.generated", catadioptreProxies.get().asFile.absolutePath)
}
kotlin.sourceSets["test"].kotlin.srcDir(catadioptreProxies)
```

_With Gradle and the Kotlin DSL_
```kotlin
val catadioptreProxies = layout.buildDirectory.dir("generated/catadioptre/kotlin")
ksp {
    arg("catadioptre.generated", catadioptreProxies.get().asFile.absolutePath)
}
kotlin.sourceSets["test"].kotlin.srcDir(catadioptreProxies)
```

#### With KAPT

To include the generated functions into the test sources, configure your project as follows:

_With Gradle and the Groovy DSL_
```groovy
kotlin.sourceSets["test"].kotlin.srcDir(layout.buildDirectory.dir("generated/source/kaptKotlin/catadioptre"))
kapt.useBuildCache = false
```

_With Gradle and the Kotlin DSL_
```kotlin
kotlin.sourceSets["test"].kotlin.srcDir(layout.buildDirectory.dir("generated/source/kaptKotlin/catadioptre"))
kapt.useBuildCache = false
```

_With Maven_
```xml

<build>
  <plugins>
    <plugin>
      <groupId>org.codehaus.mojo</groupId>
      <artifactId>build-helper-maven-plugin</artifactId>
      <version>3.2.0</version>
      <executions>
        <execution>
          <id>add-test-source</id>
          <phase>generate-test-sources</phase>
          <goals>
            <goal>add-test-source</goal>
          </goals>
          <configuration>
            <sources>
              <source>target/generated-sources/kaptKotlin/catadioptre</source>
            </sources>
          </configuration>
        </execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

### Annotate the code

Then, simply add the `@KTestable` annotation on the private members and compile the class:

```kotlin
class CatadioptreExample {

    @KTestable
    private var configuration: Map<String, Double>? = mutableMapOf("any" to 1.0)

    @KTestable
    private fun multiplySum(multiplier: Double = 1.0, vararg valuesToSum: Double?): Double {
        return valuesToSum.filterNotNull().sum() * multiplier
    }

}
```

Finally, use the generated extended functions on your tests:

```kotlin
val instance = CatadioptreExample()

// Read an annotated property.
val result = instance.configuration() // result is a Map<String, Double>?
// Write an annotated property.
instance.configuration(mapOf("other" to 2.0))
// Clear an annotated property.
instance.clearConfiguration()

// Execute an annotated function.
val result = instance.multiplySum(2.0, arrayOf(1.0, 3.0, 6.0))
```

### Member extensions

Extension functions and properties declared as private or protected members of a class can be annotated as well.
Their proxies take the extension receiver as first parameter:

```kotlin
class CatadioptreExample {

    @KTestable
    private fun String.repeatTwice(separator: String): String = "$this$separator$this"

    @KTestable
    private var String.counter: Int?
        get() = counters[this]
        set(value) { counters[this] = value }
}
```

```kotlin
val instance = CatadioptreExample()

// Execute an annotated member extension function, on the receiver "text".
val result = instance.repeatTwice("text", "-") // result is "text-text"
// Write, read and clear an annotated member extension property, for the receiver "key".
instance.counter("key", 1)
val counter = instance.counter("key") // counter is 1
instance.clearCounter("key")
```

Immutable extension properties have no backing field, so only the proxy to read them is generated.

Members of anonymous classes are not supported and will never be, because their type cannot be named in a proxy.

### Limitations on the generation of extended functions for Kotlin with KAPT

KSP provides the Kotlin types as declared in the source code, the following limitations only apply to KAPT, which reads
the Kotlin metadata of the compiled classes.

There are some specific cases where Catadioptre might not be able to resolve the types of a function as you might
expect.
This limitation implies slight differences in the generated proxy code, especially concerning the nullability of the
involved types.

Known situations where the generated code might be slightly different are described below.

- It might happen that a class being present in the compilation classpath cannot be embedded in the Kotlin metadata, and
  is replaced by a proxy class called "error.NonExistentClass".
  When such happens, Catadioptre will resolve the actual type based upon the Java signature of the method.
- Kotlin metadata of the type "kotlin.Comparator" does not carry the type parameters as provided in the source code.
  Therefore, they are resolved based upon the Java signature of the method.

### Further examples

This repository contains three different folders to demo the full configuration and usage of Catadioptre, using Gradle (
with Groovy or Kotlin DSL) and Maven. You can run this examples locally to see how the whole is working:

* [Gradle with Kotlin DSL](https://github.com/aeris-consulting/catadioptre/tree/main/examples/catadioptre-kotlin-gradle-kotlin-dsl-example)
* [Gradle with Groovy DSL](https://github.com/aeris-consulting/catadioptre/tree/main/examples/catadioptre-kotlin-gradle-groovy-dsl-example)
* [Maven](https://github.com/aeris-consulting/catadioptre/tree/main/examples/catadioptre-kotlin-maven-example)

## Setting a private or protected property

Setting a value into a property can be performed with the extension function `setProperty` on any instance or object. The function
takes the name of the property as first argument and the value to set as second.

```kotlin
 instance.setProperty("myProperty", 456)
    .setProperty("myOtherProperty", true)
```

Note that you can chain the calls for a fluent coding.

You can also use the `infix` function `withProperty`

```kotlin
 instance withProperty "myProperty" being 456
```

While you can use `setProperty` or `withProperty` to set a property to null, a more concise option consists in using the
function `clearProperty`:

```kotlin
instance clearProperty "myProperty"
```

## Getting a private or protected property

To get the current value of a property, you can use the function `getProperty` providing the property name as first
argument.

```kotlin
val value: Int = instance getProperty "myProperty"
```

The above example shows how to proceed with the `infix` approach, an alternative is the following:

```kotlin
val value = instance.getProperty<Int>("myProperty")
```

## Executing a private or protected function

### Functions without parameter

The simplest way to execute a niladic function is to use `invokeNoArgs` providing the function name as argument:

```kotlin
val value: Int = instance invokeNoArgs "calculateRandomInteger"
```

The equivalent function to invoke a `suspend` function without parameter is `coInvokeNoArgs`.

```kotlin
val value: Int = instance coInvokeNoArgs "suspendedCalculateRandomInteger"
```

### Functions with one or more parameters

The functions `invokeInvisible` (and respectively `coInvokeInvisible` for the `suspend` functions) executes the function
with the name passed as first argument, using the parameters provided in the same order.

The following example executes the function `divide` passing it `12.0` and `6.0` as arguments.

```kotlin
val result: Double = instance.invokeInvisible("divide", 12.0, 6.0)
```

The value of `result` is `2.0`.

Given the richness of the functions declarations in Kotlin - optional parameters, varargs, it is not trivial to resolve
the real function to execute when several ones have the same name.

To help in this resolution, **Catadioptre** requires information about the types or names of the null, omitted optional
or variable arguments.

We provide convenient arguments wrappers to achieve this in a concise way.

### Passing a null argument

To simply pass a null value as an argument while providing the type of the argument, you can use the wrapper `nullOf`.

```kotlin
val value: Double = instance.invokeInvisible("divideIfNotNull", nullOf<Double>(), named("divider", 6.0))
```

#### Naming an argument

Wrap the argument with the function `named`, giving first the name, then the value. To execute the function

```kotlin
private fun divide(value: Double, divider: Double): Double = value / divider
```

You can use:

```kotlin
val value: Double = instance.invokeInvisible("divide", named("value", 12.0), named("divider", 6.0))
```

When using named arguments, their order in the call no longer matters.

If the value is null, simply use `namedNull<Double>("value")`. The type of the argument is required to match the
function in case of method overloading.

```
val value: Double? = instance.invokeInvisible("divideIfNotNull", namedNull<Double>("value"), named("divider", 6.0))
```

### Passing a variable argument

To provide all the values of a variable argument, you have to use `vararg`:

```kotlin
val result: Double = instance.invokeInvisible("divideTheSum", 2.0, vararg(1.0, 3.0, 6.0))
```

This will execute the following function summing `1.0`, `3.0` and `6.0` (= `10.0`) and dividing the sum by `2.0`:

```kotlin
private fun divideSum(divider: Double = 1.0, vararg values: Double?): Double {
    return values.filterNotNull().sum() / divider
}
```

### Omitting an optional argument to use the default value

When you want to execute a function that has a parameter with a default value you want to apply, use `omitted`

This function as a default divider set to `1.0`.

```kotlin
val result: Double = instance.invokeInvisible("divideTheSum", omitted<Double>(), vararg(1.0, 3.0, 6.0))
```

This will execute the following function summing `1.0`, `3.0` and `6.0` (= `10.0`) and dividing the sum by `1.0`, the
default value of the parameter `divider`:

```kotlin
private fun divideSum(divider: Double = 1.0, vararg values: Double?): Double {
    return values.filterNotNull().sum() / divider
}
```

### Combining wrappers

Last but not least, you can also combine the wrappers to create named variable arguments, or named omitted.

```
val result: Double = instance.invokeInvisible("divideTheSum", named("divider", omitted<Double>()), named("values", vararg(1.0, 3.0, 6.0)))
```

While this is in most cases unnecessary, this might help in resolving to the adequate function to execute when functions
of a class are too similar.

## Working with the member extensions

The extension functions and properties declared as members of a class are executed or accessed for an
extension receiver, passed after the name of the member.

```kotlin
// Executes "fun String.repeatTwice(separator: String): String" declared in the class of instance.
val result: String = instance.invokeInvisibleExtension("repeatTwice", "text", "-")

// Executes a suspend member extension function.
val value: Int = instance.coInvokeInvisibleExtension("suspendedCount", "text")

// Reads, writes and clears "var String.counter: Int?" declared in the class of instance.
val counter: Int? = instance.getExtensionProperty("counter", "key")
instance.setExtensionProperty("counter", "key", 2)
instance.clearExtensionProperty("counter", "key")
```

The arguments wrappers `named`, `nullOf`, `omitted` and `vararg` apply to the member extension functions as well.
When several member extension functions have the same name, the one applicable to the type of the receiver is
executed.
