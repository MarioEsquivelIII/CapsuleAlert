package com.capsulealert.core.common

/** Centralised notification channel ids and intent keys used across the app. */
object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_REFILLS = "refills"
    const val CHANNEL_LOCATION = "location_safeguard"
}

/** Intent action / extra keys shared between schedulers, receivers and the UI. */
object IntentKeys {
    const val ACTION_REMINDER_FIRED = "com.capsulealert.action.REMINDER_FIRED"
    const val ACTION_MARK_TAKEN = "com.capsulealert.action.MARK_TAKEN"
    const val ACTION_SNOOZE = "com.capsulealert.action.SNOOZE"
    const val ACTION_SKIP = "com.capsulealert.action.SKIP"

    const val EXTRA_MEDICATION_ID = "extra_medication_id"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"
    const val EXTRA_REQUEST_CODE = "extra_request_code"
}
