# Kotlin Package Private (`@PackagePrivate`)

A Kotlin K2 compiler plugin that brings Java-style **package-private** visibility to Kotlin.

Declarations annotated with `@PackagePrivate` are accessible **only from Kotlin code in the exact same package** (subpackages and other packages are rejected at compile time — including across multi-module projects).

## Features

- **Exact package matching** (like Java): `com.example.a` can access `@PackagePrivate` declarations in `com.example.a`, while `com.example.b` and `com.example.a.sub` cannot.
- **Full Kotlin coverage**:
  - Top-level and member functions, properties, constructors, classes, objects, companion objects, nested classes, enums, annotations, and typealiases
  - Property accessors: `@get:PackagePrivate` and `@set:PackagePrivate` (including compound assignments `+=` and `++`)
  - Operators (`+`, `invoke`, `component1` destructuring), `infix` functions, extension functions/properties, callable references (`::foo`), `is`/`as`, and generic type arguments
- **Declaration-site safety checks**:
  - Rejects `@PackagePrivate` combined with `private` or `protected` (while allowing `internal` + `@PackagePrivate`)
  - Rejects `@PackagePrivate` on local declarations
  - Prevents weakening visibility on overrides (`public` → `@PackagePrivate`) and forbids overriding `@PackagePrivate` members from another package (while allowing same-package widening, like Java)
  - Prevents exposing `@PackagePrivate` types in `public`/`internal` API signatures (return types, parameters, receivers, properties, supertypes, type parameter bounds, typealiases)
  - Prevents non-`@PackagePrivate` `inline` functions from calling `@PackagePrivate` declarations
- **Multi-module support**: `@PackagePrivate` uses `AnnotationRetention.BINARY`, so package-private rules are enforced across compiled Gradle modules.

---

## Using in an Android / Kotlin Project (via JitPack)

> **Kotlin Version:** This plugin is built against **Kotlin `2.3.21`**. Make sure your project uses a compatible Kotlin `2.3.x` version (or update `kotlin` in [gradle/libs.versions.toml](gradle/libs.versions.toml)).

Replace `<TAG>` with your GitHub release tag (for example `0.1.0`).

### 1. `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        maven("https://jitpack.io")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "io.github.t31n.packageprivate") {
                useModule("com.github.t31n.kotlin-package-private:gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        maven("https://jitpack.io")
        google()
        mavenCentral()
    }
}
```

### 2. Module `build.gradle.kts` (e.g., `app/build.gradle.kts`)

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("io.github.t31n.packageprivate") version "<TAG>"
}
```

The Gradle plugin automatically attaches both the K2 compiler plugin and the `@PackagePrivate` annotation dependency.

### 3. Usage in Kotlin

```kotlin
package com.example.feature

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
class InternalHelper {
    fun work() = "ok"
}

class FeatureRepository @PackagePrivate constructor() {
    @set:PackagePrivate
    var cachedCount: Int = 0
}
```

---

## Local Testing (`mavenLocal`)

To test changes in another project before pushing to GitHub:

```bash
./gradlew publishToMavenLocal
```

Then add `mavenLocal()` to `pluginManagement.repositories` and `dependencyResolutionManagement.repositories` in your Android project's `settings.gradle.kts`, and apply:

```kotlin
plugins {
    id("io.github.t31n.packageprivate") version "0.1.0-SNAPSHOT"
}
```

---

## Project Structure & Development

- `:plugin-annotations` — Contains the `@PackagePrivate` annotation (JVM 8 compatible).
- `:compiler-plugin` — The K2 FIR compiler plugin and Kotlin compiler test suite (`compiler-plugin/testData`).
- `:gradle-plugin` — Gradle plugin that wires the compiler plugin and annotation library into consumer projects.

Run the full test suite:

```bash
./gradlew check
```
