plugins {
    kotlin("multiplatform")
    id("dev.zacsweers.metro")
    id("co.touchlab.skie")
}

metro {
    generateContributionProviders.set(true)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
}
