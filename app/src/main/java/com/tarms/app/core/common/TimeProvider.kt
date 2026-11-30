package com.tarms.app.core.common

interface TimeProvider {
    fun nowEpochMs(): Long
}

class SystemTimeProvider : TimeProvider {
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}
