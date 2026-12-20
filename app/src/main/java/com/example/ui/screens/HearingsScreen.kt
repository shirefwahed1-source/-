package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CourtHearing
import com.example.model.HearingStatus
import com.example.model.LegalCase
import com.example.ui.components.EmptyBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HearingStatusPill
import com.example.ui.components.LoadingBox
import com.example.ui.components.extractDayMonthAr
import com.example.ui.state.UiState

@Composable
fun HearingsScreen(
    hearingsState: UiState<List<CourtHearing>>,
    cases: List<LegalCase>,
    onOpenCaseDetail: (String) -> Unit,
    onAddHearingClick: () -> Unit,
    onUpdateStatus: (String, HearingStatus, String?) -> Unit,
    onDeleteHearing: (String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf<HearingStatus?>(null) }
    var decisionDialogHearing by remember { mutableStateOf<Pair<CourtHearing, HearingStatus>?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("الكل") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            items(HearingStatus.entries) { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = if (selectedStatus == status) null else status },
                    label = { Text(status.labelAr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        when (hearingsState) {
            is UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorStateCard(hearingsState.message)
            is UiState.Success -> {
                val filtered = remember(hearingsState.data, selectedStatus) {
                    hearingsState.data.filter {
                        selectedStatus == null || it.parsedStatus == selectedStatus
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyBanner(
                        icon = Icons.Outlined.Gavel,
                        title = if (hearingsState.data.isEmpty()) "لا توجد جلسات مجدولة" else "لا توجد جلسات بهذه الحالة",
                        subtitle = if (cases.isEmpty())
                            "سجّل قضية أولاً لتتمكن من جدولة مواعيد الجلسات المرتبطة بها."
                        else
                            "اضغط على زر الإضافة لجدولة موعد جلسة جديدة لإحدى القضايا.",
                        actionLabel = if (cases.isNotEmpty()) "جدولة جلسة" else null,
                        onAction = if (cases.isNotEmpty()) onAddHearingClick else null
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { hearing ->
                            AgendaHearingCard(
                                hearing = hearing,
                                onOpenCase = { onOpenCaseDetail(hearing.caseId) },
                                onCompleteClick = {
                                    decisionDialogHearing = hearing to HearingStatus.COMPLETED
                                },
                                onPostponeClick = {
                                    decisionDialogHearing = hearing to HearingStatus.POSTPONED
                                },
                                onDeleteClick = { onDeleteHearing(hearing.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    decisionDialogHearing?.let { (hearing, targetStatus) ->
        var decisionText by remember { mutableStateOf(hearing.decision.orEmpty()) }
        AlertDialog(
            onDismissRequest = { decisionDialogHearing = null },
            title = {
                Text(
                    if (targetStatus == HearingStatus.COMPLETED) "تسجيل قرار الجلسة" else "تأجيل الجلسة"
                )
            },
            text = {
                OutlinedTextField(
                    value = decisionText,
                    onValueChange = { if (it.length <= 500) decisionText = it },
                    label = {
                        Text(
                            if (targetStatus == HearingStatus.COMPLETED) "قرار المحكمة / المنطوق"
                            else "سبب التأجيل والمطلوب"
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateStatus(hearing.id, targetStatus, decisionText.trim().ifEmpty { null })
                        decisionDialogHearing = null
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { decisionDialogHearing = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun AgendaHearingCard(
    hearing: CourtHearing,
    onOpenCase: () -> Unit,
    onCompleteClick: () -> Unit,
    onPostponeClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val (day, month) = extractDayMonthAr(hearing.hearingDate)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCase),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        day,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        month,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hearing.caseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "قضية ${hearing.caseNumber} • ${hearing.hearingTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = hearing.courtRoom,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HearingStatusPill(hearing.parsedStatus)
            }

            if (!hearing.decision.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "القرار: ${hearing.decision}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hearing.parsedStatus == HearingStatus.SCHEDULED || hearing.parsedStatus == HearingStatus.POSTPONED) {
                    TextButton(onClick = onCompleteClick, modifier = Modifier.height(48.dp)) {
                        Text("قرار الجلسة")
                    }
                    TextButton(onClick = onPostponeClick, modifier = Modifier.height(48.dp)) {
                        Text("تأجيل")
                    }
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف الجلسة",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
