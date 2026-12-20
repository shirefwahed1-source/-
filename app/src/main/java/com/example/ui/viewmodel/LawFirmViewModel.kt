package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LawFirmRepository
import com.example.model.CaseStatus
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.CourtHearing
import com.example.model.HearingStatus
import com.example.model.LegalCase
import com.example.model.LegalDocument
import com.example.ui.state.UiState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LawFirmViewModel(
    private val repository: LawFirmRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<List<T>>.toUiStateFlow(
        tag: String,
        fallbackError: String,
        sort: (List<T>) -> List<T>
    ): StateFlow<UiState<List<T>>> = this
        .map<List<T>, UiState<List<T>>> { list -> UiState.Success(sort(list)) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "$tag stream error", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val casesState: StateFlow<UiState<List<LegalCase>>> =
        repository.observeCases(currentUserId).toUiStateFlow(
            tag = "cases",
            fallbackError = "تعذر تحميل قائمة القضايا",
            sort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    val hearingsState: StateFlow<UiState<List<CourtHearing>>> =
        repository.observeHearings(currentUserId).toUiStateFlow(
            tag = "hearings",
            fallbackError = "تعذر تحميل مواعيد الجلسات",
            sort = { list -> list.sortedWith(compareBy({ it.hearingDate }, { it.hearingTime })) }
        )

    val documentsState: StateFlow<UiState<List<LegalDocument>>> =
        repository.observeDocuments(currentUserId).toUiStateFlow(
            tag = "documents",
            fallbackError = "تعذر تحميل المستندات القانونية",
            sort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    val consultationsState: StateFlow<UiState<List<Consultation>>> =
        repository.observeConsultations(currentUserId).toUiStateFlow(
            tag = "consultations",
            fallbackError = "تعذر تحميل حجوزات الاستشارات",
            sort = { list -> list.sortedWith(compareBy({ it.appointmentDate }, { it.appointmentTime })) }
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun runMutation(
        successMessage: String,
        errorPrefix: String,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Result<*>
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val result = block()
                result.fold(
                    onSuccess = {
                        _messages.tryEmit(successMessage)
                        onSuccess?.invoke()
                    },
                    onFailure = { error ->
                        _messages.tryEmit(error.localizedMessage ?: errorPrefix)
                    }
                )
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun addCase(legalCase: LegalCase, onSuccess: () -> Unit = {}) {
        runMutation("تم تسجيل القضية بنجاح", "تعذر تسجيل القضية", onSuccess) {
            repository.addCase(legalCase)
        }
    }

    fun updateCase(caseId: String, legalCase: LegalCase, onSuccess: () -> Unit = {}) {
        runMutation("تم تحديث بيانات القضية", "تعذر تحديث القضية", onSuccess) {
            repository.updateCase(caseId, legalCase)
        }
    }

    fun updateCaseStatus(caseId: String, status: CaseStatus) {
        runMutation("تم تحديث حالة القضية إلى «${status.labelAr}»", "تعذر تحديث حالة القضية") {
            repository.updateCaseStatus(caseId, status)
        }
    }

    fun deleteCase(caseId: String, onSuccess: () -> Unit = {}) {
        runMutation("تم حذف القضية", "تعذر حذف القضية", onSuccess) {
            repository.deleteCase(caseId)
        }
    }

    fun addHearing(hearing: CourtHearing, onSuccess: () -> Unit = {}) {
        runMutation("تم جدولة موعد الجلسة بنجاح", "تعذر جدولة الجلسة", onSuccess) {
            repository.addHearing(hearing)
        }
    }

    fun updateHearingStatus(
        hearingId: String,
        status: HearingStatus,
        decision: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        runMutation("تم تحديث حالة الجلسة", "تعذر تحديث الجلسة", onSuccess) {
            repository.updateHearingStatus(hearingId, status, decision)
        }
    }

    fun deleteHearing(hearingId: String) {
        runMutation("تم حذف الجلسة", "تعذر حذف الجلسة") {
            repository.deleteHearing(hearingId)
        }
    }

    fun addDocument(document: LegalDocument, onSuccess: () -> Unit = {}) {
        runMutation("تم تسجيل المستند في ملف القضية", "تعذر حفظ المستند", onSuccess) {
            repository.addDocument(document)
        }
    }

    fun deleteDocument(docId: String) {
        runMutation("تم حذف المستند", "تعذر حذف المستند") {
            repository.deleteDocument(docId)
        }
    }

    fun bookConsultation(consultation: Consultation, onSuccess: () -> Unit = {}) {
        runMutation("تم تأكيد طلب حجز الاستشارة بنجاح", "تعذر إتمام الحجز", onSuccess) {
            repository.addConsultation(consultation)
        }
    }

    fun updateConsultationStatus(consultationId: String, status: ConsultationStatus) {
        runMutation("تم تحديث حالة الموعد إلى «${status.labelAr}»", "تعذر تحديث حالة الموعد") {
            repository.updateConsultationStatus(consultationId, status)
        }
    }

    fun deleteConsultation(consultationId: String) {
        runMutation("تم حذف الموعد", "تعذر حذف الموعد") {
            repository.deleteConsultation(consultationId)
        }
    }

    private companion object {
        const val TAG = "LawFirmVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
