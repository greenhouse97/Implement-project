package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.SafeExchangeZoneType

@Composable
fun MeetupSpotSearchBar(
    searchQuery: String,
    isSearching: Boolean,
    searchStatusMessage: String?,
    onQueryChange: (String) -> Unit,
    onSearch: (String, SafeExchangeZoneType) -> Unit,
    onOpenCustomSpotDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.directions_search_hint),
                        maxLines = 1
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (isSearching) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(18.dp)
                        )
                    } else if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("directions_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (searchQuery.trim().length >= 2) {
                            onSearch(searchQuery.trim(), SafeExchangeZoneType.POLICE_SAFE_ZONE)
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("directions_place_search_input")
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = {
                        if (searchQuery.trim().length >= 2) {
                            onSearch(searchQuery.trim(), SafeExchangeZoneType.POLICE_SAFE_ZONE)
                        }
                    },
                    enabled = !isSearching && searchQuery.trim().length >= 2,
                    modifier = Modifier.testTag("directions_place_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.directions_search_button_cd),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { onSearch("police station safe exchange", SafeExchangeZoneType.POLICE_SAFE_ZONE) },
                label = { Text("Police") },
                leadingIcon = {
                    Icon(Icons.Rounded.LocalPolice, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directions_quick_police")
            )
            AssistChip(
                onClick = { onSearch("bank credit union", SafeExchangeZoneType.BANK_BRANCH) },
                label = { Text("Bank") },
                leadingIcon = {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directions_quick_bank")
            )
            AssistChip(
                onClick = { onSearch("DMV title office", SafeExchangeZoneType.DMV_OFFICE) },
                label = { Text("DMV") },
                leadingIcon = {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directions_quick_dmv")
            )
            AssistChip(
                onClick = onOpenCustomSpotDialog,
                label = { Text(stringResource(R.string.directions_custom_spot_cta)) },
                leadingIcon = {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directions_custom_spot_button")
            )
        }

        if (!searchStatusMessage.isNullOrBlank()) {
            Text(
                text = searchStatusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("directions_search_status_text")
            )
        }
    }
}

@Composable
fun CustomMeetupSpotDialog(
    initialCity: String,
    isResolving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (spotName: String, address: String) -> Unit
) {
    var spotName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp)
                .testTag("custom_spot_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.directions_custom_spot_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedTextField(
                    value = spotName,
                    onValueChange = {
                        spotName = it
                        errorText = null
                    },
                    label = { Text("Spot Name") },
                    placeholder = { Text("e.g., Central Police Lobby", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_spot_name_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        errorText = null
                    },
                    label = { Text("Street Address or Intersection") },
                    placeholder = { Text("e.g., 123 Main St, $initialCity", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_spot_address_input")
                )
                Text(
                    text = stringResource(R.string.directions_custom_spot_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("custom_spot_error_text")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_spot_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = !isResolving,
                        onClick = {
                            val cleanName = spotName.trim()
                            val cleanAddr = address.trim()
                            when {
                                cleanName.length < 2 -> errorText = "Enter a short name for this meetup spot."
                                cleanAddr.length < 4 -> errorText = "Enter a street address or intersection."
                                else -> onConfirm(cleanName, cleanAddr)
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_spot_confirm_button")
                    ) {
                        if (isResolving) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Use Spot")
                    }
                }
            }
        }
    }
}
