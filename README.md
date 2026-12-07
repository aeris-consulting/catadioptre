# Catadioptre

## Easily work with private members when testing in Java and Kotlin

[![Maven Central](https://img.shields.io/maven-central/v/io.aeris-consulting/catadioptre-annotations.svg?color=blue&label=Maven%20Central)](https://search.maven.org/search?q=g:%22io.aeris-consulting%22%20AND%20a:catadioptre-*)
[![Build](https://github.com/aeris-consulting/catadioptre/actions/workflows/gradle-master.yml/badge.svg)](https://github.com/aeris-consulting/catadioptre/actions/workflows/gradle-master.yml)
[![Scan with Detekt](https://github.com/aeris-consulting/catadioptre/actions/workflows/detekt-analysis.yml/badge.svg)](https://github.com/aeris-consulting/catadioptre/actions/workflows/detekt-analysis.yml)

**Catadioptre** is a lightweight library to work with private members in Kotlin and Java using reflection.

With **Catadioptre**, you can:

* read or write private and protected properties / fields,
* execute private and protected functions / methods,
* generate "proxy" methods at compilation-time to easily access to the private members in your tests.

**Catadioptre** supports variable arguments in Java and Kotlin as well as optional and named arguments as well as
`suspend` functions in Kotlin.

## Why and how to use Catadioptre?

We encourage you to read the [official documentation](https://catadioptre.aeris-consulting.io/) to better understand the
challenges that **Catadioptre** solves and how it helps you to do it.

## Changes

### Version 1.0

Breaking changes:

- Kotlin 1.9 or later is required.
- The Kotlin `Argument` moves to the package `io.aerisconsulting.catadioptre.kotlin`.
- `invokeInvisible` no longer calls the member extension functions, use `invokeInvisibleExtension`.
- The Java proxies of the static members no longer take an instance as parameter.
- The Java proxies of a nested class `Outer.Inner` are named `TestableOuterInner` instead of `TestableInner`.
- `@KTestable` is deprecated, use `@Testable` for Java and Kotlin.

New: Gradle plugin, proxies generated with KSP, KAPT in K2 mode, Kotlin member extensions, Java static members and
Kotlin objects, GraalVM native images, warnings for the members that cannot be proxied. Built with Kotlin 2.3,
tested on Java 11 to 25, the libraries targeting Kotlin 2.0 and Java 11.

See the [release notes](https://catadioptre.aeris-consulting.io/#version-100) for the details and the upgrade steps.

### Version 0.6

Better support of the Kotlin functions, keeps the varargs arguments and the Kotlin types (collections, numbers,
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
