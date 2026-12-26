package com.sentinel.sensor

/**
 * Common lifecycle for any hardware sensor source, so the detection engines
 * can start and stop their inputs without knowing which sensor they are.
 */
interface SensorReader {
    /** Begin delivering readings. */
    fun start()

    /** Stop delivering readings and release resources. */
    fun stop()
}