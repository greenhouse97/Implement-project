package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.Locale
import java.util.concurrent.TimeUnit

data class NhtsaVinApiResponse(
    @Json(name = "Count") val count: Int = 0,
    @Json(name = "Message") val message: String? = null,
    @Json(name = "Results") val results: List<NhtsaVinResultItem> = emptyList()
)

data class NhtsaVinResultItem(
    @Json(name = "Make") val make: String? = null,
    @Json(name = "Model") val model: String? = null,
    @Json(name = "ModelYear") val modelYear: String? = null,
    @Json(name = "BodyClass") val bodyClass: String? = null,
    @Json(name = "FuelTypePrimary") val fuelTypePrimary: String? = null,
    @Json(name = "TransmissionStyle") val transmissionStyle: String? = null,
    @Json(name = "DriveType") val driveType: String? = null,
    @Json(name = "ErrorCode") val errorCode: String? = null,
    @Json(name = "ErrorText") val errorText: String? = null
)

data class VinDecodeResult(
    val vin: String,
    val year: String,
    val make: String,
    val model: String,
    val suggestedBodyType: String? = null,
    val suggestedFuelType: String? = null,
    val suggestedTransmission: String? = null,
    val suggestedDrivetrain: String? = null
)

sealed interface VinLookupUiState {
    data object Idle : VinLookupUiState
    data class Loading(val vin: String) : VinLookupUiState
    data class Success(val decoded: VinDecodeResult) : VinLookupUiState
    data class Error(val message: String) : VinLookupUiState
}

interface NhtsaVinApi {
    @GET("api/vehicles/DecodeVinValues/{vin}")
    suspend fun decodeVin(
        @Path("vin") vin: String,
        @Query("format") format: String = "json"
    ): NhtsaVinApiResponse
}

object VinValidator {
    private val VIN_REGEX = Regex("^[A-HJ-NPR-Z0-9]{17}$")

    fun sanitizeInput(raw: String): String {
        return raw.uppercase(Locale.US)
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .filterNot { it == 'I' || it == 'O' || it == 'Q' }
            .take(17)
    }

    fun isValid(vin: String): Boolean = VIN_REGEX.matches(vin)
}

class VinLookupService(
    private val api: NhtsaVinApi = createDefaultApi()
) {
    suspend fun decodeVin(rawVin: String): Result<VinDecodeResult> {
        val cleanVin = VinValidator.sanitizeInput(rawVin)
        if (!VinValidator.isValid(cleanVin)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid 17-character VIN (letters I, O, Q are not used).")
            )
        }

        return try {
            val response = api.decodeVin(cleanVin)
            val row = response.results.firstOrNull()
                ?: return Result.failure(IllegalStateException("No vehicle record returned for this VIN."))

            val year = row.modelYear?.trim().orEmpty().filter(Char::isDigit).take(4)
            val rawMake = row.make?.trim().orEmpty()
            val rawModel = row.model?.trim().orEmpty()

            if (year.length != 4 || rawMake.isBlank() || rawModel.isBlank()) {
                return Result.failure(
                    IllegalStateException("Could not match year, make, and model for this VIN. Please enter details manually.")
                )
            }

            Result.success(
                VinDecodeResult(
                    vin = cleanVin,
                    year = year,
                    make = formatBrandCase(rawMake),
                    model = rawModel,
                    suggestedBodyType = mapBodyType(row.bodyClass, row.fuelTypePrimary),
                    suggestedFuelType = mapFuelType(row.fuelTypePrimary),
                    suggestedTransmission = mapTransmission(row.transmissionStyle),
                    suggestedDrivetrain = mapDrivetrain(row.driveType)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Unable to reach VIN lookup service. Check your connection or enter vehicle details manually.",
                    e
                )
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://vpic.nhtsa.dot.gov/"
        private val UPPERCASE_MAKES = setOf("BMW", "GMC", "MINI", "RAM", "FIAT", "BYD")

        private fun createDefaultApi(): NhtsaVinApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(NhtsaVinApi::class.java)
        }

        internal fun formatBrandCase(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.uppercase(Locale.US) in UPPERCASE_MAKES) {
                return if (trimmed.equals("RAM", ignoreCase = true) || trimmed.equals("MINI", ignoreCase = true)) {
                    trimmed.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
                } else {
                    trimmed.uppercase(Locale.US)
                }
            }
            return trimmed.lowercase(Locale.US)
                .split(" ", "-")
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> ch.titlecase(Locale.US) }
                }
        }

        internal fun mapBodyType(bodyClass: String?, fuelPrimary: String?): String? {
            val fuel = fuelPrimary.orEmpty().lowercase(Locale.US)
            val body = bodyClass.orEmpty().lowercase(Locale.US)
            return when {
                body.contains("pickup") || body.contains("truck") -> "Truck"
                body.contains("suv") || body.contains("sport utility") || body.contains("crossover") -> "SUV"
                body.contains("hatchback") || body.contains("liftback") -> "Hatchback"
                body.contains("coupe") || body.contains("convertible") || body.contains("roadster") -> "Coupe"
                body.contains("sedan") || body.contains("saloon") -> "Sedan"
                fuel.contains("electric") && body.isBlank() -> "EV"
                else -> null
            }
        }

        internal fun mapFuelType(fuelPrimary: String?): String? {
            val fuel = fuelPrimary.orEmpty().lowercase(Locale.US)
            return when {
                fuel.contains("electric") && !fuel.contains("hybrid") -> "Electric"
                fuel.contains("hybrid") -> "Hybrid"
                fuel.contains("diesel") -> "Diesel"
                fuel.contains("gasoline") || fuel.contains("petrol") -> "Gasoline"
                else -> null
            }
        }

        internal fun mapTransmission(style: String?): String? {
            val lower = style.orEmpty().lowercase(Locale.US)
            return when {
                lower.contains("manual") -> "Manual"
                lower.contains("automatic") || lower.contains("cvt") || lower.contains("dual") -> "Automatic"
                else -> null
            }
        }

        internal fun mapDrivetrain(drive: String?): String? {
            val lower = drive.orEmpty().lowercase(Locale.US)
            return when {
                lower.contains("awd") || lower.contains("all-wheel") || lower.contains("all wheel") -> "AWD"
                lower.contains("4wd") || lower.contains("4x4") || lower.contains("four-wheel") || lower.contains("4-wheel") -> "4WD"
                lower.contains("rwd") || lower.contains("rear-wheel") || lower.contains("rear wheel") || lower.contains("4x2") -> "RWD"
                lower.contains("fwd") || lower.contains("front-wheel") || lower.contains("front wheel") -> "FWD"
                else -> null
            }
        }
    }
}
