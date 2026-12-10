package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NewCheckpointInput
import com.example.data.ParcelRepository
import com.example.model.Checkpoint
import com.example.model.Parcel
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

class ParcelDetailViewModel(
    private val repository: ParcelRepository,
    private val currentUserId: String,
    private val parcelId: String,
) : ViewModel() {

    val parcelState: StateFlow<UiState<Parcel?>> = repository.observeParcel(currentUserId, parcelId)
        .map<Parcel?, UiState<Parcel?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing parcel detail", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load parcel"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val checkpointsState: StateFlow<UiState<List<Checkpoint>>> =
        repository.observeCheckpoints(currentUserId, parcelId)
            .map<List<Checkpoint>, UiState<List<Checkpoint>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing checkpoints", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load checkpoints"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun addCheckpoint(parcel: Parcel, input: NewCheckpointInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addCheckpointAndAdvanceStatus(parcel, input)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _message.value = "Checkpoint logged"
                    onSuccess()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Could not add checkpoint"
                },
            )
        }
    }

    fun updateRouteDetails(
        parcel: Parcel,
        customsStatus: String,
        estimatedDeliveryText: String,
        originCity: String,
        destinationCity: String,
        notes: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateParcelRouteDetails(
                parcel = parcel,
                customsStatus = customsStatus,
                estimatedDeliveryText = estimatedDeliveryText,
                originCity = originCity,
                destinationCity = destinationCity,
                notes = notes,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _message.value = "Shipment details updated"
                    onSuccess()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Update failed"
                },
            )
        }
    }

    fun renameParcel(parcel: Parcel, newLabel: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateParcelOrganization(parcel = parcel, label = newLabel)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _message.value = "Label updated"
                    onSuccess()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Rename failed"
                },
            )
        }
    }

    fun togglePinned(parcel: Parcel) {
        viewModelScope.launch {
            repository.updateParcelOrganization(parcel = parcel, pinned = !parcel.pinned)
                .onFailure { e -> _message.value = e.localizedMessage ?: "Update failed" }
        }
    }

    fun toggleArchived(parcel: Parcel) {
        viewModelScope.launch {
            val next = !parcel.archived
            repository.updateParcelOrganization(parcel = parcel, archived = next)
                .fold(
                    onSuccess = { _message.value = if (next) "Archived" else "Restored" },
                    onFailure = { e -> _message.value = e.localizedMessage ?: "Update failed" },
                )
        }
    }

    fun deleteParcel(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteParcel(parcelId)
            _isBusy.value = false
            result.fold(
                onSuccess = { onDeleted() },
                onFailure = { e -> _message.value = e.localizedMessage ?: "Could not delete parcel" },
            )
        }
    }

    private companion object {
        const val TAG = "ParcelDetailVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
