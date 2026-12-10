package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NewParcelInput
import com.example.data.ParcelRepository
import com.example.model.Parcel
import com.example.model.ParcelScope
import com.example.model.ParcelStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ParcelFilter(val label: String) {
    ALL("All Active"),
    INTERNATIONAL("International"),
    LOCAL("Local"),
    CUSTOMS("Customs"),
    DELIVERED("Delivered"),
    ARCHIVED("Archived"),
}

class ParcelDashboardViewModel(
    private val repository: ParcelRepository,
    private val currentUserId: String,
) : ViewModel() {

    val parcelsState: StateFlow<UiState<List<Parcel>>> = repository.observeParcels(currentUserId)
        .map<List<Parcel>, UiState<List<Parcel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing parcels", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load parcels"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _selectedFilter = MutableStateFlow(ParcelFilter.ALL)
    val selectedFilter: StateFlow<ParcelFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setFilter(filter: ParcelFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun createParcel(input: NewParcelInput, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createParcel(input)
            _isBusy.value = false
            result.fold(
                onSuccess = { parcelId ->
                    _snackbarMessage.value = "Tracking ${input.trackingNumber.uppercase()} added"
                    onCreated(parcelId)
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Could not save parcel"
                },
            )
        }
    }

    fun togglePinned(parcel: Parcel) {
        viewModelScope.launch {
            val result = repository.updateParcelOrganization(
                parcel = parcel,
                pinned = !parcel.pinned,
            )
            result.onFailure { e ->
                _snackbarMessage.value = e.localizedMessage ?: "Could not update pin"
            }
        }
    }

    fun toggleArchived(parcel: Parcel) {
        viewModelScope.launch {
            val newArchived = !parcel.archived
            val result = repository.updateParcelOrganization(
                parcel = parcel,
                archived = newArchived,
            )
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (newArchived) "Parcel archived" else "Parcel restored"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Could not update archive"
                },
            )
        }
    }

    fun deleteParcel(parcelId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteParcel(parcelId)
            _isBusy.value = false
            result.fold(
                onSuccess = { _snackbarMessage.value = "Parcel removed" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to remove parcel" },
            )
        }
    }

    fun loadSampleShipments() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loadSampleShipments()
            _isBusy.value = false
            result.fold(
                onSuccess = { _snackbarMessage.value = "Sample international & local parcels loaded" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Could not load samples" },
            )
        }
    }

    companion object {
        private const val TAG = "ParcelDashboardVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun applyFilterAndSearch(
            parcels: List<Parcel>,
            filter: ParcelFilter,
            query: String,
        ): List<Parcel> {
            val trimmed = query.trim().lowercase()
            return parcels.filter { parcel ->
                val matchesFilter = when (filter) {
                    ParcelFilter.ALL -> !parcel.archived
                    ParcelFilter.INTERNATIONAL -> !parcel.archived && parcel.parsedScope == ParcelScope.INTERNATIONAL
                    ParcelFilter.LOCAL -> !parcel.archived && parcel.parsedScope == ParcelScope.LOCAL
                    ParcelFilter.CUSTOMS -> !parcel.archived && parcel.parsedStatus == ParcelStatus.CUSTOMS
                    ParcelFilter.DELIVERED -> !parcel.archived && parcel.parsedStatus == ParcelStatus.DELIVERED
                    ParcelFilter.ARCHIVED -> parcel.archived
                }
                if (!matchesFilter) return@filter false
                if (trimmed.isEmpty()) return@filter true
                parcel.label.lowercase().contains(trimmed) ||
                    parcel.trackingNumber.lowercase().contains(trimmed) ||
                    parcel.carrierName.lowercase().contains(trimmed) ||
                    parcel.originCity.lowercase().contains(trimmed) ||
                    parcel.destinationCity.lowercase().contains(trimmed)
            }
        }
    }
}
