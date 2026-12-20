package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.ConsultationType
import com.example.model.FirmConstants
import com.example.model.MeetingMode
import com.example.ui.components.ConsultationStatusPill
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingBox
import com.example.ui.components.upcomingDaysIso
import com.example.ui.state.UiState

@Composable
fun ConsultationsScreen(
    consultationsState: UiState<List<Consultation>>,
    isSubmitting: Boolean,
    defaultClientName: String,
    onBookConsultation: (Consultation, () -> Unit) -> Unit,
    onUpdateStatus: (String, ConsultationStatus) -> Unit,
    onDeleteConsultation: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val count = (consultationsState as? UiState.Success)?.data?.size ?: 0

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("حجز استشارة", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("tab_book_consultation")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("مواعيدي ($count)", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("tab_my_consultations")
            )
        }

        if (selectedTab == 0) {
            ConsultationBookingForm(
                defaultClientName = defaultClientName,
                isSubmitting = isSubmitting,
                onSubmit = { booking ->
                    onBookConsultation(booking) { selectedTab = 1 }
                }
            )
        } else {
            MyConsultationsList(
                state = consultationsState,
                onBookNewClick = { selectedTab = 0 },
                onUpdateStatus = onUpdateStatus,
                onDelete = onDeleteConsultation
            )
        }
    }
}

@Composable
private fun ConsultationBookingForm(
    defaultClientName: String,
    isSubmitting: Boolean,
    onSubmit: (Consultation) -> Unit
) {
    val quickDays = remember { upcomingDaysIso(10) }
    val lawyerOptions = remember {
        listOf("أي مستشار متاح") + FirmConstants.LAWYERS.map { it.name }
    }

    var consultationType by remember { mutableStateOf(ConsultationType.COMMERCIAL) }
    var lawyerName by remember { mutableStateOf(lawyerOptions.first()) }
    var meetingMode by remember { mutableStateOf(MeetingMode.IN_OFFICE) }
    var appointmentDate by remember { mutableStateOf(quickDays.first().first) }
    var appointmentTime by remember { mutableStateOf(FirmConstants.TIME_SLOTS[1]) }
    var clientName by remember { mutableStateOf(defaultClientName) }
    var clientPhone by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.EventAvailable,
                        contentDescription = "حجز استشارة",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "احجز موعد استشارتك القانونية",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "اختر نوع الاستشارة واليوم والوقت المناسب مع مستشاري مؤسسة النصر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. نوع الاستشارة المطلوبة", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ConsultationType.entries) { type ->
                        FilterChip(
                            selected = consultationType == type,
                            onClick = { consultationType = type },
                            label = { Text(type.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. طريقة الاستشارة والمستشار", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MeetingMode.entries.forEach { mode ->
                        val selected = meetingMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clickable { meetingMode = mode }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                val icon = when (mode) {
                                    MeetingMode.IN_OFFICE -> Icons.Outlined.WorkOutline
                                    MeetingMode.PHONE -> Icons.Outlined.Phone
                                    MeetingMode.VIDEO -> Icons.Outlined.Videocam
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.labelAr,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mode.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                DropdownSelectorField(
                    label = "المستشار القانوني المفضل",
                    options = lawyerOptions,
                    selectedOption = lawyerName,
                    optionLabel = { it },
                    onOptionSelected = { lawyerName = it }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. اختيار اليوم والوقت المناسب", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickDays) { (iso, label) ->
                        val selected = appointmentDate == iso
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .width(76.dp)
                                .height(64.dp)
                                .clickable { appointmentDate = iso }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                DatePickerField(
                    label = "أو اختر تاريخاً محدداً من التقويم",
                    selectedDate = appointmentDate,
                    onDateSelected = { appointmentDate = it }
                )

                Text("الأوقات المتاحة:", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FirmConstants.TIME_SLOTS.chunked(4).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                val selected = appointmentTime == slot
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { appointmentTime = slot }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = slot,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onSecondary
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("4. بيانات الموكل وموضوع الاستشارة", style = MaterialTheme.typography.titleSmall)

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { if (it.length <= 100) clientName = it },
                    label = { Text("الاسم الكامل *") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consultation_name_input")
                )

                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { if (it.length <= 30) clientPhone = it },
                    label = { Text("رقم الهاتف / واتساب *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consultation_phone_input")
                )

                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 1000) topic = it },
                    label = { Text("نبذة عن موضوع الاستشارة *") },
                    minLines = 3,
                    maxLines = 5,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consultation_topic_input")
                )

                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        val err = when {
                            clientName.trim().length < 2 -> "يرجى إدخال الاسم الكامل"
                            clientPhone.trim().length < 5 -> "يرجى إدخال رقم هاتف صحيح"
                            topic.trim().length < 3 -> "يرجى كتابة نبذة مختصرة عن الاستشارة"
                            else -> null
                        }
                        if (err != null) {
                            error = err
                            return@Button
                        }
                        error = null
                        onSubmit(
                            Consultation(
                                clientName = clientName.trim(),
                                clientPhone = clientPhone.trim(),
                                consultationType = consultationType.name,
                                lawyerName = lawyerName,
                                appointmentDate = appointmentDate,
                                appointmentTime = appointmentTime,
                                meetingMode = meetingMode.name,
                                topic = topic.trim(),
                                status = ConsultationStatus.PENDING.name
                            )
                        )
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_consultation_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تأكيد حجز الاستشارة", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MyConsultationsList(
    state: UiState<List<Consultation>>,
    onBookNewClick: () -> Unit,
    onUpdateStatus: (String, ConsultationStatus) -> Unit,
    onDelete: (String) -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> ErrorStateCard(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyBanner(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "لا توجد مواعيد محجوزة",
                    subtitle = "يمكنك حجز استشارة قانونية وتحديد اليوم والوقت المناسب لك.",
                    actionLabel = "حجز استشارة الآن",
                    onAction = onBookNewClick
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { item ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.parsedType.labelAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    ConsultationStatusPill(item.parsedStatus)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${item.appointmentDate} • ${item.appointmentTime} • ${item.parsedMode.labelAr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = "الموكل",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${item.clientName} (${item.clientPhone})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!item.lawyerName.isNullOrBlank()) {
                                    Text(
                                        text = "المستشار: ${item.lawyerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.topic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.parsedStatus == ConsultationStatus.PENDING) {
                                        TextButton(
                                            onClick = { onUpdateStatus(item.id, ConsultationStatus.CONFIRMED) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("تأكيد")
                                        }
                                    }
                                    if (item.parsedStatus == ConsultationStatus.PENDING ||
                                        item.parsedStatus == ConsultationStatus.CONFIRMED
                                    ) {
                                        TextButton(
                                            onClick = { onUpdateStatus(item.id, ConsultationStatus.COMPLETED) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("إتمام")
                                        }
                                        TextButton(
                                            onClick = { onUpdateStatus(item.id, ConsultationStatus.CANCELLED) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("إلغاء", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    IconButton(onClick = { onDelete(item.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف الموعد",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
