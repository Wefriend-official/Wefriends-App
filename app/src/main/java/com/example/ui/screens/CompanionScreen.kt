package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CompanionBooking
import com.example.model.CompanionListing
import com.example.model.WeFriendUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.WeFriendBadge
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendHeroCard
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.components.WeFriendTextField
import com.example.ui.theme.LocalWeFriendColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionScreen(
    state: WeFriendUiState,
    onRequestBooking: (listing: CompanionListing, date: String, startTime: String) -> Boolean,
    onCompleteBooking: (String) -> Unit,
    onRateBooking: (CompanionBooking, Int) -> Unit,
    onCreateListing: (String) -> Unit
) {
    val palette = LocalWeFriendColors.current
    var priceInput by remember { mutableStateOf("") }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var bookingTarget by remember { mutableStateOf<CompanionListing?>(null) }
    var ratingBooking by remember { mutableStateOf<CompanionBooking?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            WeFriendHeroCard(
                eyebrow = "18+ · Voluntary · Non-sexual",
                title = "Rent a companion ♡",
                subtitle = "Book a full-day companionship plan (10 AM–6 PM). Respect consent and boundaries.",
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Booking hours",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Text(
                    text = "Available bookings: 10:00 AM – 6:00 PM only",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Platform fee: 20%",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Text(
                    text = "Example: ₹1,000 booking → ₹200 platform fee → ₹800 companion payout before applicable taxes/fees.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendSecondaryButton(
                    text = "Safety & terms",
                    onClick = { showSafetyDialog = true },
                    small = true,
                    modifier = Modifier.testTag("companion_safety_button")
                )
            }
        }

        if (state.companions.isEmpty()) {
            item {
                WeFriendEmptyState(
                    message = "No active companion listings yet. Publish a listing below or wait for nearby adult members.",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        } else {
            items(state.companions, key = { it.uid }) { listing ->
                val isOwnListing = listing.uid == state.currentUserId
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.line, RoundedCornerShape(20.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(palette.igGradient))
                            .padding(2.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(palette.surface2)
                                .border(2.dp, palette.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = listing.emoji, fontSize = 25.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${listing.name}, ${listing.age}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                        Text(
                            text = "₹${listing.pricePerDay}/day · 10 AM–6 PM",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                        Text(
                            text = "★ ${listing.rating} (${listing.reviews} ratings) · ${listing.interest}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mint
                        )
                        Text(
                            text = "Ranked by verified booking ratings",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    if (isOwnListing) {
                        WeFriendBadge(text = "Your listing")
                    } else {
                        WeFriendPrimaryButton(
                            text = "Request",
                            onClick = { bookingTarget = listing },
                            small = true,
                            modifier = Modifier.testTag("request_companion_${listing.uid}")
                        )
                    }
                }
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "My bookings",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (state.companionBookings.isEmpty()) {
                    WeFriendEmptyState(message = "No bookings yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.companionBookings.forEach { booking ->
                            val isRenter = booking.renterUid == state.currentUserId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.surface2)
                                    .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "${booking.name} · ₹${booking.pricePerDay}/day",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text
                                    )
                                    Text(
                                        text = "${booking.date} · ${booking.startTime}–6:00 PM · ${if (booking.completed) "Completed" else "Requested"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                                when {
                                    !booking.completed -> {
                                        WeFriendSecondaryButton(
                                            text = "Mark complete",
                                            onClick = { onCompleteBooking(booking.docId) },
                                            small = true,
                                            modifier = Modifier.testTag("complete_booking_${booking.docId}")
                                        )
                                    }
                                    booking.rated -> {
                                        WeFriendBadge(text = "Rated")
                                    }
                                    isRenter -> {
                                        WeFriendPrimaryButton(
                                            text = "Rate",
                                            onClick = { ratingBooking = booking },
                                            small = true,
                                            modifier = Modifier.testTag("rate_booking_${booking.docId}")
                                        )
                                    }
                                    else -> {
                                        WeFriendBadge(text = "Completed")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Offer companionship",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Only adult (18+) profiles can publish opt-in listings. Set your per-day rate for the 10 AM to 6 PM booking window. Ratings are accepted only from completed bookings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it.filter { ch -> ch.isDigit() } },
                    label = "Your full-day price (₹)",
                    placeholder = "e.g. 700",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("companion_price_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeFriendPrimaryButton(
                    text = "Publish listing",
                    onClick = { onCreateListing(priceInput) },
                    modifier = Modifier.testTag("create_companion_listing_button")
                )
            }
        }
    }

    if (showSafetyDialog) {
        ConfirmActionDialog(
            title = "Safety & terms",
            message = "18+ voluntary, non-sexual companionship only. Bookings are strictly between 10:00 AM and 6:00 PM in public venues. Respect consent, personal boundaries, and safety rules at all times.",
            confirmText = "Understood",
            dismissText = "Close",
            onConfirm = { showSafetyDialog = false },
            onDismiss = { showSafetyDialog = false }
        )
    }

    bookingTarget?.let { target ->
        var selectedDate by remember { mutableStateOf("") }
        var selectedTime by remember { mutableStateOf("10:00") }
        var showDateModal by remember { mutableStateOf(false) }
        var showTimeModal by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { bookingTarget = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Book ${target.name} · ₹${target.pricePerDay}/day") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a date and start time between 10:00 and 18:00.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    WeFriendSecondaryButton(
                        text = if (selectedDate.isBlank()) "Pick booking date" else "Date: $selectedDate",
                        onClick = { showDateModal = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    WeFriendSecondaryButton(
                        text = "Start time: $selectedTime",
                        onClick = { showTimeModal = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Request booking",
                    onClick = {
                        if (onRequestBooking(target, selectedDate, selectedTime)) {
                            bookingTarget = null
                        }
                    },
                    small = true
                )
            },
            dismissButton = {
                TextButton(onClick = { bookingTarget = null }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )

        if (showDateModal) {
            val todayMillis = remember {
                Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            val datePickerState = rememberDatePickerState(
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayMillis
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDateModal = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("UTC")
                                }
                                selectedDate = sdf.format(Date(millis))
                            }
                            showDateModal = false
                        }
                    ) { Text("Select", color = palette.mint) }
                },
                dismissButton = {
                    TextButton(onClick = { showDateModal = false }) { Text("Cancel", color = palette.muted) }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showTimeModal) {
            val timePickerState = rememberTimePickerState(initialHour = 10, initialMinute = 0, is24Hour = true)
            AlertDialog(
                onDismissRequest = { showTimeModal = false },
                containerColor = palette.surface,
                title = { Text("Start time (10:00–18:00)", color = palette.text) },
                text = { TimePicker(state = timePickerState) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            selectedTime = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
                            showTimeModal = false
                        }
                    ) { Text("Select", color = palette.mint) }
                },
                dismissButton = {
                    TextButton(onClick = { showTimeModal = false }) { Text("Cancel", color = palette.muted) }
                }
            )
        }
    }

    ratingBooking?.let { booking ->
        var chosenRating by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { ratingBooking = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            title = { Text("Rate completed booking") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Select a rating from 1 to 5 stars.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.Center) {
                        for (star in 1..5) {
                            IconButton(onClick = { chosenRating = star }) {
                                Icon(
                                    imageVector = if (star <= chosenRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = if (star <= chosenRating) palette.mint else palette.muted
                                )
                            }
                        }
                    }
                    Text(
                        text = "$chosenRating / 5",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.mint
                    )
                }
            },
            confirmButton = {
                WeFriendPrimaryButton(
                    text = "Submit",
                    onClick = {
                        onRateBooking(booking, chosenRating)
                        ratingBooking = null
                    },
                    small = true
                )
            },
            dismissButton = {
                TextButton(onClick = { ratingBooking = null }) {
                    Text("Cancel", color = palette.muted)
                }
            }
        )
    }
}
