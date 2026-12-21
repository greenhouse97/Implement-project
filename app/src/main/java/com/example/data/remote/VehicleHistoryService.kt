package com.example.data.remote

import android.net.Uri
import com.example.BuildConfig
import com.example.data.model.CarListing
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class NhtsaRecallResponse(
    @Json(name = "Count") val count: Int = 0,
    @Json(name = "Message") val message: String? = null,
    @Json(name = "results") val resultsLower: List<NhtsaRecallRecord>? = null,
    @Json(name = "Result") val resultUpper: List<NhtsaRecallRecord>? = null
) {
    val recalls: List<NhtsaRecallRecord>
        get() = (resultsLower ?: resultUpper).orEmpty()
}

data class NhtsaRecallRecord(
    @Json(name = "NHTSACampaignNumber") val campaignNumber: String? = null,
    @Json(name = "Component") val component: String? = null,
    @Json(name = "Summary") val summary: String? = null,
    @Json(name = "Consequence") val consequence: String? = null,
    @Json(name = "Remedy") val remedy: String? = null,
    @Json(name = "ModelYear") val modelYear: String? = null,
    @Json(name = "Make") val make: String? = null,
    @Json(name = "Model") val model: String? = null
)

data class HistoryEventRecord(
    val title: String,
    val detail: String,
    val date: String? = null,
    val location: String? = null,
    val odometer: String? = null
)

data class VehicleHistoryReport(
    val listingId: String,
    val vin: String?,
    val vehicleLabel: String,
    val recalls: List<NhtsaRecallRecord>,
    val recallStatusMessage: String,
    val recallFetchSucceeded: Boolean,
    val commercialApiConfigured: Boolean,
    val commercialEvents: List<HistoryEventRecord>,
    val commercialStatusMessage: String,
    val carfaxPurchaseUrl: String,
    val autoCheckPurchaseUrl: String
)

sealed interface VehicleHistoryUiState {
    data object Idle : VehicleHistoryUiState
    data class Loading(val listingId: String) : VehicleHistoryUiState
    data class Success(val report: VehicleHistoryReport) : VehicleHistoryUiState
    data class Error(val message: String) : VehicleHistoryUiState
}

interface NhtsaRecallApi {
    @GET("recalls/recallsByVehicle")
    suspend fun getRecallsByVehicle(
        @Query("make") make: String,
        @Query("model") model: String,
        @Query("modelYear") modelYear: String
    ): NhtsaRecallResponse
}

interface CarsXeHistoryApi {
    @GET("history")
    suspend fun getVehicleHistory(
        @Query("vin") vin: String,
        @Query("key") apiKey: String
    ): Map<String, Any?>
}

