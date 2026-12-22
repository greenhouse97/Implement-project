package com.example.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ListingDraftData(
    val vinText: String = "",
    val make: String = "",
    val model: String = "",
    val yearText: String = "2022",
    val priceText: String = "",
    val mileageText: String = "",
    val bodyType: String = "Sedan",
    val fuelType: String = "Gasoline",
    val transmission: String = "Automatic",
    val drivetrain: String = "FWD",
    val mpgText: String = "",
    val condition: String = "Excellent",
    val color: String = "Silver",
    val selectedCity: String = "",
    val selectedLat: Double = 37.7749,
    val selectedLng: Double = -122.4194,
    val selectedPaymentMethods: List<String> = emptyList(),
    val selectedInstallmentCadences: List<String> = emptyList(),
    val allowZeroDepositPlan: Boolean = false,
    val gigWorkEligible: Boolean = false,
    val allowRentToOwnZeroDown: Boolean = false,
    val selectedGigPlatforms: List<String> = emptyList(),
    val description: String = "",
    val photoBase64: String? = null,
    val firstTimeMsoEnabled: Boolean = false,
    val savedAtEpochMs: Long = 0L
) {
    fun toJsonString(): String {
        val obj = JSONObject().apply {
            put("vinText", vinText)
            put("make", make)
            put("model", model)
            put("yearText", yearText)
            put("priceText", priceText)
            put("mileageText", mileageText)
            put("bodyType", bodyType)
            put("fuelType", fuelType)
            put("transmission", transmission)
            put("drivetrain", drivetrain)
            put("mpgText", mpgText)
            put("condition", condition)
            put("color", color)
            put("selectedCity", selectedCity)
            put("selectedLat", selectedLat)
            put("selectedLng", selectedLng)
            put("selectedPaymentMethods", JSONArray(selectedPaymentMethods))
            put("selectedInstallmentCadences", JSONArray(selectedInstallmentCadences))
            put("allowZeroDepositPlan", allowZeroDepositPlan)
            put("gigWorkEligible", gigWorkEligible)
            put("allowRentToOwnZeroDown", allowRentToOwnZeroDown)
            put("selectedGigPlatforms", JSONArray(selectedGigPlatforms))
            put("description", description)
            if (photoBase64 != null) {
                put("photoBase64", photoBase64)
            } else {
                put("photoBase64", JSONObject.NULL)
            }
            put("firstTimeMsoEnabled", firstTimeMsoEnabled)
            put("savedAtEpochMs", savedAtEpochMs)
        }
        return obj.toString()
    }

    companion object {
        fun fromJsonString(raw: String): ListingDraftData? {
            return try {
                val obj = JSONObject(raw)
                ListingDraftData(
                    vinText = obj.optString("vinText", ""),
                    make = obj.optString("make", ""),
                    model = obj.optString("model", ""),
                    yearText = obj.optString("yearText", "2022"),
                    priceText = obj.optString("priceText", ""),
                    mileageText = obj.optString("mileageText", ""),
                    bodyType = obj.optString("bodyType", "Sedan"),
                    fuelType = obj.optString("fuelType", "Gasoline"),
                    transmission = obj.optString("transmission", "Automatic"),
                    drivetrain = obj.optString("drivetrain", "FWD"),
                    mpgText = obj.optString("mpgText", ""),
                    condition = obj.optString("condition", "Excellent"),
                    color = obj.optString("color", "Silver"),
                    selectedCity = obj.optString("selectedCity", ""),
                    selectedLat = obj.optDouble("selectedLat", 37.7749),
                    selectedLng = obj.optDouble("selectedLng", -122.4194),
                    selectedPaymentMethods = jsonArrayToList(obj.optJSONArray("selectedPaymentMethods")),
                    selectedInstallmentCadences = jsonArrayToList(obj.optJSONArray("selectedInstallmentCadences")),
                    allowZeroDepositPlan = obj.optBoolean("allowZeroDepositPlan", false),
                    gigWorkEligible = obj.optBoolean("gigWorkEligible", false),
                    allowRentToOwnZeroDown = obj.optBoolean("allowRentToOwnZeroDown", false),
                    selectedGigPlatforms = jsonArrayToList(obj.optJSONArray("selectedGigPlatforms")),
                    description = obj.optString("description", ""),
                    photoBase64 = if (obj.isNull("photoBase64")) null else obj.optString("photoBase64").takeIf { it.isNotBlank() },
                    firstTimeMsoEnabled = obj.optBoolean("firstTimeMsoEnabled", false),
                    savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L)
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun jsonArrayToList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val value = arr.optString(i, "")
                if (value.isNotBlank()) out.add(value)
            }
            return out
        }
    }
}

object ListingDraftStore {
    private const val PREFS_NAME = "listing_coach_drafts"

    private fun draftKey(userId: String): String =
        "draft_${userId.ifBlank { "default" }}"

    fun saveDraft(context: Context, userId: String, draft: ListingDraftData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(draftKey(userId), draft.toJsonString())
            .apply()
    }

    fun loadDraft(context: Context, userId: String): ListingDraftData? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(draftKey(userId), null) ?: return null
        return ListingDraftData.fromJsonString(raw)
    }

    fun clearDraft(context: Context, userId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(draftKey(userId))
            .apply()
    }
}
