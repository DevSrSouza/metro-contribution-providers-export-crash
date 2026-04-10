package com.example.lib

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

// Simulates our @ContributesTo binding containers in dependency modules
@BindingContainer
@ContributesTo(AppScope::class)
public object LibBindings {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideMessage(): String = "hello"
}