class VehicleHistoryService(
    private val recallApi: NhtsaRecallApi = createDefaultRecallApi(),
    private val carsXeApi: CarsXeHistoryApi = createDefaultCarsXeApi(),
    private val carsXeApiKeyProvider: () -> String = { BuildConfig.CARSXE_API_KEY }
) {
    suspend fun fetchReport(listing: CarListing): Result<VehicleHistoryReport> {
        val cleanVin = listing.vin
            ?.let { VinValidator.sanitizeInput(it) }
            ?.takeIf { VinValidator.isValid(it) }
        val vehicleLabel = "${listing.year} ${listing.make} ${listing.model}".trim()
            .ifBlank { listing.title }

        var recalls: List<NhtsaRecallRecord> = emptyList()
        var recallStatusMessage = "No open NHTSA recalls returned."
        var recallSuccess = false

        try {
            val response = recallApi.getRecallsByVehicle(
                make = listing.make.trim(),
                model = listing.model.trim(),
                modelYear = listing.year.toString()
            )
            recalls = response.recalls
            recallSuccess = true
            recallStatusMessage = if (recalls.isEmpty()) {
                "0 open NHTSA safety recalls reported for $vehicleLabel."
            } else {
                "${recalls.size} NHTSA safety recall campaign(s) found for $vehicleLabel."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            recallStatusMessage = "Could not reach NHTSA recall database right now. Try again shortly."
        }

        val apiKey = carsXeApiKeyProvider().trim()
        val commercialConfigured = apiKey.isNotBlank() &&
            apiKey != "CARSXE_API_KEY_DEFAULT_VALUE" &&
            !apiKey.startsWith("YOUR_")
        var commercialEvents: List<HistoryEventRecord> = emptyList()
        val commercialStatusMessage: String

        if (!commercialConfigured) {
            commercialStatusMessage = if (cleanVin != null) {
                "Configure CARSXE_API_KEY in AI Studio Secrets for inline NMVTIS title & odometer checks, or purchase a CARFAX / AutoCheck report for VIN $cleanVin below."
            } else {
                "No VIN listed yet. Ask the seller for the 17-character VIN or purchase a CARFAX / AutoCheck report once received."
            }
        } else if (cleanVin == null) {
            commercialStatusMessage = "A 17-character VIN is required for a CarsXE title and ownership report. Ask the seller for the VIN first."
        } else {
            commercialStatusMessage = try {
                val payload = carsXeApi.getVehicleHistory(vin = cleanVin, apiKey = apiKey)
                commercialEvents = parseCarsXeHistoryPayload(payload)
                val succeeded = payload["success"] as? Boolean ?: commercialEvents.isNotEmpty()
                if (!succeeded && commercialEvents.isEmpty()) {
                    (payload["message"] as? String)
                        ?: "No detailed CarsXE history records returned for VIN $cleanVin."
                } else if (commercialEvents.isEmpty()) {
                    "CarsXE verified VIN $cleanVin with 0 flagged title brands or salvage events."
                } else {
                    "Loaded ${commercialEvents.size} CarsXE history record(s) for VIN $cleanVin."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "CarsXE history lookup failed for VIN $cleanVin. You can still purchase an official CARFAX or AutoCheck report below."
            }
        }

        if (!recallSuccess && !commercialConfigured && cleanVin == null) {
            // Still return a structured report so buyers can view error/status and use CARFAX/AutoCheck external purchase links.
        }

        return Result.success(
            VehicleHistoryReport(
                listingId = listing.id,
                vin = cleanVin,
                vehicleLabel = vehicleLabel,
                recalls = recalls,
                recallStatusMessage = recallStatusMessage,
                recallFetchSucceeded = recallSuccess,
                commercialApiConfigured = commercialConfigured,
                commercialEvents = commercialEvents,
                commercialStatusMessage = commercialStatusMessage,
                carfaxPurchaseUrl = buildCarfaxUrl(cleanVin),
                autoCheckPurchaseUrl = buildAutoCheckUrl(cleanVin)
            )
        )
    }

    companion object {
        private const val NHTSA_RECALL_BASE_URL = "https://api.nhtsa.gov/"
        private const val CARSXE_BASE_URL = "https://api.carsxe.com/"

        fun buildCarfaxUrl(vin: String?): String =
            if (!vin.isNullOrBlank()) {
                "https://www.carfax.com/VehicleHistory/p/Report.cfx?vin=${Uri.encode(vin)}"
            } else {
                "https://www.carfax.com/vehicle-history-reports/"
            }

        fun buildAutoCheckUrl(vin: String?): String =
            if (!vin.isNullOrBlank()) {
                "https://www.autocheck.com/vehiclehistory/?vin=${Uri.encode(vin)}"
            } else {
                "https://www.autocheck.com/vehiclehistory/"
            }

        internal fun parseCarsXeHistoryPayload(payload: Map<String, Any?>): List<HistoryEventRecord> {
            val events = mutableListOf<HistoryEventRecord>()

            val historyInfo = payload["historyInformation"] as? List<*>
            historyInfo?.forEach { entry ->
                val map = entry as? Map<*, *> ?: return@forEach
                val authority = (map["TitleIssuingAuthorityName"] ?: map["state"] ?: map["source"])?.toString()
                val date = (map["TitleIssueDate"] ?: map["date"] ?: map["Date"])?.toString()
                val rawOdometer = (map["VehicleOdometerReadingMeasure"] ?: map["odometer"] ?: map["mileage"])?.toString()
                val odoUnit = (map["VehicleOdometerReadingUnitCode"] ?: "mi")?.toString()
                val odometer = rawOdometer?.let { "$it $odoUnit" }
                val brand = (map["VehicleTitleBrandName"] ?: map["brand"] ?: map["event"])?.toString()
                events.add(
                    HistoryEventRecord(
                        title = brand?.takeIf { it.isNotBlank() } ?: "Title & Registration Record",
                        detail = buildString {
                            if (!authority.isNullOrBlank()) append("Authority: $authority")
                            if (!odometer.isNullOrBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append("Odometer: $odometer")
                            }
                            if (isEmpty()) append("Historical vehicle record")
                        },
                        date = date,
                        location = authority,
                        odometer = odometer
                    )
                )
            }

            val junkRecords = payload["junkAndSalvageInformation"] as? List<*>
            junkRecords?.forEach { entry ->
                val map = entry as? Map<*, *> ?: return@forEach
                val entityName = (map["ReportingEntityName"] ?: map["entity"])?.toString()
                val disposition = (map["VehicleDispositionText"] ?: map["disposition"] ?: "Salvage / Insurance Event").toString()
                val date = (map["RecordDate"] ?: map["date"])?.toString()
                events.add(
                    HistoryEventRecord(
                        title = disposition,
                        detail = entityName?.let { "Reported by $it" } ?: "NMVTIS salvage/insurance record",
                        date = date,
                        location = entityName
                    )
                )
            }

            val brands = payload["titleBrandsInformation"] as? List<*>
            brands?.forEach { entry ->
                val map = entry as? Map<*, *> ?: return@forEach
                val brandName = (map["name"] ?: map["brandName"] ?: map["code"])?.toString()
                val status = (map["status"] ?: map["description"])?.toString()
                if (!brandName.isNullOrBlank() && status != null && !status.equals("Clear", ignoreCase = true)) {
                    events.add(
                        HistoryEventRecord(
                            title = "Title Brand Flag: $brandName",
                            detail = status.ifBlank { "Flagged by NMVTIS state title check" }
                        )
                    )
                }
            }

            return events
        }

        private fun createMoshi(): Moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        private fun createHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        private fun createDefaultRecallApi(): NhtsaRecallApi {
            return Retrofit.Builder()
                .baseUrl(NHTSA_RECALL_BASE_URL)
                .client(createHttpClient())
                .addConverterFactory(MoshiConverterFactory.create(createMoshi()))
                .build()
                .create(NhtsaRecallApi::class.java)
        }

        private fun createDefaultCarsXeApi(): CarsXeHistoryApi {
            return Retrofit.Builder()
                .baseUrl(CARSXE_BASE_URL)
                .client(createHttpClient())
                .addConverterFactory(MoshiConverterFactory.create(createMoshi()))
                .build()
                .create(CarsXeHistoryApi::class.java)
        }
    }
}
