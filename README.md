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

Builds with Kotlin 2.3 and Gradle 9, tests on Java 11 to 25 and supports KAPT in K2 mode. The libraries target
Kotlin 2.0 and do not force the projects to upgrade Kotlin.
Generates the Kotlin proxy functions with KSP as well and supports the Kotlin member extensions.

### Version 0.6

Better support of the Kotlin functions, keeps the varargs arguments and the Kotlin types (collections, numbers,
strings) and adds support for suspend functions.

## Versions compatibilities

| Catadioptre | Java  | Kotlin      |
|-------------|-------|-------------|
| 1.0.+       | 11-25 | 1.9.+-2.3.+ |
| 0.6.+       | 11-21 | 1.8.+       |
| 0.5.+       | <= 11 | 1.8.+-1.9.+ |