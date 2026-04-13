# Metro `generateContributionProviders` + KMP Framework `export()` Crash

## Bug

When Metro DI's `generateContributionProviders=true` is enabled on a module that is **exported** in the iOS framework via `export()`, the Kotlin/Native framework linking crashes with:

```
kotlin.NotImplementedError: An operation is not implemented.
	at org.jetbrains.kotlin.backend.common.serialization.LegacyDescriptorUtilsKt.findSourceFile(LegacyDescriptorUtils.kt:47)
	at org.jetbrains.kotlin.backend.konan.objcexport.ObjCExportHeaderGenerator.translatePackageFragments(ObjCExportHeaderGenerator.kt:128)
	at org.jetbrains.kotlin.backend.konan.objcexport.ObjCExportHeaderGenerator.translateModuleDeclarations(ObjCExportHeaderGenerator.kt:78)
	at org.jetbrains.kotlin.backend.konan.objcexport.ObjCExportHeaderGenerator.translateModule(ObjCExportHeaderGenerator.kt:70)
	at org.jetbrains.kotlin.backend.konan.objcexport.ObjCExportKt.produceObjCExportInterface(ObjCExport.kt:89)
	at org.jetbrains.kotlin.backend.konan.driver.phases.ObjCExportKt.ProduceObjCExportInterfacePhase$lambda$1(ObjCExport.kt:27)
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

shared/               # Framework module
  build.gradle.kts    # Does NOT have generateContributionProviders
  src/commonMain/
    AppGraph.kt       # @DependencyGraph
    SessionCallbacks.kt  # @ContributesBinding (public, in same module)
```

## Root Cause

`generateContributionProviders=true` causes Metro's FIR compiler plugin to generate **top-level synthetic provider holder classes** (e.g., `GreetingRepositoryImplContributions`). These generated classes have **no source file** (`SourceElement.NO_SOURCE`).

When the framework module **exports** a dependency that has these synthetic classes via `export(project(":lib"))`, Kotlin/Native's ObjC header generator (`ObjCExportHeaderGenerator`) enumerates all exported descriptors and calls `findSourceFile()` on their members. For the synthetic `*Contributions` classes, this hits `LegacyDescriptorUtils.findSourceFile()` which throws `NotImplementedError` for descriptors with `NO_SOURCE`.

Note: Metro marks these generated classes with `@Deprecated(level = HIDDEN)`. Kotlin/Native's ObjC export normally filters out `HIDDEN` declarations, but `findSourceFile()` is called **before** that filtering happens, so the crash occurs before K/N would have skipped them.

### Why it doesn't crash without `export()`

Without `export()`, the dependency module's descriptors are not part of the framework's ObjC export. The synthetic classes exist in the klib but are never enumerated during framework linking.

### Why it doesn't crash without `generateContributionProviders`

Without the flag, Metro generates **nested** contribution interfaces (e.g., `GreetingRepositoryImpl.MetroContributionToAppScope`) inside existing user classes. These nested interfaces inherit the parent class's source file, so `findSourceFile()` succeeds.

## Versions

- Kotlin: 2.3.20
- Metro: 1.0.0-RC1
- Gradle: 9.4.1
