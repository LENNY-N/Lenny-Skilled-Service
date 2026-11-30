package org.lenny.project.home.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.isGoogleMapsLink
import org.lenny.project.jobs.domain.model.MAX_SERVICE_ADDRESS_LENGTH

@Composable
internal fun ServiceLocationField(
    address: String,
    mapsLink: String,
    openFailed: Boolean,
    onAddressChange: (String) -> Unit,
    onMapsLinkChange: (String) -> Unit,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val invalidLink = mapsLink.isNotBlank() && !isGoogleMapsLink(mapsLink)
    val addressTooLong = address.trim().length > MAX_SERVICE_ADDRESS_LENGTH
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            value = address,
            onValueChange = onAddressChange,
            label = { Text(stringResource(Res.string.location_manual_address)) },
            placeholder = { Text(stringResource(Res.string.location_address_hint)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            isError = addressTooLong,
            supportingText = { if (addressTooLong) Text(stringResource(Res.string.location_address_too_long)) }
        )
        OutlinedButton(onClick = onOpenMaps, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.location_open_maps))
        }
        Text(stringResource(Res.string.location_copy_link_hint), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = mapsLink,
            onValueChange = onMapsLinkChange,
            label = { Text(stringResource(Res.string.location_maps_link)) },
            placeholder = { Text(stringResource(Res.string.location_maps_link_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = invalidLink,
            supportingText = { if (invalidLink) Text(stringResource(Res.string.location_invalid_link)) }
        )
        if (mapsLink.isNotBlank()) TextButton(onClick = { onMapsLinkChange("") }) {
            Text(stringResource(Res.string.location_remove_link))
        }
        if (openFailed) Text(stringResource(Res.string.location_open_failed), color = MaterialTheme.colorScheme.error)
        Text(stringResource(Res.string.location_privacy), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
