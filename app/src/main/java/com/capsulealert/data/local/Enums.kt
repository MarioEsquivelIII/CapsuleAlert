package com.capsulealert.data.local

/** Tracks whether a row has been pushed to Supabase yet. */
enum class SyncStatus { PENDING, SYNCED }

/** How a medication is taken. */
enum class MedicationForm { PILL, CAPSULE, LIQUID, INJECTION, INHALER, TOPICAL, OTHER }

/** The kind of dosing schedule. */
enum class ScheduleType { TIMES_OF_DAY, INTERVAL_HOURS, AS_NEEDED }

/** Outcome of a single scheduled dose. */
enum class DoseStatus { PENDING, TAKEN, SKIPPED, MISSED, LATE }

/** Lifecycle of a scheduled alarm. */
enum class ReminderStatus { SCHEDULED, FIRED, CANCELLED }

/** Caregiver access level (Phase 4). */
enum class CaregiverPermission { VIEW, MANAGE }
