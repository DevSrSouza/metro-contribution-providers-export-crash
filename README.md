# SKIE + Metro `generateContributionProviders` Crash

## Bug

When Metro DI's `generateContributionProviders=true` is enabled, SKIE crashes during iOS framework linking with:

```
kotlin.NotImplementedError: An operation is not implemented.
    at org.jetbrains.kotlin.backend.common.serialization.LegacyDescriptorUtilsKt.findSourceFile(LegacyDescriptorUtils.kt:47)
    at co.touchlab.skie.kir.descriptor.cache.ExposedDescriptorsCache.exposeGlobalMemberOrExtension(ExposedDescriptorsCache.kt:130)
    at co.touchlab.skie.kir.descriptor.cache.ExposedDescriptorsCache.exposePackageFragment(ExposedDescriptorsCache.kt:89)
    at co.touchlab.skie.kir.descriptor.cache.ExposedDescriptorsCache.exposeModules(ExposedDescriptorsCache.kt:75)
    at co.touchlab.skie.kir.descriptor.NativeDescriptorProvider.<init>(NativeDescriptorProvider.kt:42)
    at co.touchlab.skie.context.MainSkieContext.<init>(MainSkieContext.kt:53)
```

## Reproduce

```bash
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

## Root Cause

Metro's `generateContributionProviders=true` generates **top-level synthetic provider holder classes**
(e.g., `GreetingRepositoryImplContributions`) via the FIR compiler plugin. These classes have **no source file**
because they're synthetically generated — their `SourceElement` is `NO_SOURCE`.

Metro marks these classes with `@Deprecated(level = HIDDEN)`, so Kotlin/Native's vanilla ObjC export **skips them**.
However, SKIE enumerates **all** package descriptors before that filtering happens. When it hits a top-level
callable in the synthetic class and calls `findSourceFile()`, the call reaches
`LegacyDescriptorUtils.findSourceFile()` which throws `NotImplementedError` for descriptors with no source.

SKIE already has a safe `findSourceFileOrNull()` wrapper in `DeclarationBuilderImpl.kt:96-100` but it's
not used at the crash site in `ExposedDescriptorsCache.kt:130`.

## Workaround

Set `generateContributionProviders=false` (the default). This generates nested contribution interfaces
inside existing user classes (which have source files) instead of synthetic top-level classes.

The tradeoff: `@ContributesBinding` classes must be `public` instead of `internal`.

## Versions

- Kotlin: 2.3.20
- Metro: 0.13.2
- SKIE: 0.10.11
- Gradle: 9.4.1

## Suggested Fix (SKIE)

In `ExposedDescriptorsCache.kt:130`, replace:

```kotlin
mutableTopLevelMembersByFile.getOrPut(callableDeclaration.findSourceFile()) { ... }
```

With the safe wrapper already available in SKIE:

```kotlin
val sourceFile = try { callableDeclaration.findSourceFile() } catch (_: Throwable) { return }
mutableTopLevelMembersByFile.getOrPut(sourceFile) { ... }
```

Or skip `@Deprecated(level = HIDDEN)` descriptors during enumeration, matching K/N's ObjC export behavior.
