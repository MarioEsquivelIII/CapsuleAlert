package com.capsulealert.core.common

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps the system clock so "now" can be faked in tests. Inject this instead of
 * calling System.currentTimeMillis() directly.
 */
@Singleton
class TimeProvider @Inject constructor(
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    fun nowMillis(): Long = clock.millis()
    fun zone(): ZoneId = clock.zone
    fun today(): LocalDate = LocalDate.now(clock)
}
