plugins {
    kotlin("multiplatform")
    id("dev.zacsweers.metro")
    id("co.touchlab.skie")
}

// NOTE: NO generateContributionProviders here — SKIE runs in this module

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // Export lib (like our real project exports data/impl as api)
            export(project(":lib"))
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":lib"))
        }
    }
}
