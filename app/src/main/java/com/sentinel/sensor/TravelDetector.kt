package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow

/**
 * Reports whether Sentinel currently believes the user is travelling.
 *
 * The first implementation derives travel from the speed of GPS updates while
 * Protection Mode is running. It deliberately does not gate crash detection
 * yet; it only records the state so it can be shown or used later.
 */
@Singleton
class TravelDetector @Inject constructor(
    private val locationMonitor: LocationMonitor
) {
    val isTraveling: StateFlow<Boolean> = locationMonitor.isTraveling
}
