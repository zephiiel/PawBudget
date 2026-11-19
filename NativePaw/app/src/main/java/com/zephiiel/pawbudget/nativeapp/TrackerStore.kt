package com.zephiiel.pawbudget.nativeapp

import android.content.Context
import org.json.JSONObject

enum class AppThemeMode(val label: String) {
    Light("Light"),
    Dark("Dark"),
    System("System"),
}

class TrackerStore(context: Context) {
    private val preferences = context.getSharedPreferences("pawbudget.native.data", Context.MODE_PRIVATE)

    fun hasStoredTrackerData(): Boolean = preferences.contains("tracker")

    fun shouldShowOnboarding(isFreshInstall: Boolean, hasNoTransactions: Boolean): Boolean =
        !preferences.getBoolean("onboardingCompleted", false) &&
            (isFreshInstall || hasNoTransactions)

    fun markOnboardingCompleted() {
        check(preferences.edit().putBoolean("onboardingCompleted", true).commit()) {
            "Could not save the onboarding preference."
        }
    }

    fun deleteEverythingAndRestartOnboarding(): TrackerData {
        val emptyData = TrackerData(
            cycleStartDay = 1,
            categories = TrackerData.defaultCategories,
            accounts = emptyList(),
        )
        check(
            preferences.edit()
                .putString("tracker", emptyData.toJson().toString())
                .putBoolean("onboardingCompleted", false)
                .commit(),
        ) {
            "Could not delete the saved PawBudget data."
        }
        return emptyData
    }

    fun loadThemeMode(): AppThemeMode =
        preferences.getString("themeMode", AppThemeMode.System.name)
            ?.let { saved -> AppThemeMode.entries.firstOrNull { it.name == saved } }
            ?: AppThemeMode.System

    fun saveThemeMode(themeMode: AppThemeMode) {
        check(preferences.edit().putString("themeMode", themeMode.name).commit()) {
            "Could not save the theme preference."
        }
    }

    fun load(): TrackerData {
        val saved = preferences.getString("tracker", null) ?: return TrackerData.initial().also(::save)
        return try {
            TrackerData.fromBackup(JSONObject(saved))
        } catch (error: Exception) {
            throw IllegalStateException("Could not read saved PawBudget data: ${error.message}", error)
        }
    }

    fun save(data: TrackerData) {
        check(preferences.edit().putString("tracker", data.toJson().toString()).commit()) {
            "Could not save changes to this device."
        }
    }
}
