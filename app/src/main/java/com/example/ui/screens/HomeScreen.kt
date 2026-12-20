package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CaseStatus
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.CourtHearing
import com.example.model.FirmConstants
import com.example.model.HearingStatus
import com.example.model.LegalCase
import com.example.model.LegalDocument
import com.example.ui.components.ConsultationStatusPill
import com.example.ui.components.HearingStatusPill
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.extractDayMonthAr
import com.example.ui.state.UiState
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.StatusHearing
import com.example.ui.theme.StatusOpen
import com.example.ui.theme.StatusSuccess

@Composable
fun HomeScreen(
    casesState: UiState<List<LegalCase>>,
    hearingsState: UiState<List<CourtHearing>>,
    documentsState: UiState<List<LegalDocument>>,
    consultationsState: UiState<List<Consultation>>,
    onNavigateToCases: () -> Unit,
    onNavigateToHearings: () -> Unit,
    onNavigateToConsultations: () -> Unit,
    onOpenNewCase: () -> Unit,
    onOpenCaseDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val cases = (casesState as? UiState.Success)?.data.orEmpty()
    val hearings = (hearingsState as? UiState.Success)?.data.orEmpty()
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val consultations = (consultationsState as? UiState.Success)?.data.orEmpty()

    val activeCasesCount = cases.count { it.parsedStatus != CaseStatus.ARCHIVED && it.parsedStatus != CaseStatus.JUDGED }
    val upcomingHearings = hearings.filter {
        it.parsedStatus == HearingStatus.SCHEDULED || it.parsedStatus == HearingStatus.POSTPONED
    }
    val activeConsultations = consultations.filter {
        it.parsedStatus == ConsultationStatus.PENDING || it.parsedStatus == ConsultationStatus.CONFIRMED
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HeroFirmBanner(
                onBookConsultation = onNavigateToConsultations,
                onNewCase = onOpenNewCase
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricStatCard(
                        label = "القضايا النشطة",
                        value = activeCasesCount.toString(),
                        icon = Icons.Outlined.WorkOutline,
                        accentColor = StatusOpen,
                        onClick = onNavigateToCases,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_active_cases"
                    )
                    MetricStatCard(
                        label = "الجلسات القادمة",
                        value = upcomingHearings.size.toString(),
                        icon = Icons.Outlined.Gavel,
                        accentColor = StatusHearing,
                        onClick = onNavigateToHearings,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_upcoming_hearings"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricStatCard(
                        label = "الاستشارات المحجوزة",
                        value = activeConsultations.size.toString(),
                        icon = Icons.Outlined.EventAvailable,
                        accentColor = StatusSuccess,
                        onClick = onNavigateToConsultations,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_consultations"
                    )
                    MetricStatCard(
                        label = "المستندات المسجلة",
                        value = docs.size.toString(),
                        icon = Icons.Outlined.Description,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onNavigateToCases,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_documents"
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "أقرب الجلسات القضائية",
                actionText = "عرض الكل",
                onActionClick = onNavigateToHearings
            )
        }

        if (upcomingHearings.isEmpty()) {
            item {
                QuickHintCard(
                    icon = Icons.Outlined.Gavel,
                    title = "لا توجد جلسات مجدولة حالياً",
                    subtitle = "يمكنك إضافة جلسة جديدة من داخل ملف أي قضية أو عبر تبويب الجلسات."
                )
            }
        } else {
            items(upcomingHearings.take(3), key = { it.id }) { hearing ->
                CompactHearingRow(
                    hearing = hearing,
                    onClick = { onOpenCaseDetail(hearing.caseId) }
                )
            }
        }

        item {
            SectionHeader(
                title = "أقرب مواعيد الاستشارات",
                actionText = "احجز موعداً",
                onActionClick = onNavigateToConsultations
            )
        }

        if (activeConsultations.isEmpty()) {
            item {
                QuickHintCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "لا توجد استشارات قادمة",
                    subtitle = "يتيح لك قسم الاستشارات اختيار نوع الاستشارة والوقت المناسب مع مستشاري المؤسسة."
                )
            }
        } else {
            items(activeConsultations.take(3), key = { it.id }) { item ->
                CompactConsultationRow(
                    consultation = item,
                    onClick = onNavigateToConsultations
                )
            }
        }

        item {
            OfficeInfoCard(
                onCallClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${FirmConstants.FIRM_PHONE}"))
                    context.startActivity(intent)
                }
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun HeroFirmBanner(
    onBookConsultation: () -> Unit,
    onNewCase: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_law_hero_banner_1797806038208),
                contentDescription = "مكتبة مؤسسة النصر للمحاماة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to NavyPrimaryDark.copy(alpha = 0.45f),
                            0.45f to NavyPrimaryDark.copy(alpha = 0.85f),
                            1.0f to NavyPrimaryDark.copy(alpha = 0.96f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        color = GoldBright.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, GoldBright.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "منصة إدارة القضايا والاستشارات",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = FirmConstants.FIRM_NAME,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Text(
                        text = "للمحاماة والاستشارات القانونية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewCase,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = OnGoldDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_new_case_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قضية جديدة", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onBookConsultation,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_book_consultation_button")
                    ) {
                        Text("حجز استشارة", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHearingRow(
    hearing: CourtHearing,
    onClick: () -> Unit
) {
    val (day, month) = extractDayMonthAr(hearing.hearingDate)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = day,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = month,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hearing.caseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${hearing.courtRoom} • ${hearing.hearingTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            HearingStatusPill(hearing.parsedStatus)
        }
    }
}

@Composable
private fun CompactConsultationRow(
    consultation: Consultation,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = "استشارة",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${consultation.parsedType.labelAr} — ${consultation.clientName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${consultation.appointmentDate} • ${consultation.appointmentTime} • ${consultation.parsedMode.labelAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            ConsultationStatusPill(consultation.parsedStatus)
        }
    }
}

@Composable
private fun QuickHintCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OfficeInfoCard(onCallClick: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = FirmConstants.FIRM_FULL_NAME,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.LocationOn,
                    contentDescription = "العنوان",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    FirmConstants.FIRM_ADDRESS,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = "مواعيد العمل",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    FirmConstants.FIRM_HOURS,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(
                onClick = onCallClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("office_call_button")
            ) {
                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("اتصل بالمكتب • ${FirmConstants.FIRM_PHONE_DISPLAY}")
            }
        }
    }
}
