package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.carrier.CarrierRegistry
import com.example.data.NewCheckpointInput
import com.example.model.Checkpoint
import com.example.model.Parcel
import com.example.model.ParcelScope
import com.example.model.ParcelStatus
import com.example.ui.components.ParcelProgressStepper
import com.example.ui.components.RouteTrajectoryStrip
import com.example.ui.components.ScopePill
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColors
import com.example.ui.viewmodel.ParcelDetailViewModel
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParcelDetailScreen(
    viewModel: ParcelDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parcelState by viewModel.parcelState.collectAsStateWithLifecycle()
    val checkpointsState by viewModel.checkpointsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var showCheckpointDialog by remember { mutableStateOf(false) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val currentParcel = (parcelState as? UiState.Success)?.data

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Text(
                        text = currentParcel?.label ?: "Shipment Details",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (currentParcel != null) {
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename parcel")
                        }
                        IconButton(onClick = { viewModel.togglePinned(currentParcel) }) {
                            Icon(
                                imageVector = if (currentParcel.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (currentParcel.pinned) "Unpin" else "Pin",
                                tint = if (currentParcel.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.toggleArchived(currentParcel) }) {
                            Icon(
                                imageVector = if (currentParcel.archived) Icons.Rounded.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (currentParcel.archived) "Restore" else "Archive",
                            )
                        }
                        IconButton(onClick = {
                            val shareText = buildString {
                                append("${currentParcel.label}\n")
                                append("Carrier: ${currentParcel.carrierName}\n")
                                append("Tracking #: ${currentParcel.trackingNumber}\n")
                                append("Status: ${currentParcel.parsedStatus.displayName}")
                                if (currentParcel.latestEventText.isNotBlank()) {
                                    append("\nLatest: ${currentParcel.latestEventText}")
                                }
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Tracking Info"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share tracking info")
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete parcel",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (val pState = parcelState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(pState.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is UiState.Success -> {
                    val parcel = pState.data
                    if (parcel == null) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Parcel not found", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = onBack) { Text("Back to Dashboard") }
                            }
                        }
                    } else {
                        val checkpoints = (checkpointsState as? UiState.Success)?.data ?: emptyList()
                        val carrier = CarrierRegistry.findById(parcel.carrierId)

                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Hero Telemetry Card
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ScopePill(scope = parcel.parsedScope)
                                                Text(
                                                    text = parcel.carrierName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            StatusPill(status = parcel.parsedStatus)
                                        }

                                        // Tracking # row
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = parcel.trackingNumber,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(parcel.trackingNumber))
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy tracking number",
                                                )
                                            }
                                        }

                                        RouteTrajectoryStrip(
                                            originCode = parcel.originCountryCode,
                                            originCity = parcel.originCity,
                                            destinationCode = parcel.destinationCountryCode,
                                            destinationCity = parcel.destinationCity,
                                            scope = parcel.parsedScope,
                                            status = parcel.parsedStatus,
                                        )

                                        ParcelProgressStepper(
                                            status = parcel.parsedStatus,
                                            scope = parcel.parsedScope,
                                        )

                                        // Metadata Pills
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (parcel.serviceType.isNotBlank()) {
                                                MetadataLine("Service Tier", parcel.serviceType)
                                            }
                                            if (parcel.estimatedDeliveryText.isNotBlank()) {
                                                MetadataLine("Estimated Arrival", parcel.estimatedDeliveryText)
                                            }
                                            if (parcel.parsedScope == ParcelScope.INTERNATIONAL || parcel.customsStatus.isNotBlank()) {
                                                MetadataLine(
                                                    "Customs / Clearance",
                                                    parcel.customsStatus.ifBlank { "Standard Cross-Border Clearance" },
                                                )
                                            }
                                            if (parcel.weightText.isNotBlank()) {
                                                MetadataLine("Weight", parcel.weightText)
                                            }
                                            if (parcel.notes.isNotBlank()) {
                                                MetadataLine("Notes", parcel.notes)
                                            }
                                        }
                                    }
                                }
                            }

                            // Carrier Portal & Checkpoint Actions
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Button(
                                            onClick = { showCheckpointDialog = true },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("log_checkpoint_button"),
                                            shape = MaterialTheme.shapes.medium,
                                        ) {
                                            Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (parcel.parsedStatus == ParcelStatus.DELIVERED) {
                                                    "Add Note Event"
                                                } else {
                                                    "Log Checkpoint"
                                                }
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { showEditDetailsDialog = true },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("edit_route_button"),
                                            shape = MaterialTheme.shapes.medium,
                                        ) {
                                            Text("Edit Route / ETA")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                val url = carrier.buildTrackingUrl(parcel.trackingNumber)
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_official_carrier_button"),
                                            shape = MaterialTheme.shapes.medium,
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Launch, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Live ${carrier.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val url = CarrierRegistry.buildUniversalLookupUrl(parcel.trackingNumber)
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = MaterialTheme.shapes.medium,
                                        ) {
                                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("17TRACK Web", maxLines = 1)
                                        }
                                    }
                                }
                            }

                            // Timeline Header
                            item {
                                Text(
                                    text = "Shipment Timeline (${checkpoints.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }

                            if (checkpoints.isEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "No checkpoints logged yet. Tap 'Log Checkpoint' to add transit or customs updates.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(checkpoints, key = { _, cp -> cp.id }) { index, cp ->
                                    CheckpointTimelineRow(
                                        checkpoint = cp,
                                        isLatest = index == 0,
                                        isLast = index == checkpoints.lastIndex,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckpointDialog && currentParcel != null) {
        AddCheckpointDialog(
            parcel = currentParcel,
            onDismiss = { showCheckpointDialog = false },
            onSubmit = { input ->
                viewModel.addCheckpoint(currentParcel, input) {
                    showCheckpointDialog = false
                }
            },
        )
    }

    if (showEditDetailsDialog && currentParcel != null) {
        EditRouteDetailsDialog(
            parcel = currentParcel,
            onDismiss = { showEditDetailsDialog = false },
            onSubmit = { customs, eta, originCity, destCity, notes ->
                viewModel.updateRouteDetails(
                    parcel = currentParcel,
                    customsStatus = customs,
                    estimatedDeliveryText = eta,
                    originCity = originCity,
                    destinationCity = destCity,
                    notes = notes,
                ) {
                    showEditDetailsDialog = false
                }
            },
        )
    }

    if (showRenameDialog && currentParcel != null) {
        RenameParcelDialog(
            initialLabel = currentParcel.label,
            onDismiss = { showRenameDialog = false },
            onSubmit = { newLabel ->
                viewModel.renameParcel(currentParcel, newLabel) {
                    showRenameDialog = false
                }
            },
        )
    }

    if (showDeleteConfirm && currentParcel != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Parcel?") },
            text = {
                Text("This permanently removes \"${currentParcel.label}\" (${currentParcel.trackingNumber}) and its checkpoint history.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteParcel(onDeleted = onBack)
                    },
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun MetadataLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CheckpointTimelineRow(
    checkpoint: Checkpoint,
    isLatest: Boolean,
    isLast: Boolean,
) {
    val (accent, _) = statusColors(checkpoint.parsedStatus)
    val dotColor = if (isLatest) accent else MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(if (isLatest) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(54.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = if (isLatest) 2.dp else 0.dp,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 8.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = checkpoint.eventTimeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = checkpoint.parsedStatus.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Text(
                    text = checkpoint.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (checkpoint.location.isNotBlank()) {
                    Text(
                        text = checkpoint.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (checkpoint.notes.isNotBlank()) {
                    Text(
                        text = checkpoint.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCheckpointDialog(
    parcel: Parcel,
    onDismiss: () -> Unit,
    onSubmit: (NewCheckpointInput) -> Unit,
) {
    val defaultTime = remember {
        SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
    }
    val isLockedDelivered = parcel.parsedStatus == ParcelStatus.DELIVERED
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(parcel.latestLocation) }
    var eventTime by remember { mutableStateOf(defaultTime) }
    var statusTag by remember {
        mutableStateOf(
            if (isLockedDelivered) ParcelStatus.DELIVERED else parcel.parsedStatus
        )
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isLockedDelivered) "Add Delivery Note Event" else "Log Tracking Checkpoint") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isLockedDelivered) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ParcelStatus.entries.forEach { st ->
                            FilterChip(
                                selected = statusTag == st,
                                onClick = { statusTag = st },
                                label = { Text(st.shortLabel) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Event Description") },
                    placeholder = { Text("e.g. Cleared Customs / Arrived at Hub") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 80) location = it },
                    label = { Text("Location / Facility") },
                    placeholder = { Text("e.g. Frankfurt Airport, DE") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = eventTime,
                    onValueChange = { if (it.length <= 40) eventTime = it },
                    label = { Text("Event Time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 200) notes = it },
                    label = { Text("Optional Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        NewCheckpointInput(
                            parcelId = parcel.id,
                            title = title.trim(),
                            location = location.trim(),
                            statusTag = statusTag,
                            eventTimeText = eventTime.trim(),
                            notes = notes.trim(),
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && eventTime.trim().isNotEmpty(),
            ) {
                Text("Save Event")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditRouteDetailsDialog(
    parcel: Parcel,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit,
) {
    val isLockedDelivered = parcel.parsedStatus == ParcelStatus.DELIVERED
    var customs by remember { mutableStateOf(parcel.customsStatus) }
    var eta by remember { mutableStateOf(parcel.estimatedDeliveryText) }
    var originCity by remember { mutableStateOf(parcel.originCity) }
    var destCity by remember { mutableStateOf(parcel.destinationCity) }
    var notes by remember { mutableStateOf(parcel.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Route & Customs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isLockedDelivered) {
                    OutlinedTextField(
                        value = originCity,
                        onValueChange = { if (it.length <= 60) originCity = it },
                        label = { Text("Origin City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = destCity,
                        onValueChange = { if (it.length <= 60) destCity = it },
                        label = { Text("Destination City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = eta,
                        onValueChange = { if (it.length <= 40) eta = it },
                        label = { Text("Estimated Delivery") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customs,
                        onValueChange = { if (it.length <= 60) customs = it },
                        label = { Text("Customs / Clearance Status") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(customs, eta, originCity, destCity, notes) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun RenameParcelDialog(
    initialLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var label by remember { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Parcel") },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 80) label = it },
                label = { Text("Parcel Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(label.trim()) },
                enabled = label.trim().isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
