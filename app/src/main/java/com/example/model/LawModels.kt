package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CaseType(val labelAr: String) {
    CIVIL("قضايا مدنية"),
    CRIMINAL("قضايا جنائية"),
    COMMERCIAL("تجاري وشركات"),
    FAMILY("أحوال شخصية"),
    REAL_ESTATE("عقارات وإيجارات"),
    LABOR("قضايا عمالية"),
    ADMIN("قضاء إداري");

    companion object {
        fun fromRaw(raw: String): CaseType =
            entries.firstOrNull { it.name == raw } ?: CIVIL
    }
}

enum class CaseStatus(val labelAr: String) {
    OPEN("مفتوحة"),
    IN_HEARING("متداولة"),
    APPEAL("استئناف"),
    JUDGED("محكوم فيها"),
    ARCHIVED("مؤرشفة");

    companion object {
        fun fromRaw(raw: String): CaseStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class HearingStatus(val labelAr: String) {
    SCHEDULED("مجدولة"),
    POSTPONED("مؤجلة"),
    COMPLETED("منتهية"),
    CANCELLED("ملغاة");

    companion object {
        fun fromRaw(raw: String): HearingStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class DocumentType(val labelAr: String) {
    PLEADING("صحيفة دعوى"),
    CONTRACT("عقد / اتفاقية"),
    POWER_OF_ATTORNEY("توكيل رسمي"),
    EVIDENCE("مستند إثبات"),
    RULING("حكم قضائي"),
    MEMORANDUM("مذكرة دفاع"),
    OTHER("أخرى");

    companion object {
        fun fromRaw(raw: String): DocumentType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ConsultationType(val labelAr: String) {
    CIVIL("استشارة مدنية"),
    CRIMINAL("استشارة جنائية"),
    COMMERCIAL("تجاري وشركات"),
    FAMILY("أحوال شخصية"),
    REAL_ESTATE("عقارات وإيجارات"),
    LABOR("قضايا عمالية"),
    CONTRACT_REVIEW("صياغة ومراجعة عقود");

    companion object {
        fun fromRaw(raw: String): ConsultationType =
            entries.firstOrNull { it.name == raw } ?: CIVIL
    }
}

enum class ConsultationStatus(val labelAr: String) {
    PENDING("قيد المراجعة"),
    CONFIRMED("مؤكد"),
    COMPLETED("مكتمل"),
    CANCELLED("ملغي");

    companion object {
        fun fromRaw(raw: String): ConsultationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class MeetingMode(val labelAr: String) {
    IN_OFFICE("حضور بالمكتب"),
    PHONE("اتصال هاتفي"),
    VIDEO("اجتماع مرئي");

    companion object {
        fun fromRaw(raw: String): MeetingMode =
            entries.firstOrNull { it.name == raw } ?: IN_OFFICE
    }
}

@Keep
@IgnoreExtraProperties
data class LegalCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseNumber: String = "",
    val title: String = "",
    val clientName: String = "",
    val clientPhone: String? = null,
    val caseType: String = CaseType.CIVIL.name,
    val courtName: String = "",
    val opponentName: String? = null,
    val assignedLawyer: String? = null,
    val status: String = CaseStatus.OPEN.name,
    val summary: String? = null,
    val nextHearingDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: CaseType get() = CaseType.fromRaw(caseType)
    val parsedStatus: CaseStatus get() = CaseStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class CourtHearing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val caseTitle: String = "",
    val caseNumber: String = "",
    val hearingDate: String = "",
    val hearingTime: String = "",
    val courtRoom: String = "",
    val notes: String? = null,
    val decision: String? = null,
    val status: String = HearingStatus.SCHEDULED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: HearingStatus get() = HearingStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class LegalDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val caseTitle: String = "",
    val title: String = "",
    val docType: String = DocumentType.PLEADING.name,
    val referenceCode: String? = null,
    val notes: String? = null,
    val addedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: DocumentType get() = DocumentType.fromRaw(docType)
}

@Keep
@IgnoreExtraProperties
data class Consultation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val consultationType: String = ConsultationType.CIVIL.name,
    val lawyerName: String? = null,
    val appointmentDate: String = "",
    val appointmentTime: String = "",
    val meetingMode: String = MeetingMode.IN_OFFICE.name,
    val topic: String = "",
    val status: String = ConsultationStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ConsultationType get() = ConsultationType.fromRaw(consultationType)
    val parsedStatus: ConsultationStatus get() = ConsultationStatus.fromRaw(status)
    val parsedMode: MeetingMode get() = MeetingMode.fromRaw(meetingMode)
}

data class FirmLawyer(
    val name: String,
    val role: String
)

object FirmConstants {
    const val FIRM_NAME = "مؤسسة النصر"
    const val FIRM_FULL_NAME = "مؤسسة النصر للمحاماة والاستشارات القانونية"
    const val FIRM_PHONE = "+201000000000"
    const val FIRM_PHONE_DISPLAY = "0100 000 0000"
    const val FIRM_ADDRESS = "برج النصر القانوني، وسط المدينة، الدور الخامس"
    const val FIRM_HOURS = "السبت – الخميس: 9:00 ص – 8:00 م"

    val LAWYERS = listOf(
        FirmLawyer("المستشار أحمد النصر", "مؤسس ومدير المؤسسة • نقض وإدارية عليا"),
        FirmLawyer("د. طارق المنصور", "شريك • قانون تجاري وشركات"),
        FirmLawyer("أ. سارة العبدالله", "محامية بالاستئناف • أحوال شخصية ومدني"),
        FirmLawyer("أ. خالد الفقي", "محامٍ جنائي • قضايا جنائية وعمالية")
    )

    val TIME_SLOTS = listOf(
        "09:30 ص", "10:30 ص", "11:30 ص", "01:00 م",
        "02:30 م", "04:00 م", "05:30 م", "07:00 م"
    )
}
