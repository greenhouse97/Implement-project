package com.example.data.repository

import android.content.Context
import com.example.data.model.CarListing
import com.example.data.remote.HistoryEventRecord
import com.example.data.remote.NhtsaRecallRecord
import com.example.data.remote.VehicleHistoryReport
import com.example.data.remote.VehicleHistoryService
import com.example.data.remote.VinValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class CachedVehicleHistoryEntry(
    val vin: String,
    val fetchedAtEpochMs: Long,
    val recalls: List<NhtsaRecallRecord>,
    val recallStatusMessage: String,
    val recallFetchSucceeded: Boolean,
    val commercialApiConfigured: Boolean,
    val commercialEvents: List<HistoryEventRecord>,
    val commercialStatusMessage: String,
    val carsXeSucceeded: Boolean
) {
    fun toReport(listing: CarListing): VehicleHistoryReport {
        val cleanVin = VinValidator.sanitizeInput(vin)
        val vehicleLabel = "${listing.year} ${listing.make} ${listing.model}".trim()
            .ifBlank { listing.title }
        return VehicleHistoryReport(
            listingId = listing.id,
            vin = cleanVin,
            vehicleLabel = vehicleLabel,
            recalls = recalls,
            recallStatusMessage = recallStatusMessage,
            recallFetchSucceeded = recallFetchSucceeded,
            commercialApiConfigured = commercialApiConfigured,
            commercialEvents = commercialEvents,
            commercialStatusMessage = commercialStatusMessage,
            carfaxPurchaseUrl = VehicleHistoryService.buildCarfaxUrl(cleanVin),
            autoCheckPurchaseUrl = VehicleHistoryService.buildAutoCheckUrl(cleanVin),
            fromCache = true,
            fetchedAtEpochMs = fetchedAtEpochMs,
            carsXeSucceeded = carsXeSucceeded
        )
    }
}

class VehicleHistoryCacheStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val PREFS_NAME = "vehicle_history_cache_prefs"
        const val KEY_PREFIX = "vin_cache_"
        const val TTL_MS = 7L * 24 * 60 * 60 * 1000 // 7 days in milliseconds

        internal fun serializeEntry(entry: CachedVehicleHistoryEntry): String {
            val obj = JSONObject()
            obj.put("vin", entry.vin)
            obj.put("fetchedAtEpochMs", entry.fetchedAtEpochMs)
            obj.put("recallStatusMessage", entry.recallStatusMessage)
            obj.put("recallFetchSucceeded", entry.recallFetchSucceeded)
            obj.put("commercialApiConfigured", entry.commercialApiConfigured)
            obj.put("commercialStatusMessage", entry.commercialStatusMessage)
            obj.put("carsXeSucceeded", entry.carsXeSucceeded)

            val recallsArray = JSONArray()
            entry.recalls.forEach { r ->
                val rObj = JSONObject()
                if (r.campaignNumber != null) rObj.put("campaignNumber", r.campaignNumber)
                if (r.component != null) rObj.put("component", r.component)
                if (r.summary != null) rObj.put("summary", r.summary)
                if (r.consequence != null) rObj.put("consequence", r.consequence)
                if (r.remedy != null) rObj.put("remedy", r.remedy)
                if (r.modelYear != null) rObj.put("modelYear", r.modelYear)
                if (r.make != null) rObj.put("make", r.make)
                if (r.model != null) rObj.put("model", r.model)
                recallsArray.put(rObj)
            }
            obj.put("recalls", recallsArray)

            val eventsArray = JSONArray()
            entry.commercialEvents.forEach { e ->
                val eObj = JSONObject()
                eObj.put("title", e.title)
                eObj.put("detail", e.detail)
                if (e.date != null) eObj.put("date", e.date)
                if (e.location != null) eObj.put("location", e.location)
                if (e.odometer != null) eObj.put("odometer", e.odometer)
                eventsArray.put(eObj)
            }
            obj.put("commercialEvents", eventsArray)

            return obj.toString()
        }

        internal fun deserializeEntry(jsonStr: String): CachedVehicleHistoryEntry? {
            return runCatching {
                val obj = JSONObject(jsonStr)
                val vin = obj.getString("vin")
                val fetchedAtEpochMs = obj.getLong("fetchedAtEpochMs")
                val recallStatusMessage = obj.optString("recallStatusMessage", "")
                val recallFetchSucceeded = obj.optBoolean("recallFetchSucceeded", false)
                val commercialApiConfigured = obj.optBoolean("commercialApiConfigured", false)
                val commercialStatusMessage = obj.optString("commercialStatusMessage", "")
                val carsXeSucceeded = obj.optBoolean("carsXeSucceeded", false)

                val recalls = mutableListOf<NhtsaRecallRecord>()
                val recallsArray = obj.optJSONArray("recalls")
                if (recallsArray != null) {
                    for (i in 0 until recallsArray.length()) {
                        val rObj = recallsArray.getJSONObject(i)
                        recalls.add(
                            NhtsaRecallRecord(
                                campaignNumber = rObj.optString("campaignNumber").takeIf { it.isNotBlank() },
                                component = rObj.optString("component").takeIf { it.isNotBlank() },
                                summary = rObj.optString("summary").takeIf { it.isNotBlank() },
                                consequence = rObj.optString("consequence").takeIf { it.isNotBlank() },
                                remedy = rObj.optString("remedy").takeIf { it.isNotBlank() },
                                modelYear = rObj.optString("modelYear").takeIf { it.isNotBlank() },
                                make = rObj.optString("make").takeIf { it.isNotBlank() },
                                model = rObj.optString("model").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }

                val events = mutableListOf<HistoryEventRecord>()
                val eventsArray = obj.optJSONArray("commercialEvents")
                if (eventsArray != null) {
                    for (i in 0 until eventsArray.length()) {
                        val eObj = eventsArray.getJSONObject(i)
                        events.add(
                            HistoryEventRecord(
                                title = eObj.getString("title"),
                                detail = eObj.getString("detail"),
                                date = eObj.optString("date").takeIf { it.isNotBlank() },
                                location = eObj.optString("location").takeIf { it.isNotBlank() },
                                odometer = eObj.optString("odometer").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }

                CachedVehicleHistoryEntry(
                    vin = vin,
                    fetchedAtEpochMs = fetchedAtEpochMs,
                    recalls = recalls,
                    recallStatusMessage = recallStatusMessage,
                    recallFetchSucceeded = recallFetchSucceeded,
                    commercialApiConfigured = commercialApiConfigured,
                    commercialEvents = events,
                    commercialStatusMessage = commercialStatusMessage,
                    carsXeSucceeded = carsXeSucceeded
                )
            }.getOrNull()
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memoryCache = ConcurrentHashMap<String, CachedVehicleHistoryEntry>()

    init {
        CoroutineScope(ioDispatcher).launch {
            loadAllFromDisk()
        }
    }

    private fun isExpired(fetchedAtEpochMs: Long, now: Long = clock()): Boolean {
        if (fetchedAtEpochMs <= 0L) return true
        return (now - fetchedAtEpochMs) > TTL_MS
    }

    private fun loadAllFromDisk() {
        val now = clock()
        val all = prefs.all
        val toRemove = mutableListOf<String>()
        all.forEach { (key, value) ->
            if (key.startsWith(KEY_PREFIX) && value is String) {
                val entry = deserializeEntry(value)
                if (entry != null && !isExpired(entry.fetchedAtEpochMs, now)) {
                    val cleanVin = VinValidator.sanitizeInput(entry.vin)
                    if (cleanVin.length == 17) {
                        memoryCache[cleanVin] = entry
                    }
                } else {
                    toRemove.add(key)
                }
            }
        }
        if (toRemove.isNotEmpty()) {
            val editor = prefs.edit()
            toRemove.forEach { editor.remove(it) }
            editor.apply()
        }
    }

    fun getInMemory(rawVin: String): CachedVehicleHistoryEntry? {
        val cleanVin = VinValidator.sanitizeInput(rawVin)
        if (cleanVin.length != 17) return null
        val entry = memoryCache[cleanVin] ?: return null
        if (isExpired(entry.fetchedAtEpochMs, clock())) {
            memoryCache.remove(cleanVin)
            CoroutineScope(ioDispatcher).launch {
                prefs.edit().remove(KEY_PREFIX + cleanVin).apply()
            }
            return null
        }
        return entry
    }

    suspend fun get(rawVin: String): CachedVehicleHistoryEntry? {
        val cleanVin = VinValidator.sanitizeInput(rawVin)
        if (cleanVin.length != 17) return null
        val memoryEntry = getInMemory(cleanVin)
        if (memoryEntry != null) return memoryEntry

        return withContext(ioDispatcher) {
            val raw = prefs.getString(KEY_PREFIX + cleanVin, null) ?: return@withContext null
            val entry = deserializeEntry(raw) ?: return@withContext null
            if (isExpired(entry.fetchedAtEpochMs, clock())) {
                prefs.edit().remove(KEY_PREFIX + cleanVin).apply()
                null
            } else {
                memoryCache[cleanVin] = entry
                entry
            }
        }
    }

    suspend fun put(rawVin: String, entry: CachedVehicleHistoryEntry) {
        val cleanVin = VinValidator.sanitizeInput(rawVin)
        if (cleanVin.length != 17) return
        memoryCache[cleanVin] = entry
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_PREFIX + cleanVin, serializeEntry(entry)).apply()
        }
    }

    suspend fun clear() {
        memoryCache.clear()
        withContext(ioDispatcher) {
            prefs.edit().clear().apply()
        }
    }
}
