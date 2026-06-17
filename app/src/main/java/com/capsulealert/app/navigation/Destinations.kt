package com.capsulealert.app.navigation

/** Navigation routes. Kept as simple string constants for the MVP. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val MEDICATIONS = "medications"
    const val ADD_EDIT_MED = "addEditMed"          // optional ?medId=
    const val HISTORY = "history"
    const val REFILLS = "refills"
    const val SETTINGS = "settings"

    const val ARG_MED_ID = "medId"
    fun addEditMed(medId: String? = null): String =
        if (medId == null) ADD_EDIT_MED else "$ADD_EDIT_MED?$ARG_MED_ID=$medId"
}

/** Bottom-navigation tabs shown on the main app shell. */
enum class TopLevelTab(val route: String, val label: String) {
    HOME(Routes.HOME, "Today"),
    MEDS(Routes.MEDICATIONS, "Meds"),
    HISTORY(Routes.HISTORY, "History"),
    REFILLS(Routes.REFILLS, "Refills"),
    SETTINGS(Routes.SETTINGS, "Settings"),
}
