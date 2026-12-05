package com.zephiiel.pawbudget.nativeapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ExclusionProfile(
    val id: String,
    val name: String,
    val excludedAccounts: List<String>,
    val photoPath: String? = null,
    val budgets: List<Budget> = emptyList(),
)

internal fun profileBudgetsToJson(budgets: List<Budget>): JSONArray = JSONArray().apply {
    budgets.forEach { budget ->
        put(
            JSONObject()
                .put("id", budget.id)
                .put("periodStart", budget.periodStart)
                .put("person", budget.person)
                .put("amount", budget.amount),
        )
    }
}

internal fun profileBudgetsFromJson(array: JSONArray): List<Budget> =
    List(array.length()) { index ->
        val item = array.getJSONObject(index)
        val amount = item.getDouble("amount")
        require(amount.isFinite() && amount > 0.0) { "Profile budget amounts must be greater than zero." }
        val periodStart = item.getString("periodStart")
        java.time.LocalDate.parse(periodStart)
        Budget(
            id = item.getString("id"),
            periodStart = periodStart,
            person = item.getString("person"),
            amount = amount,
        )
    }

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
        val defaultProfile = ExclusionProfile("default", "Default", emptyList())
        val profiles = JSONArray().put(
            JSONObject()
                .put("id", defaultProfile.id)
                .put("name", defaultProfile.name)
                .put("excludedAccounts", JSONArray()),
        )
        check(
            preferences.edit()
                .putString("tracker", emptyData.toJson().toString())
                .putString("profiles", profiles.toString())
                .putString("activeProfileId", defaultProfile.id)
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

    fun loadProfiles(
        currentExclusions: List<String>,
        currentBudgets: List<Budget>,
    ): List<ExclusionProfile> {
        val saved = preferences.getString("profiles", null)
        if (saved == null) {
            val initial = listOf(
                ExclusionProfile(
                    id = "default",
                    name = "Default",
                    excludedAccounts = currentExclusions.distinct().sorted(),
                    budgets = currentBudgets,
                ),
            )
            saveProfileState(load(), initial, initial.single().id)
            return initial
        }
        return try {
            val array = JSONArray(saved)
            require(array.length() > 0) { "At least one profile is required." }
            val ids = List(array.length()) { index -> array.getJSONObject(index).getString("id") }
            val storedActiveId = preferences.getString("activeProfileId", null)
            val legacyBudgetOwnerId = storedActiveId?.takeIf(ids::contains) ?: ids.first()
            var needsMigration = false
            val profiles = List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val id = item.getString("id").takeIf(String::isNotBlank)
                    ?: throw IllegalArgumentException("A profile is missing its ID.")
                val name = item.getString("name").trim().takeIf(String::isNotEmpty)
                    ?: throw IllegalArgumentException("A profile name cannot be empty.")
                val exclusions = item.getJSONArray("excludedAccounts")
                val profileBudgets = if (item.has("budgets")) {
                    profileBudgetsFromJson(item.getJSONArray("budgets"))
                } else {
                    needsMigration = true
                    if (id == legacyBudgetOwnerId) currentBudgets else emptyList()
                }
                ExclusionProfile(
                    id = id,
                    name = name,
                    excludedAccounts = List(exclusions.length()) { exclusions.getString(it) }.distinct().sorted(),
                    photoPath = item.optString("photoPath").takeIf(String::isNotBlank),
                    budgets = profileBudgets,
                )
            }.also { loadedProfiles ->
                require(loadedProfiles.map { it.id }.distinct().size == loadedProfiles.size) {
                    "Profile IDs must be unique."
                }
                if (needsMigration) {
                    saveProfileState(load(), loadedProfiles, legacyBudgetOwnerId)
                }
                loadedProfiles
            }
            profiles
        } catch (error: Exception) {
            throw IllegalStateException("Could not read saved PawBudget profiles: ${error.message}", error)
        }
    }

    fun loadActiveProfileId(profiles: List<ExclusionProfile>): String =
        preferences.getString("activeProfileId", null)
            ?.takeIf { id -> profiles.any { it.id == id } }
            ?: profiles.first().id

    fun saveProfileState(
        data: TrackerData,
        profiles: List<ExclusionProfile>,
        activeProfileId: String,
    ) {
        require(profiles.isNotEmpty()) { "At least one profile is required." }
        require(profiles.any { it.id == activeProfileId }) { "The active profile must exist." }
        val encoded = JSONArray().apply {
            profiles.forEach { profile ->
                put(JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("excludedAccounts", JSONArray(profile.excludedAccounts.distinct().sorted()))
                    profile.photoPath?.let { put("photoPath", it) }
                    put("budgets", profileBudgetsToJson(profile.budgets))
                })
            }
        }
        check(
            preferences.edit()
                .putString("tracker", data.toJson().toString())
                .putString("profiles", encoded.toString())
                .putString("activeProfileId", activeProfileId)
                .commit(),
        ) {
            "Could not save PawBudget data and profile settings."
        }
    }
}
