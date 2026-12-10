package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Checkpoint
import com.example.model.Parcel
import com.example.model.ParcelScope
import com.example.model.ParcelStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NewParcelInput(
    val trackingNumber: String,
    val label: String,
    val carrierId: String,
    val carrierName: String,
    val scope: ParcelScope,
    val status: ParcelStatus = ParcelStatus.IN_TRANSIT,
    val originCountryCode: String = "",
    val originCity: String = "",
    val destinationCountryCode: String = "",
    val destinationCity: String = "",
    val serviceType: String = "",
    val estimatedDeliveryText: String = "",
    val customsStatus: String = "",
    val weightText: String = "",
    val notes: String = "",
    val initialEventTitle: String = "",
    val initialEventLocation: String = "",
)

data class NewCheckpointInput(
    val parcelId: String,
    val title: String,
    val location: String,
    val statusTag: ParcelStatus,
    val eventTimeText: String,
    val notes: String = "",
)

class ParcelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun parcelsCollection(uid: String) =
        db.collection("users").document(uid).collection("parcels")

    fun observeParcels(userId: String): Flow<List<Parcel>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/parcels"
        emitAll(
            parcelsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Parcel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Parcel> { it.pinned }
                            .thenBy { it.archived }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeParcel(userId: String, parcelId: String): Flow<Parcel?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        require(parcelId.isNotBlank()) { "Parcel ID cannot be blank." }
        val docRef = parcelsCollection(uid).document(parcelId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        Parcel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCheckpoints(userId: String, parcelId: String): Flow<List<Checkpoint>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        require(parcelId.isNotBlank()) { "Parcel ID cannot be blank." }
        val colRef = parcelsCollection(uid).document(parcelId).collection("checkpoints")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Checkpoint::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createParcel(input: NewParcelInput): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parcels"
        return try {
            val uid = requireUserId()
            val cleanCode = input.trackingNumber.trim().uppercase(Locale.US)
            require(cleanCode.length in 3..64) { "Tracking number must be 3 to 64 characters." }
            val cleanLabel = input.label.trim()
            require(cleanLabel.length in 1..80) { "Parcel label must be 1 to 80 characters." }

            val docRef = parcelsCollection(uid).document()
            docPath = docRef.path

            val defaultEventTitle = input.initialEventTitle.trim().ifBlank {
                when (input.status) {
                    ParcelStatus.PENDING -> "Shipment label created"
                    ParcelStatus.IN_TRANSIT -> if (input.scope == ParcelScope.INTERNATIONAL) {
                        "Departed international origin facility"
                    } else {
                        "In transit to local distribution hub"
                    }
                    ParcelStatus.CUSTOMS -> "Arrived at import customs facility"
                    ParcelStatus.OUT_FOR_DELIVERY -> "Out for delivery with local courier"
                    ParcelStatus.DELIVERED -> "Delivered to recipient"
                    ParcelStatus.EXCEPTION -> "Delivery alert logged"
                }
            }.take(140)

            val defaultLocation = input.initialEventLocation.trim().ifBlank {
                listOfNotNull(
                    input.originCity.trim().takeIf { it.isNotBlank() },
                    input.originCountryCode.trim().uppercase(Locale.US).takeIf { it.isNotBlank() }
                ).joinToString(", ")
            }.take(80)

            val parcelPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "trackingNumber" to cleanCode,
                "label" to cleanLabel,
                "carrierId" to input.carrierId.trim().take(40).ifBlank { "universal_postal" },
                "carrierName" to input.carrierName.trim().take(60).ifBlank { "Universal Carrier" },
                "scope" to input.scope.name,
                "status" to input.status.name,
                "archived" to false,
                "pinned" to false,
                "originCountryCode" to input.originCountryCode.trim().uppercase(Locale.US).take(4).ifBlank { null },
                "originCity" to input.originCity.trim().take(60).ifBlank { null },
                "destinationCountryCode" to input.destinationCountryCode.trim().uppercase(Locale.US).take(4).ifBlank { null },
                "destinationCity" to input.destinationCity.trim().take(60).ifBlank { null },
                "serviceType" to input.serviceType.trim().take(50).ifBlank { null },
                "estimatedDeliveryText" to input.estimatedDeliveryText.trim().take(40).ifBlank { null },
                "customsStatus" to input.customsStatus.trim().take(60).ifBlank { null },
                "weightText" to input.weightText.trim().take(30).ifBlank { null },
                "notes" to input.notes.trim().take(300).ifBlank { null },
                "latestEventText" to defaultEventTitle.ifBlank { null },
                "latestLocation" to defaultLocation.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(docRef, parcelPayload)

            val cpRef = docRef.collection("checkpoints").document()
            val timeFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.US)
            val cpPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "parcelId" to docRef.id,
                "title" to defaultEventTitle.take(100),
                "location" to defaultLocation.ifBlank { null },
                "statusTag" to input.status.name,
                "eventTimeText" to timeFormat.format(Date()),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(cpRef, cpPayload)

            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCheckpointAndAdvanceStatus(
        currentParcel: Parcel,
        input: NewCheckpointInput,
    ): Result<Unit> {
        var cpPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parcels/${input.parcelId}/checkpoints"
        return try {
            val uid = requireUserId()
            require(input.parcelId.isNotBlank()) { "Parcel ID is required." }
            val cleanTitle = input.title.trim()
            require(cleanTitle.length in 1..100) { "Checkpoint title must be 1 to 100 characters." }
            val cleanTime = input.eventTimeText.trim()
            require(cleanTime.length in 1..40) { "Event time must be 1 to 40 characters." }

            val parcelRef = parcelsCollection(uid).document(input.parcelId)
            val cpRef = parcelRef.collection("checkpoints").document()
            cpPath = cpRef.path

            val cpPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "parcelId" to input.parcelId,
                "title" to cleanTitle,
                "location" to input.location.trim().take(80).ifBlank { null },
                "statusTag" to input.statusTag.name,
                "eventTimeText" to cleanTime,
                "notes" to input.notes.trim().take(200).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(cpRef, cpPayload)

            // If parcel is not in terminal DELIVERED state, update status & latest summary
            if (currentParcel.parsedStatus != ParcelStatus.DELIVERED) {
                val parcelUpdates = mutableMapOf<String, Any>(
                    "status" to input.statusTag.name,
                    "latestEventText" to cleanTitle.take(140),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val cleanLoc = input.location.trim().take(80)
                if (cleanLoc.isNotBlank()) {
                    parcelUpdates["latestLocation"] = cleanLoc
                }
                if (input.statusTag == ParcelStatus.DELIVERED) {
                    parcelUpdates["estimatedDeliveryText"] = "Delivered"
                }
                batch.update(parcelRef, parcelUpdates)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, cpPath)
            Result.failure(e)
        }
    }

    suspend fun updateParcelOrganization(
        parcel: Parcel,
        label: String = parcel.label,
        pinned: Boolean = parcel.pinned,
        archived: Boolean = parcel.archived,
        notes: String = parcel.notes,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parcels/${parcel.id}"
        return try {
            val uid = requireUserId()
            require(parcel.id.isNotBlank()) { "Parcel ID is required." }
            val cleanLabel = label.trim()
            require(cleanLabel.length in 1..80) { "Label must be 1 to 80 characters." }

            val docRef = parcelsCollection(uid).document(parcel.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "label" to cleanLabel,
                    "pinned" to pinned,
                    "archived" to archived,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateParcelRouteDetails(
        parcel: Parcel,
        customsStatus: String,
        estimatedDeliveryText: String,
        originCity: String,
        destinationCity: String,
        notes: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parcels/${parcel.id}"
        return try {
            val uid = requireUserId()
            require(parcel.id.isNotBlank()) { "Parcel ID is required." }
            val docRef = parcelsCollection(uid).document(parcel.id)
            docPath = docRef.path

            val updates = if (parcel.parsedStatus == ParcelStatus.DELIVERED) {
                mapOf(
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf(
                    "customsStatus" to customsStatus.trim().take(60),
                    "estimatedDeliveryText" to estimatedDeliveryText.trim().take(40),
                    "originCity" to originCity.trim().take(60),
                    "destinationCity" to destinationCity.trim().take(60),
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteParcel(parcelId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parcels/$parcelId"
        return try {
            val uid = requireUserId()
            require(parcelId.isNotBlank()) { "Parcel ID is required." }
            val parcelRef = parcelsCollection(uid).document(parcelId)
            docPath = parcelRef.path

            val checkpoints = parcelRef.collection("checkpoints").get().await()
            val batch = db.batch()
            checkpoints.documents.forEach { cp -> batch.delete(cp.reference) }
            batch.delete(parcelRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadSampleShipments(): Result<Unit> {
        val samples = listOf(
            NewParcelInput(
                trackingNumber = "EE984210557JP",
                label = "Custom Mechanical Keycaps",
                carrierId = "japan_post",
                carrierName = "Japan Post / EMS",
                scope = ParcelScope.INTERNATIONAL,
                status = ParcelStatus.CUSTOMS,
                originCountryCode = "JP",
                originCity = "Tokyo",
                destinationCountryCode = "US",
                destinationCity = "Seattle, WA",
                serviceType = "EMS International Express",
                estimatedDeliveryText = "Est. Dec 14",
                customsStatus = "Cleared Import Customs",
                weightText = "0.85 kg",
                notes = "Signature required upon arrival",
                initialEventTitle = "Cleared customs inspection at ISC Los Angeles",
                initialEventLocation = "Los Angeles, US",
            ),
            NewParcelInput(
                trackingNumber = "1Z999AA10123456784",
                label = "Studio Monitor Desk Stands",
                carrierId = "ups",
                carrierName = "UPS",
                scope = ParcelScope.LOCAL,
                status = ParcelStatus.OUT_FOR_DELIVERY,
                originCountryCode = "US",
                originCity = "Portland, OR",
                destinationCountryCode = "US",
                destinationCity = "Seattle, WA",
                serviceType = "UPS Ground",
                estimatedDeliveryText = "Today by 18:00",
                weightText = "4.2 kg",
                initialEventTitle = "Out for delivery from Seattle Hub",
                initialEventLocation = "Seattle, WA",
            ),
            NewParcelInput(
                trackingNumber = "SF1628492038471",
                label = "CNC Aluminum Enclosure",
                carrierId = "sf_express",
                carrierName = "SF Express",
                scope = ParcelScope.INTERNATIONAL,
                status = ParcelStatus.IN_TRANSIT,
                originCountryCode = "CN",
                originCity = "Shenzhen",
                destinationCountryCode = "US",
                destinationCity = "San Francisco, CA",
                serviceType = "SF International Air",
                estimatedDeliveryText = "Est. Dec 16",
                customsStatus = "Export Manifested",
                weightText = "1.9 kg",
                initialEventTitle = "Departed Shenzhen Bao'an Air Cargo Terminal",
                initialEventLocation = "Shenzhen, CN",
            ),
            NewParcelInput(
                trackingNumber = "TBA309847125004",
                label = "USB-C GaN Travel Charger",
                carrierId = "amazon_logistics",
                carrierName = "Amazon Logistics",
                scope = ParcelScope.LOCAL,
                status = ParcelStatus.DELIVERED,
                originCountryCode = "US",
                originCity = "Kent, WA",
                destinationCountryCode = "US",
                destinationCity = "Seattle, WA",
                serviceType = "Same-Day Local",
                estimatedDeliveryText = "Delivered",
                initialEventTitle = "Delivered to mailroom locker #4B",
                initialEventLocation = "Seattle, WA",
            ),
        )
        for (sample in samples) {
            val result = createParcel(sample)
            if (result.isFailure) return Result.failure(result.exceptionOrNull()!!)
        }
        return Result.success(Unit)
    }
}
