package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CaseStatus
import com.example.model.Consultation
import com.example.model.ConsultationStatus
import com.example.model.CourtHearing
import com.example.model.HearingStatus
import com.example.model.LegalCase
import com.example.model.LegalDocument
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LawFirmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google قبل الوصول إلى البيانات.")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        subCollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val activeUid = auth.currentUser?.uid
        check(!activeUid.isNullOrBlank() && activeUid == uid) {
            "المستخدم غير مسجل الدخول."
        }
        val path = "users/$uid/$subCollection"
        emitAll(
            userRoot(uid).collection(subCollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCases(userId: String): Flow<List<LegalCase>> =
        observeCollection(userId, "cases", LegalCase::class.java)

    fun observeHearings(userId: String): Flow<List<CourtHearing>> =
        observeCollection(userId, "hearings", CourtHearing::class.java)

    fun observeDocuments(userId: String): Flow<List<LegalDocument>> =
        observeCollection(userId, "documents", LegalDocument::class.java)

    fun observeConsultations(userId: String): Flow<List<Consultation>> =
        observeCollection(userId, "consultations", Consultation::class.java)

    @Suppress("UNCHECKED_CAST")
    private fun cleanMap(raw: Map<String, Any?>): Map<String, Any> =
        raw.filterValues { it != null } as Map<String, Any>

    // --- CASES ---
    suspend fun addCase(legalCase: LegalCase): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cases"
        return try {
            val uid = requireUserId()
            require(legalCase.caseNumber.trim().length in 1..50) { "رقم القضية غير صالح" }
            require(legalCase.title.trim().length in 2..120) { "عنوان القضية يجب أن يكون بين حرفين و120 حرفاً" }
            require(legalCase.clientName.trim().length in 2..100) { "اسم الموكل مطلوب" }
            require(legalCase.courtName.trim().length in 1..120) { "اسم المحكمة مطلوب" }

            val docRef = userRoot(uid).collection("cases").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "caseNumber" to legalCase.caseNumber.trim(),
                    "title" to legalCase.title.trim(),
                    "clientName" to legalCase.clientName.trim(),
                    "clientPhone" to legalCase.clientPhone?.trim()?.takeIf { it.isNotEmpty() },
                    "caseType" to legalCase.caseType,
                    "courtName" to legalCase.courtName.trim(),
                    "opponentName" to legalCase.opponentName?.trim()?.takeIf { it.isNotEmpty() },
                    "assignedLawyer" to legalCase.assignedLawyer?.trim()?.takeIf { it.isNotEmpty() },
                    "status" to legalCase.status,
                    "summary" to legalCase.summary?.trim()?.takeIf { it.isNotEmpty() },
                    "nextHearingDate" to legalCase.nextHearingDate?.trim()?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCase(caseId: String, legalCase: LegalCase): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cases/$caseId"
        return try {
            val uid = requireUserId()
            require(caseId.isNotBlank()) { "معرّف القضية غير صالح" }
            require(legalCase.caseNumber.trim().length in 1..50) { "رقم القضية غير صالح" }
            require(legalCase.title.trim().length in 2..120) { "عنوان القضية غير صالح" }
            require(legalCase.clientName.trim().length in 2..100) { "اسم الموكل مطلوب" }
            require(legalCase.courtName.trim().length in 1..120) { "اسم المحكمة مطلوب" }

            val docRef = userRoot(uid).collection("cases").document(caseId)
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "caseNumber" to legalCase.caseNumber.trim(),
                    "title" to legalCase.title.trim(),
                    "clientName" to legalCase.clientName.trim(),
                    "clientPhone" to legalCase.clientPhone?.trim()?.takeIf { it.isNotEmpty() },
                    "caseType" to legalCase.caseType,
                    "courtName" to legalCase.courtName.trim(),
                    "opponentName" to legalCase.opponentName?.trim()?.takeIf { it.isNotEmpty() },
                    "assignedLawyer" to legalCase.assignedLawyer?.trim()?.takeIf { it.isNotEmpty() },
                    "status" to legalCase.status,
                    "summary" to legalCase.summary?.trim()?.takeIf { it.isNotEmpty() },
                    "nextHearingDate" to legalCase.nextHearingDate?.trim()?.takeIf { it.isNotEmpty() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseStatus(caseId: String, status: CaseStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cases/$caseId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("cases").document(caseId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCase(caseId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cases/$caseId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("cases").document(caseId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- HEARINGS ---
    suspend fun addHearing(hearing: CourtHearing): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hearings"
        return try {
            val uid = requireUserId()
            require(hearing.caseId.isNotBlank()) { "يرجى اختيار القضية المرتبطة" }
            require(hearing.hearingDate.isNotBlank()) { "تاريخ الجلسة مطلوب" }
            require(hearing.hearingTime.isNotBlank()) { "وقت الجلسة مطلوب" }
            require(hearing.courtRoom.trim().length in 1..120) { "الدائرة أو القاعة مطلوبة" }

            val docRef = userRoot(uid).collection("hearings").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "caseId" to hearing.caseId,
                    "caseTitle" to hearing.caseTitle.trim().take(120),
                    "caseNumber" to hearing.caseNumber.trim().take(50),
                    "hearingDate" to hearing.hearingDate.trim(),
                    "hearingTime" to hearing.hearingTime.trim(),
                    "courtRoom" to hearing.courtRoom.trim(),
                    "notes" to hearing.notes?.trim()?.takeIf { it.isNotEmpty() },
                    "decision" to hearing.decision?.trim()?.takeIf { it.isNotEmpty() },
                    "status" to hearing.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            // Best-effort update parent case's nextHearingDate
            runCatching {
                userRoot(uid).collection("cases").document(hearing.caseId).update(
                    mapOf(
                        "nextHearingDate" to hearing.hearingDate.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHearingStatus(
        hearingId: String,
        status: HearingStatus,
        decision: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hearings/$hearingId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("hearings").document(hearingId)
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "status" to status.name,
                    "decision" to decision?.trim()?.takeIf { it.isNotEmpty() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHearing(hearingId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hearings/$hearingId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("hearings").document(hearingId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DOCUMENTS ---
    suspend fun addDocument(document: LegalDocument): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents"
        return try {
            val uid = requireUserId()
            require(document.caseId.isNotBlank()) { "يرجى اختيار القضية" }
            require(document.title.trim().length in 2..120) { "عنوان المستند مطلوب (حرفان على الأقل)" }
            require(document.addedDate.isNotBlank()) { "تاريخ المستند مطلوب" }

            val docRef = userRoot(uid).collection("documents").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "caseId" to document.caseId,
                    "caseTitle" to document.caseTitle.trim().take(120),
                    "title" to document.title.trim(),
                    "docType" to document.docType,
                    "referenceCode" to document.referenceCode?.trim()?.takeIf { it.isNotEmpty() },
                    "notes" to document.notes?.trim()?.takeIf { it.isNotEmpty() },
                    "addedDate" to document.addedDate.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$docId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("documents").document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CONSULTATIONS ---
    suspend fun addConsultation(consultation: Consultation): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consultations"
        return try {
            val uid = requireUserId()
            require(consultation.clientName.trim().length in 2..100) { "الاسم الكامل مطلوب" }
            require(consultation.clientPhone.trim().length in 5..30) { "رقم الهاتف غير صحيح" }
            require(consultation.appointmentDate.isNotBlank()) { "يرجى اختيار تاريخ الموعد" }
            require(consultation.appointmentTime.isNotBlank()) { "يرجى اختيار وقت الموعد" }
            require(consultation.topic.trim().length in 3..1000) { "يرجى كتابة نبذة مختصرة عن موضوع الاستشارة" }

            val docRef = userRoot(uid).collection("consultations").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "clientName" to consultation.clientName.trim(),
                    "clientPhone" to consultation.clientPhone.trim(),
                    "consultationType" to consultation.consultationType,
                    "lawyerName" to consultation.lawyerName?.trim()?.takeIf { it.isNotEmpty() },
                    "appointmentDate" to consultation.appointmentDate.trim(),
                    "appointmentTime" to consultation.appointmentTime.trim(),
                    "meetingMode" to consultation.meetingMode,
                    "topic" to consultation.topic.trim(),
                    "status" to consultation.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConsultationStatus(
        consultationId: String,
        status: ConsultationStatus
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consultations/$consultationId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("consultations").document(consultationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConsultation(consultationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consultations/$consultationId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("consultations").document(consultationId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
