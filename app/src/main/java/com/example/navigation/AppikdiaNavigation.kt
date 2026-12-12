package com.example.navigation

import kotlinx.serialization.Serializable

sealed interface AppikdiaRoute {
    @Serializable
    data object Onboarding : AppikdiaRoute

    @Serializable
    data object Dashboard : AppikdiaRoute

    @Serializable
    data object AppsManager : AppikdiaRoute

    @Serializable
    data object FocusAndLock : AppikdiaRoute

    @Serializable
    data object CoachAndMissions : AppikdiaRoute

    @Serializable
    data object Reports : AppikdiaRoute

    @Serializable
    data object PermissionsCenter : AppikdiaRoute

    @Serializable
    data object SettingsPrivacy : AppikdiaRoute
}
