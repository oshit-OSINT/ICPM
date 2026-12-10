package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.carrier.CarrierDetector
import com.example.carrier.CarrierInfo
import com.example.carrier.CarrierRegistry
import com.example.data.NewParcelInput
import com.example.model.ParcelScope
import com.example.model.ParcelStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddParcelSheet(
    initialTrackingNumber: String = "",
    initialCarrierId: String? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenScanner: () -> Unit,
    onSubmit: (NewParcelInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    var trackingNumber by remember(initialTrackingNumber) {
        mutableStateOf(initialTrackingNumber)
    }
    var label by remember { mutableStateOf("") }
    var selectedCarrier by remember(initialCarrierId) {
        mutableStateOf(initialCarrierId?.let { CarrierRegistry.findById(it) } ?: CarrierRegistry.carriers.first())
    }
    var userOverrodeCarrier by remember(initialCarrierId) { mutableStateOf(initialCarrierId != null) }
    var scope by remember(initialCarrierId) {
        mutableStateOf(initialCarrierId?.let { CarrierRegistry.findById(it).defaultScope } ?: ParcelScope.INTERNATIONAL)
    }
    var userOverrodeScope by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(ParcelStatus.IN_TRANSIT) }
    var originCountry by remember { mutableStateOf("") }
    var originCity by remember { mutableStateOf("") }
    var destinationCountry by remember { mutableStateOf("") }
    var destinationCity by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf("") }
    var estimatedDelivery by remember { mutableStateOf("") }
    var customsStatus by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }
    var showCarrierPicker by remember { mutableStateOf(false) }

    val detection = remember(trackingNumber) { CarrierDetector.detect(trackingNumber) }

    LaunchedEffect(detection) {
        val top = detection.primaryMatch
        if (top != null && !userOverrodeCarrier) {
            selectedCarrier = top.carrier
            if (!userOverrodeScope) {
                scope = top.suggestedScope
            }
            if (originCountry.isBlank() && top.originCountryCode.isNotBlank()) {
                originCountry = top.originCountryCode
            }
            if (serviceType.isBlank()) {
                serviceType = top.suggestedServiceType
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Track New Parcel",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Tracking Number + Paste + Scan
            OutlinedTextField(
                value = trackingNumber,
                onValueChange = { trackingNumber = it },
                label = { Text("Tracking / Waybill Number") },
                placeholder = { Text("e.g. EE123456789JP, 1Z999AA..., TBA...") },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tracking_number_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text
                        if (!pasted.isNullOrBlank()) {
                            trackingNumber = CarrierDetector.normalizeCode(pasted)
                            userOverrodeCarrier = false
                            userOverrodeScope = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("paste_tracking_button"),
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste")
                }

                OutlinedButton(
                    onClick = onOpenScanner,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_barcode_button"),
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Barcode")
                }
            }

            // Auto-detection Banner
            if (detection.primaryMatch != null) {
                val primary = detection.primaryMatch!!
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (primary.checksumVerified) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Detected: ${selectedCarrier.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = buildString {
                                append(primary.confidenceLabel)
                                if (primary.originCountryName.isNotBlank()) {
                                    append(" · Origin: ${primary.originCountryName}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )

                        if (detection.matches.size > 1) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                detection.matches.take(4).forEach { match ->
                                    FilterChip(
                                        selected = selectedCarrier.id == match.carrier.id,
                                        onClick = {
                                            selectedCarrier = match.carrier
                                            userOverrodeCarrier = true
                                            if (!userOverrodeScope) {
                                                scope = match.suggestedScope
                                            }
                                        },
                                        label = { Text(match.carrier.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Carrier Picker Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Carrier: ${selectedCarrier.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = { showCarrierPicker = !showCarrierPicker }) {
                    Text(if (showCarrierPicker) "Hide Carriers" else "Change Carrier")
                }
            }

            AnimatedVisibility(visible = showCarrierPicker) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CarrierRegistry.carriers.forEach { carrier: CarrierInfo ->
                        FilterChip(
                            selected = selectedCarrier.id == carrier.id,
                            onClick = {
                                selectedCarrier = carrier
                                userOverrodeCarrier = true
                                if (!userOverrodeScope) {
                                    scope = carrier.defaultScope
                                }
                                showCarrierPicker = false
                            },
                            label = { Text(carrier.name) },
                        )
                    }
                }
            }

            // Friendly Parcel Label
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 80) label = it },
                label = { Text("Parcel Name / Contents") },
                placeholder = { Text("e.g. Tokyo Keycaps or Desk Lamp") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parcel_label_input"),
            )

            // Scope Selector: International vs Local
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Route Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ParcelScope.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = scope == item,
                            onClick = {
                                scope = item
                                userOverrodeScope = true
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ParcelScope.entries.size,
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (item == ParcelScope.INTERNATIONAL) {
                                        Icons.Rounded.Public
                                    } else {
                                        Icons.Rounded.LocalShipping
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        ) {
                            Text(item.displayName)
                        }
                    }
                }
            }

            // Initial Status Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Current Status",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ParcelStatus.entries.forEach { item ->
                        FilterChip(
                            selected = status == item,
                            onClick = { status = item },
                            label = { Text(item.shortLabel) },
                        )
                    }
                }
            }

            // Expandable Route, Customs & ETA
            TextButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.align(Alignment.Start),
            ) {
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                )
                Spacer(Modifier.width(4.dp))
                Text(if (showAdvanced) "Hide Route & Customs Details" else "Add Origin, Destination, Customs & ETA")
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = originCity,
                            onValueChange = { if (it.length <= 60) originCity = it },
                            label = { Text("Origin City") },
                            placeholder = { Text("Tokyo") },
                            singleLine = true,
                            modifier = Modifier.weight(2f),
                        )
                        OutlinedTextField(
                            value = originCountry,
                            onValueChange = { if (it.length <= 4) originCountry = it.uppercase() },
                            label = { Text("Code") },
                            placeholder = { Text("JP") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = destinationCity,
                            onValueChange = { if (it.length <= 60) destinationCity = it },
                            label = { Text("Destination City") },
                            placeholder = { Text("Seattle, WA") },
                            singleLine = true,
                            modifier = Modifier.weight(2f),
                        )
                        OutlinedTextField(
                            value = destinationCountry,
                            onValueChange = { if (it.length <= 4) destinationCountry = it.uppercase() },
                            label = { Text("Code") },
                            placeholder = { Text("US") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = estimatedDelivery,
                            onValueChange = { if (it.length <= 40) estimatedDelivery = it },
                            label = { Text("Est. Delivery") },
                            placeholder = { Text("Dec 15") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = customsStatus,
                            onValueChange = { if (it.length <= 60) customsStatus = it },
                            label = { Text("Customs / Hub") },
                            placeholder = { Text("Cleared Customs") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 300) notes = it },
                        label = { Text("Delivery / Duty Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            val cleanCode = CarrierDetector.normalizeCode(trackingNumber)
            val isValid = cleanCode.length >= 3 && label.trim().isNotEmpty()

            Button(
                onClick = {
                    onSubmit(
                        NewParcelInput(
                            trackingNumber = cleanCode,
                            label = label.trim(),
                            carrierId = selectedCarrier.id,
                            carrierName = selectedCarrier.name,
                            scope = scope,
                            status = status,
                            originCountryCode = originCountry.trim(),
                            originCity = originCity.trim(),
                            destinationCountryCode = destinationCountry.trim(),
                            destinationCity = destinationCity.trim(),
                            serviceType = serviceType.ifBlank { selectedCarrier.defaultServiceType },
                            estimatedDeliveryText = estimatedDelivery.trim(),
                            customsStatus = customsStatus.trim(),
                            notes = notes.trim(),
                        )
                    )
                },
                enabled = isValid && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_parcel_button"),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = if (isBusy) "Saving..." else "Start Tracking Parcel",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
