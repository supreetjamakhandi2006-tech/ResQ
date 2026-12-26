package com.sentinel.domain.model

/**
 * Outcome of attempting to notify every saved emergency contact.
 *
 * [failureMessage] is set when at least one message could not be sent, or
 * when no contacts could be reached at all.
 */
data class AlertDispatchResult(
    val sentCount: Int,
    val totalCount: Int,
    val failureMessage: String? = null,
) {
    val wasSent: Boolean get() = sentCount > 0
}
