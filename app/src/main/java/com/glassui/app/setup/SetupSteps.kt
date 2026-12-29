package com.glassui.app.setup

enum class SetupStep(val required: Boolean) {
    ACCESSIBILITY(true),
    NOTIFICATIONS(true),
    WRITE_SETTINGS(true),

    /** Lets the bar hide in full-screen apps. */
    OVERLAY(false),

    /** Keeps the service from being put to sleep. */
    BATTERY(false),

    /** Shows the names of networks and paired devices. */
    NAMES(false),

    /** Lets Wi-Fi, Bluetooth and similar tiles toggle with one tap. */
    SHIZUKU(false),
}

/** The first required permission still missing, or null when the app can work. */
fun nextStep(granted: Set<SetupStep>): SetupStep? =
    SetupStep.entries.firstOrNull { it.required && it !in granted }
