package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CaseStatus
import com.example.model.CourtHearing
import com.example.model.DocumentType
import com.example.model.FirmConstants
import com.example.model.HearingStatus
import com.example.model.LegalCase
import com.example.model.LegalDocument
import com.example.ui.components.CaseStatusPill
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyBanner
import com.example.ui.components.HearingStatusPill
import com.example.ui.components.InfoLine
import com.example.ui.components.extractDayMonthAr
import com.example.ui.components.todayIsoDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    legalCase: LegalCase,
    hearings: List<CourtHearing>,
    documents: List<LegalDocument>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onUpdateCase: (LegalCase, () -> Unit) -> Unit,
    onUpdateCaseStatus: (CaseStatus) -> Unit,
    onDeleteCase: () -> Unit,
    onAddHearing: (CourtHearing, () -> Unit) -> Unit,
    onUpdateHearingStatus: (String, HearingStatus, String?) -> Unit,
    onDeleteHearing: (String) -> Unit,
    onAddDocument: (LegalDocument, () -> Unit) -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddHearingSheet by remember { mutableStateOf(false) }
    var showAddDocSheet by remember { mutableStateOf(false) }

    val tabs = listOf(
        "التفاصيل",
        "الجلسات (${hearings.size})",
        "المستندات (${documents.size})"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "قضية رقم ${legalCase.caseNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Text(
                            text = legalCase.clientName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("case_detail_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                actions = {
                    if (legalCase.parsedStatus != CaseStatus.ARCHIVED) {
                        IconButton(onClick = { showEditSheet = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل القضية")
                        }
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف القضية")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                1 -> Button(
                    onClick = { showAddHearingSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("add_hearing_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة جلسة")
                }
                2 -> Button(
                    onClick = { showAddDocSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("add_document_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تسجيل مستند")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> CaseDetailsTab(
                    legalCase = legalCase,
                    onStatusChange = onUpdateCaseStatus,
                    onCallClient = { phone ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    }
                )
                1 -> CaseHearingsTab(
                    hearings = hearings,
                    onAddClick = { showAddHearingSheet = true },
                    onUpdateStatus = onUpdateHearingStatus,
                    onDelete = onDeleteHearing
                )
                2 -> CaseDocumentsTab(
                    documents = documents,
                    onAddClick = { showAddDocSheet = true },
                    onDelete = onDeleteDocument
                )
            }
        }
    }

    if (showEditSheet) {
        AddEditCaseSheet(
            existingCase = legalCase,
            isSubmitting = isSubmitting,
            onDismiss = { showEditSheet = false },
            onSave = { updated ->
                onUpdateCase(updated) { showEditSheet = false }
            }
        )
    }

    if (showAddHearingSheet) {
        AddHearingSheet(
            cases = listOf(legalCase),
            preselectedCase = legalCase,
            isSubmitting = isSubmitting,
            onDismiss = { showAddHearingSheet = false },
            onSave = { hearing ->
                onAddHearing(hearing) { showAddHearingSheet = false }
            }
        )
    }

    if (showAddDocSheet) {
        AddDocumentSheet(
            legalCase = legalCase,
            isSubmitting = isSubmitting,
            onDismiss = { showAddDocSheet = false },
            onSave = { doc ->
                onAddDocument(doc) { showAddDocSheet = false }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف ملف القضية") },
            text = { Text("هل أنت متأكد من حذف «${legalCase.title}»؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCase()
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun CaseDetailsTab(
    legalCase: LegalCase,
    onStatusChange: (CaseStatus) -> Unit,
    onCallClient: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = legalCase.parsedType.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        CaseStatusPill(legalCase.parsedStatus)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = legalCase.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    InfoLine(Icons.Outlined.Person, "اسم الموكل", legalCase.clientName)
                    if (!legalCase.clientPhone.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InfoLine(
                                Icons.Outlined.Call,
                                "هاتف الموكل",
                                legalCase.clientPhone,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onCallClient(legalCase.clientPhone) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("اتصال")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoLine(Icons.Outlined.AccountBalance, "المحكمة / الجهة", legalCase.courtName)
                    if (!legalCase.opponentName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        InfoLine(Icons.Outlined.WorkOutline, "الخصم", legalCase.opponentName)
                    }
                    if (!legalCase.assignedLawyer.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        InfoLine(Icons.Outlined.Gavel, "المحامي المسؤول", legalCase.assignedLawyer)
                    }
                    if (!legalCase.nextHearingDate.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        InfoLine(Icons.Outlined.Tag, "أقرب جلسة مسجلة", legalCase.nextHearingDate)
                    }
                }
            }
        }

        if (legalCase.parsedStatus != CaseStatus.ARCHIVED) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "تحديث سريع لحالة القضية",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CaseStatus.entries) { status ->
                            FilterChip(
                                selected = legalCase.parsedStatus == status,
                                onClick = {
                                    if (legalCase.parsedStatus != status) onStatusChange(status)
                                },
                                label = { Text(status.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (!legalCase.summary.isNullOrBlank()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        InfoLine(Icons.Outlined.Notes, "الملخص والملاحظات القانونية", legalCase.summary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseHearingsTab(
    hearings: List<CourtHearing>,
    onAddClick: () -> Unit,
    onUpdateStatus: (String, HearingStatus, String?) -> Unit,
    onDelete: (String) -> Unit
) {
    if (hearings.isEmpty()) {
        EmptyBanner(
            icon = Icons.Outlined.Gavel,
            title = "لا توجد جلسات مسجلة",
            subtitle = "أضف موعد الجلسة القادمة لتظهر تلقائياً في أجندة المكتب.",
            actionLabel = "إضافة أول جلسة",
            onAction = onAddClick
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(hearings, key = { it.id }) { hearing ->
            val (day, month) = extractDayMonthAr(hearing.hearingDate)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier
                                .width(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(day, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(month, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hearing.courtRoom, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${hearing.hearingDate} • ${hearing.hearingTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HearingStatusPill(hearing.parsedStatus)
                    }
                    if (!hearing.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ملاحظات: ${hearing.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!hearing.decision.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "قرار الجلسة: ${hearing.decision}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (hearing.parsedStatus == HearingStatus.SCHEDULED) {
                            TextButton(
                                onClick = { onUpdateStatus(hearing.id, HearingStatus.COMPLETED, hearing.decision) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("تمت الجلسة")
                            }
                            TextButton(
                                onClick = { onUpdateStatus(hearing.id, HearingStatus.POSTPONED, hearing.decision) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("تأجيل")
                            }
                        }
                        IconButton(onClick = { onDelete(hearing.id) }) {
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
    }
}

@Composable
private fun CaseDocumentsTab(
    documents: List<LegalDocument>,
    onAddClick: () -> Unit,
    onDelete: (String) -> Unit
) {
    if (documents.isEmpty()) {
        EmptyBanner(
            icon = Icons.Outlined.Description,
            title = "لا توجد مستندات مسجلة",
            subtitle = "سجّل صحف الدعوى والتوكيلات والعقود ومذكرات الدفاع الخاصة بالموكل.",
            actionLabel = "تسجيل أول مستند",
            onAction = onAddClick
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(documents, key = { it.id }) { doc ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                            Icons.Outlined.Description,
                            contentDescription = doc.parsedType.labelAr,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = buildString {
                                append(doc.parsedType.labelAr)
                                append(" • ")
                                append(doc.addedDate)
                                if (!doc.referenceCode.isNullOrBlank()) {
                                    append(" • #")
                                    append(doc.referenceCode)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!doc.notes.isNullOrBlank()) {
                            Text(
                                text = doc.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(doc.id) }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "حذف المستند",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHearingSheet(
    cases: List<LegalCase>,
    preselectedCase: LegalCase? = null,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (CourtHearing) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCase by remember { mutableStateOf(preselectedCase ?: cases.first()) }
    var hearingDate by remember { mutableStateOf(todayIsoDate()) }
    var hearingTime by remember { mutableStateOf(FirmConstants.TIME_SLOTS.first()) }
    var courtRoom by remember { mutableStateOf(selectedCase.courtName) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("جدولة جلسة قضائية جديدة", style = MaterialTheme.typography.headlineSmall)

            if (cases.size > 1) {
                DropdownSelectorField(
                    label = "القضية المرتبطة",
                    options = cases,
                    selectedOption = selectedCase,
                    optionLabel = { "${it.caseNumber} - ${it.title}" },
                    onOptionSelected = {
                        selectedCase = it
                        if (courtRoom.isBlank()) courtRoom = it.courtName
                    }
                )
            }

            DatePickerField(
                label = "تاريخ الجلسة *",
                selectedDate = hearingDate,
                onDateSelected = { hearingDate = it }
            )

            Text("وقت الجلسة", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FirmConstants.TIME_SLOTS) { slot ->
                    FilterChip(
                        selected = hearingTime == slot,
                        onClick = { hearingTime = slot },
                        label = { Text(slot) }
                    )
                }
            }

            OutlinedTextField(
                value = courtRoom,
                onValueChange = { if (it.length <= 120) courtRoom = it },
                label = { Text("الدائرة / القاعة *") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 800) notes = it },
                label = { Text("ملاحظات التحضير والمطلوب تقديمه") },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (courtRoom.trim().isEmpty()) {
                        error = "يرجى تحديد الدائرة أو القاعة"
                        return@Button
                    }
                    error = null
                    onSave(
                        CourtHearing(
                            caseId = selectedCase.id,
                            caseTitle = selectedCase.title,
                            caseNumber = selectedCase.caseNumber,
                            hearingDate = hearingDate,
                            hearingTime = hearingTime,
                            courtRoom = courtRoom.trim(),
                            notes = notes.trim().ifEmpty { null },
                            status = HearingStatus.SCHEDULED.name
                        )
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_hearing_button")
            ) {
                Text("حفظ موعد الجلسة")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDocumentSheet(
    legalCase: LegalCase,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (LegalDocument) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var docType by remember { mutableStateOf(DocumentType.PLEADING) }
    var referenceCode by remember { mutableStateOf("") }
    var addedDate by remember { mutableStateOf(todayIsoDate()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("تسجيل مستند قانوني", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "القضية: ${legalCase.caseNumber} - ${legalCase.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("عنوان المستند *") },
                placeholder = { Text("مثال: توكيل عام رسمي / صحيفة الدعوى") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "نوع المستند",
                options = DocumentType.entries,
                selectedOption = docType,
                optionLabel = { it.labelAr },
                onOptionSelected = { docType = it }
            )

            OutlinedTextField(
                value = referenceCode,
                onValueChange = { if (it.length <= 60) referenceCode = it },
                label = { Text("الرقم المرجعي / رقم الأرشيف (اختياري)") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            DatePickerField(
                label = "تاريخ التسجيل / الإيداع",
                selectedDate = addedDate,
                onDateSelected = { addedDate = it }
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 600) notes = it },
                label = { Text("ملاحظات (مكان حفظ الأصل، عدد الصفحات...)") },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (title.trim().length < 2) {
                        error = "يرجى إدخال عنوان المستند"
                        return@Button
                    }
                    error = null
                    onSave(
                        LegalDocument(
                            caseId = legalCase.id,
                            caseTitle = legalCase.title,
                            title = title.trim(),
                            docType = docType.name,
                            referenceCode = referenceCode.trim().ifEmpty { null },
                            notes = notes.trim().ifEmpty { null },
                            addedDate = addedDate
                        )
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_document_button")
            ) {
                Text("حفظ المستند")
            }
        }
    }
}
