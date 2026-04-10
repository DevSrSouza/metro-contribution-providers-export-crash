package com.example.shared

import com.example.lib.AppScope
import com.example.lib.GreetingRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// Simulates SessionCallbacks in our real project:
// @ContributesBinding in the shared module (where SKIE runs), WITHOUT generateContributionProviders

interface Callbacks {
    fun onLogout()
}

@Inject
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
public class SessionCallbacks(
    private val greetingRepository: GreetingRepository,
) : Callbacks {
    override fun onLogout() {
        greetingRepository.greet()
    }
}
