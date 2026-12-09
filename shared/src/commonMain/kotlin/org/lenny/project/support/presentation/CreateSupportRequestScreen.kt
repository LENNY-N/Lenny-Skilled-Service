package org.lenny.project.support.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportRequestType
import org.lenny.project.support.presentation.components.supportBookingStatusLabel
import org.lenny.project.support.presentation.components.supportFailureMessage
import org.lenny.project.support.presentation.components.supportTypeLabel
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun CreateSupportRequestScreen(
    bookingId: String? = null,
    onBack: () -> Unit,
    onRequestCreated: (String) -> Unit,
    viewModel: CreateSupportRequestViewModel = koinViewModel(
        key = "create-support-${bookingId.orEmpty()}",
        parameters = { parametersOf(bookingId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) { is CreateSupportRequestEffect.Created -> onRequestCreated(effect.requestId) }
        }
    }
    CreateSupportRequestContent(state, viewModel::onEvent, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSupportRequestContent(
    state: CreateSupportRequestUiState,
    onEvent: (CreateSupportRequestUiEvent) -> Unit,
    onBack: () -> Unit
) {
    var bookingMenuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.support_create_title),
                onBack = onBack,
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.support_create_type_label))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SupportRequestType.entries.forEach { type ->
                        FilterChip(
                            selected = state.requestType == type,
                            onClick = { onEvent(CreateSupportRequestUiEvent.OnTypeChanged(type)) },
                            enabled = !state.isSubmitting,
                            label = { Text(supportTypeLabel(type)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tealTint, selectedLabelColor = primary,
                                containerColor = surface, labelColor = text
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.support_create_booking_label))
                val canSelect = !state.isLoadingBookings && !state.isSubmitting
                ExposedDropdownMenuBox(
                    expanded = bookingMenuExpanded && canSelect,
                    onExpandedChange = { bookingMenuExpanded = it && canSelect }
                ) {
                    val bookingText = state.selectedBooking?.let { booking ->
                        listOf(booking.title, booking.scheduledDate).filter { it.isNotBlank() }.joinToString(" • ")
                    } ?: if (state.selectedBookingId != null) stringResource(Res.string.support_booking_selected) else ""
                    OutlinedTextField(
                        value = bookingText,
                        onValueChange = {},
                        readOnly = true,
                        enabled = canSelect,
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.support_booking_none), color = secondaryText) },
                        trailingIcon = {
                            if (state.isLoadingBookings) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = primary, strokeWidth = 2.dp)
                            } else {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = bookingMenuExpanded && canSelect)
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 12.sp, color = text),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primary, unfocusedBorderColor = border,
                            focusedContainerColor = softSurface, unfocusedContainerColor = softSurface,
                            disabledContainerColor = softSurface,
                            focusedTextColor = text, unfocusedTextColor = text
                        ),
                        modifier = Modifier.fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = canSelect)
                    )
                    ExposedDropdownMenu(
                        expanded = bookingMenuExpanded && canSelect,
                        onDismissRequest = { bookingMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 250.dp),
                        containerColor = surface
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.support_booking_none), fontSize = 12.sp) },
                            onClick = {
                                onEvent(CreateSupportRequestUiEvent.OnBookingSelected(null))
                                bookingMenuExpanded = false
                            }
                        )
                        state.availableBookings.forEach { booking ->
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = booking.title,
                                            fontSize = 12.sp,
                                            color = if (booking.bookingId == state.selectedBookingId) primary else text,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis
                                        )
                                        if (booking.scheduledDate.isNotBlank()) {
                                            Text(booking.scheduledDate, fontSize = 12.sp, color = secondaryText)
                                        }
                                        Text(
                                            stringResource(Res.string.support_booking_status, supportBookingStatusLabel(booking.status)),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (booking.status.trim().uppercase() in setOf("CANCELLED", "CANCELED")) errorRed else secondaryText
                                        )
                                    }
                                },
                                onClick = {
                                    onEvent(CreateSupportRequestUiEvent.OnBookingSelected(booking.bookingId))
                                    bookingMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                if (state.bookingsFailure != null) {
                    Text(supportFailureMessage(state.bookingsFailure), color = errorRed, fontSize = 12.sp)
                    TextButton(
                        onClick = { onEvent(CreateSupportRequestUiEvent.OnRetryBookings) },
                        enabled = !state.isSubmitting
                    ) { Text(stringResource(Res.string.support_retry)) }
                } else if (!state.isLoadingBookings && state.availableBookings.isEmpty()) {
                    Text(stringResource(Res.string.support_create_booking_empty), color = secondaryText, fontSize = 12.sp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(stringResource(Res.string.support_create_description_label))
                OutlinedTextField(
                    value = state.description,
                    onValueChange = { onEvent(CreateSupportRequestUiEvent.OnDescriptionChanged(it)) },
                    enabled = !state.isSubmitting,
                    placeholder = { Text(stringResource(Res.string.support_create_description_placeholder), color = secondaryText) },
                    minLines = 5,
                    maxLines = 10,
                    isError = state.descriptionRequired,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary, unfocusedBorderColor = border,
                        focusedContainerColor = surface, unfocusedContainerColor = surface
                    ),
                    supportingText = {
                        Text(
                            stringResource(Res.string.support_description_count, state.description.length, MAX_SUPPORT_DESCRIPTION_LENGTH),
                            color = secondaryText, fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.descriptionRequired) {
                    Text(stringResource(Res.string.support_validation_description), color = errorRed, fontSize = 12.sp)
                }
            }
            if (state.submitFailure != null) {
                Text(
                    text = if (state.submitFailure == SupportFailure.NOT_FOUND) {
                        stringResource(Res.string.support_submit_unavailable)
                    } else supportFailureMessage(state.submitFailure),
                    color = errorRed, fontSize = 13.sp
                )
            }
            Button(
                onClick = { onEvent(CreateSupportRequestUiEvent.OnSubmit) },
                enabled = !state.isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(if (state.isSubmitting) Res.string.support_submitting else Res.string.support_submit_button))
            }
        }
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = text)
}
