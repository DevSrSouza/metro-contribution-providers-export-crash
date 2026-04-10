plugins {
    kotlin("multiplatform")
    id("dev.zacsweers.metro")
}

metro {
    generateContributionProviders.set(true)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()
}
