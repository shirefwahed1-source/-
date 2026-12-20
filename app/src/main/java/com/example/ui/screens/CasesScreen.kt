package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CaseStatus
import com.example.model.CaseType
import com.example.model.FirmConstants
import com.example.model.LegalCase
import com.example.ui.components.CaseStatusPill
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingBox
import com.example.ui.state.UiState

@Composable
fun CasesScreen(
    casesState: UiState<List<LegalCase>>,
    onCaseClick: (String) -> Unit,
    onAddCaseClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<CaseStatus?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث برقم القضية، اسم الموكل، أو العنوان...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("cases_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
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
            items(CaseStatus.entries) { status ->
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

        when (casesState) {
            is UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorStateCard(casesState.message)
            is UiState.Success -> {
                val filtered = remember(casesState.data, searchQuery, selectedStatus) {
                    casesState.data.filter { item ->
                        val matchesStatus = selectedStatus == null || item.parsedStatus == selectedStatus
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            item.title.contains(q, ignoreCase = true) ||
                            item.clientName.contains(q, ignoreCase = true) ||
                            item.caseNumber.contains(q, ignoreCase = true) ||
                            item.courtName.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_cases_1797806038076),
                            contentDescription = "لا توجد قضايا",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (casesState.data.isEmpty()) "لا توجد قضايا مسجلة بعد" else "لا توجد نتائج مطابقة",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (casesState.data.isEmpty())
                                "ابدأ بتسجيل أول قضية لإدارة تفاصيل الموكل وجلساته ومستنداته."
                            else
                                "جرب تغيير كلمة البحث أو تصفية حالة القضية.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (casesState.data.isEmpty()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onAddCaseClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_add_case_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تسجيل أول قضية")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { legalCase ->
                            CaseCard(
                                legalCase = legalCase,
                                onClick = { onCaseClick(legalCase.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseCard(
    legalCase: LegalCase,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("case_card_${legalCase.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "قضية رقم ${legalCase.caseNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                CaseStatusPill(legalCase.parsedStatus)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = legalCase.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = "الموكل",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "الموكل: ${legalCase.clientName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AccountBalance,
                    contentDescription = "المحكمة",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${legalCase.courtName} • ${legalCase.parsedType.labelAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!legalCase.nextHearingDate.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.CalendarToday,
                            contentDescription = "الجلسة القادمة",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "الجلسة القادمة: ${legalCase.nextHearingDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCaseSheet(
    existingCase: LegalCase? = null,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (LegalCase) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var caseNumber by remember { mutableStateOf(existingCase?.caseNumber.orEmpty()) }
    var title by remember { mutableStateOf(existingCase?.title.orEmpty()) }
    var clientName by remember { mutableStateOf(existingCase?.clientName.orEmpty()) }
    var clientPhone by remember { mutableStateOf(existingCase?.clientPhone.orEmpty()) }
    var caseType by remember { mutableStateOf(existingCase?.parsedType ?: CaseType.CIVIL) }
    var courtName by remember { mutableStateOf(existingCase?.courtName.orEmpty()) }
    var opponentName by remember { mutableStateOf(existingCase?.opponentName.orEmpty()) }
    var assignedLawyer by remember {
        mutableStateOf(existingCase?.assignedLawyer ?: FirmConstants.LAWYERS.first().name)
    }
    var status by remember { mutableStateOf(existingCase?.parsedStatus ?: CaseStatus.OPEN) }
    var nextHearingDate by remember { mutableStateOf(existingCase?.nextHearingDate.orEmpty()) }
    var summary by remember { mutableStateOf(existingCase?.summary.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            Text(
                text = if (existingCase == null) "تسجيل قضية جديدة" else "تعديل بيانات القضية",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = caseNumber,
                onValueChange = { if (it.length <= 50) caseNumber = it },
                label = { Text("رقم القضية *") },
                placeholder = { Text("مثال: 2026/142") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("case_number_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("عنوان وموضوع القضية *") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("case_title_input")
            )

            OutlinedTextField(
                value = clientName,
                onValueChange = { if (it.length <= 100) clientName = it },
                label = { Text("اسم الموكل *") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("case_client_name_input")
            )

            OutlinedTextField(
                value = clientPhone,
                onValueChange = { if (it.length <= 30) clientPhone = it },
                label = { Text("رقم هاتف الموكل") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "تصنيف القضية",
                options = CaseType.entries,
                selectedOption = caseType,
                optionLabel = { it.labelAr },
                onOptionSelected = { caseType = it }
            )

            OutlinedTextField(
                value = courtName,
                onValueChange = { if (it.length <= 120) courtName = it },
                label = { Text("المحكمة / الجهة القضائية *") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("case_court_input")
            )

            OutlinedTextField(
                value = opponentName,
                onValueChange = { if (it.length <= 100) opponentName = it },
                label = { Text("اسم الخصم (اختياري)") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "المحامي المسؤول",
                options = FirmConstants.LAWYERS.map { it.name },
                selectedOption = assignedLawyer,
                optionLabel = { it },
                onOptionSelected = { assignedLawyer = it }
            )

            DropdownSelectorField(
                label = "حالة القضية",
                options = CaseStatus.entries,
                selectedOption = status,
                optionLabel = { it.labelAr },
                onOptionSelected = { status = it }
            )

            DatePickerField(
                label = "تاريخ أقرب جلسة (اختياري)",
                selectedDate = nextHearingDate,
                onDateSelected = { nextHearingDate = it }
            )

            OutlinedTextField(
                value = summary,
                onValueChange = { if (it.length <= 1500) summary = it },
                label = { Text("ملخص قانوني وملاحظات") },
                minLines = 3,
                maxLines = 5,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val err = when {
                        caseNumber.trim().isEmpty() -> "يرجى إدخال رقم القضية"
                        title.trim().length < 2 -> "يرجى إدخال عنوان القضية (حرفان على الأقل)"
                        clientName.trim().length < 2 -> "يرجى إدخال اسم الموكل"
                        courtName.trim().isEmpty() -> "يرجى إدخال اسم المحكمة"
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                        return@Button
                    }
                    validationError = null
                    onSave(
                        LegalCase(
                            id = existingCase?.id.orEmpty(),
                            caseNumber = caseNumber.trim(),
                            title = title.trim(),
                            clientName = clientName.trim(),
                            clientPhone = clientPhone.trim().ifEmpty { null },
                            caseType = caseType.name,
                            courtName = courtName.trim(),
                            opponentName = opponentName.trim().ifEmpty { null },
                            assignedLawyer = assignedLawyer,
                            status = status.name,
                            summary = summary.trim().ifEmpty { null },
                            nextHearingDate = nextHearingDate.trim().ifEmpty { null }
                        )
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_case_button")
            ) {
                Text(
                    text = if (existingCase == null) "حفظ القضية" else "حفظ التعديلات",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}
