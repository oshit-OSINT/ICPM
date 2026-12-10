package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ParcelScope(val displayName: String, val badgeLabel: String) {
    INTERNATIONAL("International", "INTL"),
    LOCAL("Local / Domestic", "LOCAL");

    companion object {
        fun fromRaw(raw: String?): ParcelScope =
            entries.firstOrNull { it.name == raw } ?: LOCAL
    }
}

enum class ParcelStatus(
    val displayName: String,
    val shortLabel: String,
    val progressIndex: Int,
) {
    PENDING("Label Created", "Pending", 0),
    IN_TRANSIT("In Transit", "In Transit", 1),
    CUSTOMS("Customs Clearance", "Customs", 2),
    OUT_FOR_DELIVERY("Out for Delivery", "Out Today", 3),
    DELIVERED("Delivered", "Delivered", 4),
    EXCEPTION("Attention Needed", "Exception", 2);

    companion object {
        fun fromRaw(raw: String?): ParcelStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Parcel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackingNumber: String = "",
    val label: String = "",
    val carrierId: String = "",
    val carrierName: String = "",
    val scope: String = ParcelScope.LOCAL.name,
    val status: String = ParcelStatus.PENDING.name,
    val archived: Boolean = false,
    val pinned: Boolean = false,
    val originCountryCode: String = "",
    val originCity: String = "",
    val destinationCountryCode: String = "",
    val destinationCity: String = "",
    val serviceType: String = "",
    val estimatedDeliveryText: String = "",
    val customsStatus: String = "",
    val weightText: String = "",
    val notes: String = "",
    val latestEventText: String = "",
    val latestLocation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedScope: ParcelScope
        get() = ParcelScope.fromRaw(scope)

    val parsedStatus: ParcelStatus
        get() = ParcelStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Checkpoint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val parcelId: String = "",
    val title: String = "",
    val location: String = "",
    val statusTag: String = ParcelStatus.IN_TRANSIT.name,
    val eventTimeText: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedStatus: ParcelStatus
        get() = ParcelStatus.fromRaw(statusTag)
}
