package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.OutStateImportComplianceEngine
import com.example.data.model.OutStateImportPrep
import com.example.data.remote.VinValidator
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OutStateImportPrepRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing transfer compliance.")

    fun observeOutStateImportPreps(userId: String): Flow<List<OutStateImportPrep>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/outStateImportPreps"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("outStateImportPreps")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OutStateImportPrep::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePrep(userId: String, prep: OutStateImportPrep): Result<Unit> {
        var docPath = "users/$userId/outStateImportPreps"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user compliance write." }
            val normalized = OutStateImportComplianceEngine.normalizePrep(prep.copy(userId = uid))
            val cleanTitle = normalized.vehicleTitle.trim().take(120).ifBlank { "Transfer Compliance Vehicle" }
            val cleanVin = normalized.vin?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                val sanitized = VinValidator.sanitizeInput(raw)
                require(VinValidator.isValid(sanitized)) {
                    "VIN must be 17 alphanumeric characters (excluding I, O, Q)."
                }
                sanitized
            }
            val cleanSource = normalized.sourceStateOrCountry.trim().take(60).ifBlank { "Out-of-State" }
            val cleanNote = normalized.verificationNote?.trim()?.take(400)?.takeIf { it.isNotEmpty() }
            val cleanListingId = normalized.listingId?.trim()?.takeIf { it.isNotEmpty() }

            val colRef = db.collection("users").document(uid).collection("outStateImportPreps")
            val docRef = if (normalized.id.isNotBlank()) colRef.document(normalized.id) else colRef.document()
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "listingId" to cleanListingId,
                    "vehicleTitle" to cleanTitle,
                    "vin" to cleanVin,
                    "transferType" to normalized.transferType,
                    "sourceStateOrCountry" to cleanSource,
                    "stateCode" to normalized.stateCode,
                    "countyName" to normalized.countyName.take(80),
                    "cityName" to normalized.cityName.take(80),
                    "completedItemIds" to normalized.completedItemIds.take(20),
                    "verificationNote" to cleanNote,
                    "vinInspected" to normalized.vinInspected,
                    "emissionsOrEpaCleared" to normalized.emissionsOrEpaCleared,
                    "readinessStatus" to normalized.readinessStatus,
                    "verifiedCount" to normalized.verifiedCount,
                    "totalCount" to normalized.totalCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "listingId" to cleanListingId,
                    "vehicleTitle" to cleanTitle,
                    "vin" to cleanVin,
                    "transferType" to normalized.transferType,
                    "sourceStateOrCountry" to cleanSource,
                    "stateCode" to normalized.stateCode,
                    "countyName" to normalized.countyName.take(80),
                    "cityName" to normalized.cityName.take(80),
                    "completedItemIds" to normalized.completedItemIds.take(20),
                    "verificationNote" to cleanNote,
                    "vinInspected" to normalized.vinInspected,
                    "emissionsOrEpaCleared" to normalized.emissionsOrEpaCleared,
                    "readinessStatus" to normalized.readinessStatus,
                    "verifiedCount" to normalized.verifiedCount,
                    "totalCount" to normalized.totalCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePrep(userId: String, prepId: String): Result<Unit> {
        val path = "users/$userId/outStateImportPreps/$prepId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user compliance delete." }
            if (prepId.isBlank()) return Result.success(Unit)
            db.collection("users")
                .document(uid)
                .collection("outStateImportPreps")
                .document(prepId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
