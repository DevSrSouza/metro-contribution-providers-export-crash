package com.example.shared

import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

object AppScope

interface GreetingRepository {
    fun greet(): String
}

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class GreetingRepositoryImpl : GreetingRepository {
    override fun greet(): String = "Hello from Metro DI!"
}
