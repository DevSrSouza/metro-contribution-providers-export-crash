package com.example.shared

import com.example.lib.AppScope
import com.example.lib.FarewellRepository
import com.example.lib.GreetingRepository
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@DependencyGraph(AppScope::class)
interface AppGraph {
    val greetingRepository: GreetingRepository
    val farewellRepository: FarewellRepository
    val sessionCallbacks: SessionCallbacks
    val message: String
}
