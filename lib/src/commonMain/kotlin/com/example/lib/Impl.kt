package com.example.lib

import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// internal class — works because generateContributionProviders=true in this module
@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class GreetingRepositoryImpl : GreetingRepository {
    override fun greet(): String = "Hello from Metro DI!"
}

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class FarewellRepositoryImpl : FarewellRepository {
    override fun farewell(): String = "Goodbye!"
}
