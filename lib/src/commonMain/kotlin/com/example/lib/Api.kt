package com.example.lib

object AppScope

interface GreetingRepository {
    fun greet(): String
}

interface FarewellRepository {
    fun farewell(): String
}
