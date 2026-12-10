package org.lenny.project.setup.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.home_cancel
import lenny.shared.generated.resources.home_confirm
import lenny.shared.generated.resources.home_month_april
import lenny.shared.generated.resources.home_month_august
import lenny.shared.generated.resources.home_month_december
import lenny.shared.generated.resources.home_month_february
import lenny.shared.generated.resources.home_month_january
import lenny.shared.generated.resources.home_month_july
import lenny.shared.generated.resources.home_month_june
import lenny.shared.generated.resources.home_month_march
import lenny.shared.generated.resources.home_month_may
import lenny.shared.generated.resources.home_month_november
import lenny.shared.generated.resources.home_month_october
import lenny.shared.generated.resources.home_month_september
import lenny.shared.generated.resources.home_weekday_fri
import lenny.shared.generated.resources.home_weekday_mon
import lenny.shared.generated.resources.home_weekday_sat
import lenny.shared.generated.resources.home_weekday_sun
import lenny.shared.generated.resources.home_weekday_thu
import lenny.shared.generated.resources.home_weekday_tue
import lenny.shared.generated.resources.home_weekday_wed
import lenny.shared.generated.resources.setup_date_of_birth
import lenny.shared.generated.resources.setup_select_date_of_birth
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.presentation.addisDate
import org.lenny.project.jobs.presentation.validServiceDate
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.theme.text_black

/**
 * Validates that [dateOfBirth] (`YYYY-MM-DD`) represents an age of at least 18 years
 * as of [todayDate] (`YYYY-MM-DD`).
 */
internal fun isAtLeast18YearsOld(
    dateOfBirth: String,
    todayDate: String = addisDate()
): Boolean {
    if (!validServiceDate(dateOfBirth) || !validServiceDate(todayDate)) return false
    val dobParts = dateOfBirth.split("-").mapNotNull { it.toIntOrNull() }
    val todayParts = todayDate.split("-").mapNotNull { it.toIntOrNull() }
    if (dobParts.size != 3 || todayParts.size != 3) return false

    val (birthYear, birthMonth, birthDay) = dobParts
    val (todayYear, todayMonth, todayDay) = todayParts
    if (dateOfBirth > todayDate) return false

    val hadBirthdayThisYear =
        todayMonth > birthMonth || (todayMonth == birthMonth && todayDay >= birthDay)
    val age = todayYear - birthYear - if (hadBirthdayThisYear) 0 else 1
    return age >= 18
}

@Composable
fun DateOfBirthField(
    value: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRequired: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        DobCalendarDialog(
            initialDate = value,
            onDateSelected = { selected ->
                onDateSelected(selected)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.setup_date_of_birth),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
            if (isRequired) {
                Text(
                    text = "*",
                    fontSize = 12.sp,
                    color = errorRed
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                enabled = enabled,
                readOnly = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().height(55.dp),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = border,
                    focusedContainerColor = surface,
                    unfocusedContainerColor = surface,
                    disabledContainerColor = surface,
                    disabledBorderColor = border,
                    disabledTextColor = text
                ),
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.calendar_icon),
                        contentDescription = null,
                        tint = text_black,
                        modifier = Modifier.size(18.dp)
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(Res.string.setup_select_date_of_birth),
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                },
                textStyle = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    fontSize = 12.sp,
                    color = text
                )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(enabled = enabled) { showPicker = true }
            )
        }
    }
}

