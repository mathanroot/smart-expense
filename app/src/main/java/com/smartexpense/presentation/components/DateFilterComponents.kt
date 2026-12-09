package com.smartexpense.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.core.utils.DateFilter
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.data.model.DailySpending
import com.smartexpense.ui.theme.BrandPrimary
import com.smartexpense.ui.theme.DarkSurface
import com.smartexpense.ui.theme.DarkSurfaceCard
import com.smartexpense.ui.theme.DarkSurfaceVariant
import java.util.Calendar

private val MONTH_SHORT_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr",
    "May", "Jun", "Jul", "Aug",
    "Sep", "Oct", "Nov", "Dec"
)

@Composable
fun DateFilterBar(
    currentFilter: DateFilter,
    onFilterChanged: (DateFilter) -> Unit,
    modifier: Modifier = Modifier,
    includeAllTime: Boolean = true
) {
    var showMonthPicker by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }
    var showSingleDatePicker by remember { mutableStateOf(false) }

    val currentMonthFilter = remember { DateFilter.currentMonth() }
    val isThisMonthSelected = currentFilter is DateFilter.MonthYear &&
        currentFilter.year == currentMonthFilter.year &&
        currentFilter.monthZeroBased == currentMonthFilter.monthZeroBased

    if (showMonthPicker) {
        val initial = (currentFilter as? DateFilter.MonthYear) ?: currentMonthFilter
        MonthYearPickerDialog(
            initialYear = initial.year,
            initialMonth = initial.monthZeroBased,
            onDismiss = { showMonthPicker = false },
            onSelect = { year, month ->
                onFilterChanged(DateFilter.MonthYear(year, month))
                showMonthPicker = false
            }
        )
    }

    if (showRangePicker) {
        CustomDateRangePickerDialog(
            onDismiss = { showRangePicker = false },
            onRangeSelected = { startMillis, endMillis ->
                onFilterChanged(DateFilter.DateRange(startMillis, endMillis))
                showRangePicker = false
            }
        )
    }

    if (showSingleDatePicker) {
        SingleDatePickerDialog(
            onDismiss = { showSingleDatePicker = false },
            onDateSelected = { dateMillis ->
                onFilterChanged(DateFilter.SingleDate(dateMillis))
                showSingleDatePicker = false
            }
        )
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAllTime) {
            item {
                FilterChip(
                    selected = currentFilter is DateFilter.AllTime,
                    onClick = { onFilterChanged(DateFilter.AllTime) },
                    label = { Text("All Time") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPrimary,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        item {
            FilterChip(
                selected = isThisMonthSelected,
                onClick = { onFilterChanged(DateFilter.currentMonth()) },
                label = { Text("This Month") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.Black
                )
            )
        }

        item {
            val isOtherMonth = currentFilter is DateFilter.MonthYear && !isThisMonthSelected
            FilterChip(
                selected = isOtherMonth,
                onClick = { showMonthPicker = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        if (isOtherMonth) currentFilter.shortLabel() else "Month / Year"
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.Black,
                    selectedLeadingIconColor = Color.Black
                )
            )
        }

        item {
            val isRange = currentFilter is DateFilter.DateRange
            FilterChip(
                selected = isRange,
                onClick = { showRangePicker = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        if (isRange) currentFilter.shortLabel() else "Date Range"
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.Black,
                    selectedLeadingIconColor = Color.Black
                )
            )
        }

        item {
            val isSingle = currentFilter is DateFilter.SingleDate
            FilterChip(
                selected = isSingle,
                onClick = { showSingleDatePicker = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        if (isSingle) currentFilter.shortLabel() else "Specific Date"
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.Black,
                    selectedLeadingIconColor = Color.Black
                )
            )
        }
    }
}

@Composable
fun MonthYearPickerDialog(
    initialYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    initialMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    onDismiss: () -> Unit,
    onSelect: (year: Int, monthZeroBased: Int) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Month & Year",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Year selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYear -= 1 }) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Year",
                            tint = BrandPrimary
                        )
                    }

                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(onClick = { selectedYear += 1 }) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Year",
                            tint = BrandPrimary
                        )
                    }
                }

                // 3 rows x 4 columns of months
                for (rowIdx in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIdx in 0 until 4) {
                            val monthIdx = rowIdx * 4 + colIdx
                            val isSelected = selectedYear == initialYear && monthIdx == initialMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) BrandPrimary else DarkSurfaceVariant)
                                    .clickable { onSelect(selectedYear, monthIdx) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = MONTH_SHORT_NAMES[monthIdx],
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.Black else Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        },
        containerColor = DarkSurface
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateRangePickerDialog(
    onDismiss: () -> Unit,
    onRangeSelected: (startMillis: Long, endMillis: Long) -> Unit
) {
    val state = rememberDateRangePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val startUtc = state.selectedStartDateMillis
                    if (startUtc != null) {
                        val endUtc = state.selectedEndDateMillis ?: startUtc
                        val localStart = DateTimeUtils.utcPickerMillisToLocalDay(startUtc, endOfDay = false)
                        val localEnd = DateTimeUtils.utcPickerMillisToLocalDay(endUtc, endOfDay = true)
                        onRangeSelected(localStart, localEnd)
                    }
                },
                enabled = state.selectedStartDateMillis != null,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                Text("Apply", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = DarkSurface)
    ) {
        DateRangePicker(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp),
            title = {
                Text(
                    text = "Select Date Range (e.g. 1–10)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp)
                )
            },
            headline = {
                val startStr = state.selectedStartDateMillis?.let {
                    DateTimeUtils.formatDate(DateTimeUtils.utcPickerMillisToLocalDay(it), "dd MMM")
                } ?: "Start"
                val endStr = state.selectedEndDateMillis?.let {
                    DateTimeUtils.formatDate(DateTimeUtils.utcPickerMillisToLocalDay(it), "dd MMM")
                } ?: "End"
                Text(
                    text = "$startStr – $endStr",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            },
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = DarkSurface,
                titleContentColor = Color.White,
                headlineContentColor = BrandPrimary,
                weekdayContentColor = Color(0xFFA0AAA4),
                dayContentColor = Color.White,
                selectedDayContainerColor = BrandPrimary,
                selectedDayContentColor = Color.Black,
                dayInSelectionRangeContainerColor = Color(0x3320C77A),
                dayInSelectionRangeContentColor = Color.White,
                todayDateBorderColor = BrandPrimary,
                todayContentColor = BrandPrimary
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleDatePickerDialog(
    onDismiss: () -> Unit,
    onDateSelected: (dateMillis: Long) -> Unit
) {
    val state = rememberDatePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val selectedUtc = state.selectedDateMillis
                    if (selectedUtc != null) {
                        val localStart = DateTimeUtils.utcPickerMillisToLocalDay(selectedUtc, endOfDay = false)
                        onDateSelected(localStart)
                    }
                },
                enabled = state.selectedDateMillis != null,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                Text("Apply", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = DarkSurface)
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = DarkSurface,
                titleContentColor = Color.White,
                headlineContentColor = BrandPrimary,
                weekdayContentColor = Color(0xFFA0AAA4),
                dayContentColor = Color.White,
                selectedDayContainerColor = BrandPrimary,
                selectedDayContentColor = Color.Black,
                todayDateBorderColor = BrandPrimary,
                todayContentColor = BrandPrimary
            )
        )
    }
}

@Composable
fun DateWiseBreakdownCard(
    dailyData: List<DailySpending>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val nonZeroDays = dailyData.filter { it.amount > 0.0 }.sortedByDescending { it.timestamp }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Date-wise Spend Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "${nonZeroDays.size} active days",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (nonZeroDays.isEmpty()) {
                Text(
                    text = "No spends recorded in this date filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                nonZeroDays.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = DateTimeUtils.formatDate(item.timestamp, "dd MMM yyyy"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Text(
                                text = DateTimeUtils.formatDate(item.timestamp, "EEEE"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            text = CurrencyFormatter.format(item.amount, currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandPrimary
                        )
                    }
                    if (index < nonZeroDays.lastIndex) {
                        HorizontalDivider(color = Color(0xFF2D3831), thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}
