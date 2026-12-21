package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.DriverLicenseCheckResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class SellerVerificationService {

    private val verificationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "isDriverLicense" to Schema.boolean(
                    description = "True if the photo shows a real government-issued driver's license or official state/national photo ID card."
                ),
                "isReadable" to Schema.boolean(
                    description = "True if the card layout, portrait photo, and key text are legible without severe blur, heavy glare, or heavy cropping."
                ),
                "notExpired" to Schema.boolean(
                    description = "True unless an expiration date is clearly visible and already expired."
                ),
                "notScreenCapture" to Schema.boolean(
                    description = "True if the image is a direct photo of a physical ID card rather than a photo of a monitor, phone screen, or paper printout."
                ),
                "nameConsistent" to Schema.boolean(
                    description = "True if the ID holder name is plausible with the seller display name or if the display name is generic; false only if there is an obvious mismatch between two completely different full names."
                ),
                "rejectionReason" to Schema.string(
                    description = "Concise, helpful reason explaining why verification failed and how the user can retake the photo. Empty string if verified."
                )
            )
        )
    }

    private val verificationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verificationSchema
            },
            systemInstruction = content {
                text(VERIFICATION_SYSTEM_PROMPT)
            }
        )
    }

    suspend fun inspectDriverLicense(
        bitmap: Bitmap,
        sellerDisplayName: String
    ): Result<DriverLicenseCheckResult> {
        return try {
            val prompt = buildString {
                append("Inspect this photo captured by a car marketplace seller for identity verification. ")
                if (sellerDisplayName.isNotBlank()) {
                    append("The seller's account display name is \"$sellerDisplayName\". ")
                }
                append("Evaluate whether this is a valid, readable, non-expired physical driver's license or government ID card, ")
                append("and return the structured verification JSON without repeating sensitive ID numbers.")
            }
            val response = withTimeout(60_000L) {
                verificationModel.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }
            val jsonString = response.text
                ?: throw IllegalStateException("Verification service returned an empty response.")
            Result.success(parseVerificationResponse(jsonString))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Driver's license verification timed out", e)
            Result.failure(
                IllegalStateException("Verification timed out after 60 seconds. Check your connection and try again.", e)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI driver's license verification failed", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "SellerVerificationSvc"

        private val VERIFICATION_SYSTEM_PROMPT = """
            You are an automated seller identity verification inspector for a local peer-to-peer car marketplace.
            Examine the supplied camera photo strictly to verify whether it shows a genuine physical driver's license
            or government-issued photo ID.
            Rules:
            - Never repeat, transcribe, or return raw driver's license numbers, dates of birth, or street addresses in rejectionReason.
            - Set isDriverLicense=true only if the image clearly depicts a driver's license or official government photo ID card.
            - Set isReadable=true if the portrait and card text are sharp enough to verify authenticity without severe glare, blur, or cut-off edges.
            - Set notExpired=false if an expiration date is clearly printed and in the past (current year is 2026); otherwise true.
            - Set notScreenCapture=false if the image clearly shows pixels, bezels, moire patterns of a computer/phone screen, or a flat black-and-white photocopy.
            - For nameConsistent: allow nicknames, initials (e.g., "Alex M."), or generic names ("Local Lemon Car Member"); set false only if an obviously unrelated full name appears.
            - Provide a short, polite, actionable rejectionReason (max 140 chars) if any of isDriverLicense, isReadable, notExpired, or notScreenCapture is false.
        """.trimIndent()

        internal fun parseVerificationResponse(jsonString: String): DriverLicenseCheckResult {
            val json = JSONObject(jsonString)
            val isDriverLicense = json.optBoolean("isDriverLicense", false)
            val isReadable = json.optBoolean("isReadable", false)
            val notExpired = json.optBoolean("notExpired", false)
            val notScreenCapture = json.optBoolean("notScreenCapture", false)
            val nameConsistent = json.optBoolean("nameConsistent", true)
            val rawReason = json.optString("rejectionReason", "").trim()

            val verified = isDriverLicense && isReadable && notExpired && notScreenCapture
            val rejectionReason = if (verified) {
                null
            } else {
                rawReason.ifBlank {
                    when {
                        !isDriverLicense ->
                            "Please take a clear photo of a valid government-issued driver's license."
                        !notScreenCapture ->
                            "Please photograph your physical driver's license directly, not a screen or printout."
                        !isReadable ->
                            "Your ID details were blurred or obscured by glare. Retake in bright, even light."
                        !notExpired ->
                            "The driver's license appears to be expired. Please use a current, unexpired ID."
                        else ->
                            "Unable to verify your driver's license. Please retake a clear photo."
                    }
                }
            }

            return DriverLicenseCheckResult(
                isDriverLicense = isDriverLicense,
                isReadable = isReadable,
                notExpired = notExpired,
                notScreenCapture = notScreenCapture,
                nameConsistent = nameConsistent,
                verified = verified,
                rejectionReason = rejectionReason
            )
        }
    }
}