@Composable
private fun DobCalendarDialog(
    initialDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val todayFormatted = remember { addisDate() }
    val todayParts = remember(todayFormatted) { todayFormatted.split("-").map(String::toInt) }
    val (todayYear, todayMonth, todayDay) = todayParts

    val initialParts = remember(initialDate, todayParts) {
        initialDate.takeIf { validServiceDate(it) }?.split("-")?.map(String::toInt)
    }

    var currentYear by remember { mutableStateOf(initialParts?.get(0) ?: (todayYear - 18)) }
    var currentMonth by remember { mutableStateOf(initialParts?.get(1) ?: todayMonth) }
    var selectedDay by remember { mutableStateOf(initialParts?.get(2)) }
    var showYearMenu by remember { mutableStateOf(false) }

    val monthNames = listOf(
        stringResource(Res.string.home_month_january),
        stringResource(Res.string.home_month_february),
        stringResource(Res.string.home_month_march),
        stringResource(Res.string.home_month_april),
        stringResource(Res.string.home_month_may),
        stringResource(Res.string.home_month_june),
        stringResource(Res.string.home_month_july),
        stringResource(Res.string.home_month_august),
        stringResource(Res.string.home_month_september),
        stringResource(Res.string.home_month_october),
        stringResource(Res.string.home_month_november),
        stringResource(Res.string.home_month_december)
    )

    val daysInMonth = remember(currentYear, currentMonth) {
        dobDaysInMonth(currentYear, currentMonth)
    }
    val firstDayOffset = remember(currentYear, currentMonth) {
        dobFirstDayOfWeek(currentYear, currentMonth)
    }
    val yearOptions = remember(todayYear) { (todayYear downTo 1920).toList() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.setup_date_of_birth),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = text
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentMonth == 1) {
                                if (currentYear > 1920) {
                                    currentMonth = 12
                                    currentYear -= 1
                                }
                            } else {
                                currentMonth -= 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("‹", fontSize = 22.sp, color = text, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = monthNames.getOrElse(currentMonth - 1) { "" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showYearMenu = true },
                                color = softSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, border)
                            ) {
                                Text(
                                    text = "$currentYear ▾",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showYearMenu,
                                onDismissRequest = { showYearMenu = false },
                                modifier = Modifier
                                    .heightIn(max = 240.dp)
                                    .background(surface)
                            ) {
                                yearOptions.forEach { year ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "$year",
                                                color = if (year == currentYear) primary else text,
                                                fontWeight = if (year == currentYear) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            currentYear = year
                                            selectedDay = null
                                            showYearMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val canGoNext = currentYear < todayYear || (currentYear == todayYear && currentMonth < todayMonth)
                    IconButton(
                        onClick = {
                            if (currentMonth == 12) {
                                if (currentYear < todayYear) {
                                    currentMonth = 1
                                    currentYear += 1
                                }
                            } else {
                                currentMonth += 1
                            }
                            selectedDay = null
                        },
                        enabled = canGoNext,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text(
                            "›",
                            fontSize = 22.sp,
                            color = if (canGoNext) text else secondaryText.copy(alpha = 0.35f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val weekdays = listOf(
                        stringResource(Res.string.home_weekday_sun),
                        stringResource(Res.string.home_weekday_mon),
                        stringResource(Res.string.home_weekday_tue),
                        stringResource(Res.string.home_weekday_wed),
                        stringResource(Res.string.home_weekday_thu),
                        stringResource(Res.string.home_weekday_fri),
                        stringResource(Res.string.home_weekday_sat)
                    )
                    weekdays.forEach { day ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = secondaryText
                            )
                        }
                    }
                }

                val totalCells = firstDayOffset + daysInMonth
                val totalRows = (totalCells + 6) / 7

                for (row in 0 until totalRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - firstDayOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val isFuture = currentYear > todayYear ||
                                    (currentYear == todayYear && currentMonth > todayMonth) ||
                                    (currentYear == todayYear && currentMonth == todayMonth && dayNumber > todayDay)
                                val isSelected = selectedDay == dayNumber
                                val isToday = currentYear == todayYear && currentMonth == todayMonth && dayNumber == todayDay

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> primary
                                                isToday -> tealTint
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable(enabled = !isFuture) {
                                            selectedDay = dayNumber
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNumber",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> Color.White
                                            isFuture -> secondaryText.copy(alpha = 0.35f)
                                            isToday -> primary
                                            else -> text
                                        }
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedDay != null,
                onClick = {
                    val day = selectedDay ?: return@TextButton
                    val mm = if (currentMonth < 10) "0$currentMonth" else "$currentMonth"
                    val dd = if (day < 10) "0$day" else "$day"
                    onDateSelected("$currentYear-$mm-$dd")
                }
            ) {
                Text(
                    stringResource(Res.string.home_confirm),
                    color = if (selectedDay != null) primary else secondaryText.copy(alpha = 0.45f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.home_cancel), color = secondaryText)
            }
        },
        containerColor = surface,
        shape = RoundedCornerShape(16.dp)
    )
}

private fun dobDaysInMonth(year: Int, month: Int): Int {
    return when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 30
    }
}

private fun dobFirstDayOfWeek(year: Int, month: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[month - 1] + 1) % 7
}
