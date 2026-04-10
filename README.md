# SKIE + Metro `generateContributionProviders` Crash

## Bug

When Metro DI's `generateContributionProviders=true` is enabled on a module that is **exported** in the iOS framework, SKIE crashes during framework linking with:

```
kotlin.NotImplementedError: An operation is not implemented.
    at org.jetbrains.kotlin.backend.common.serialization.LegacyDescriptorUtilsKt.findSourceFile(LegacyDescriptorUtils.kt:47)
    at co.touchlab.skie.kir.descriptor.cache.ExposedDescriptorsCache.exposeGlobalMemberOrExtension(ExposedDescriptorsCache.kt:130)
```

## Reproduce

```bash
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

## Project Structure

```
lib/                  # Dependency module
  build.gradle.kts    # Has generateContributionProviders=true
  src/commonMain/
    Api.kt            # Public interfaces
    Impl.kt           # Internal @ContributesBinding classes
    Bindings.kt       # @ContributesTo binding container

shared/               # Framework module (has SKIE)
  build.gradle.kts    # Has SKIE, does NOT have generateContributionProviders
  src/commonMain/
    AppGraph.kt       # @DependencyGraph
    SessionCallbacks.kt  # @ContributesBinding (public, in same module as SKIE)
```

## Root Cause

The crash requires **two conditions** to be true simultaneously:

1. A dependency module has `generateContributionProviders=true`, which generates **top-level synthetic provider holder classes** (e.g., `GreetingRepositoryImplContributions`) via the FIR compiler plugin. These classes have **no source file** (`SourceElement.NO_SOURCE`).

2. The framework module **exports** that dependency via `export(project(":lib"))` in the framework binary config.

When a module is exported, its descriptors become part of the iOS framework's ObjC header generation. SKIE intercepts this phase and enumerates **all** descriptors from exported modules. When it encounters the synthetic `*Contributions` class and calls `findSourceFile()` on its members, it hits `LegacyDescriptorUtils.findSourceFile()` which throws `NotImplementedError` for descriptors with `NO_SOURCE`.

### Why it doesn't crash without `export()`

Without `export()`, the dependency module's descriptors are NOT part of the framework's ObjC export. SKIE only processes descriptors that are in the framework scope. The synthetic classes exist in the klib but are never enumerated by SKIE.

### Why it doesn't crash without `generateContributionProviders`

Without the flag, Metro generates **nested** contribution interfaces (e.g., `GreetingRepositoryImpl.MetroContributionToAppScope`) inside existing user classes. These nested interfaces inherit the parent class's source file, so `findSourceFile()` succeeds.

### Why Kotlin/Native vanilla ObjC export doesn't crash

Metro marks the generated provider classes with `@Deprecated(level = HIDDEN)`. Kotlin/Native's ObjC export header generator filters out `@Deprecated(HIDDEN)` declarations **before** processing. SKIE runs its descriptor enumeration **before** that filtering, so it hits the synthetic descriptors that K/N would skip.

## Workarounds

### Option A: Don't export modules with `generateContributionProviders`

Remove `export()` for implementation modules. Only export `api` modules:

```kotlin
// shared/build.gradle.kts
target.binaries.framework {
    // export(project(":lib"))  // Don't export impl modules
    // Only export api modules
}
```

### Option B: Disable `generateContributionProviders` on exported modules

Keep the flag disabled on modules that are exported in the framework. The tradeoff: `@ContributesBinding` classes must be `public` instead of `internal`.

### Option C: Don't use `generateContributionProviders` at all

Use `public` classes with `@ContributesBinding` everywhere. This is the simplest workaround but loses the `internal` visibility benefit.

## Suggested Fix (SKIE)

In `ExposedDescriptorsCache.kt:130`, use the safe wrapper that already exists in SKIE (`DeclarationBuilderImpl.kt:96-100`):

```kotlin
// Current (crashes):
mutableTopLevelMembersByFile.getOrPut(callableDeclaration.findSourceFile()) { ... }

// Fix:
val sourceFile = try { callableDeclaration.findSourceFile() } catch (_: Throwable) { return }
mutableTopLevelMembersByFile.getOrPut(sourceFile) { ... }
```

Or skip `@Deprecated(level = HIDDEN)` descriptors during enumeration, matching Kotlin/Native's ObjC export behavior.

## Versions

- Kotlin: 2.3.20
- Metro: 0.13.2
- SKIE: 0.10.11
- Gradle: 9.4.1
