package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TelegramLinkType(
    val arabicLabel: String,
    val englishLabel: String,
    val descriptionAr: String
) {
    PUBLIC_ENTITY(
        arabicLabel = "قناة أو مجموعة عامة",
        englishLabel = "Public Channel / Group",
        descriptionAr = "معرّف عام في تيليجرام يمكن فتحه مباشرة والإبلاغ عنه."
    ),
    MESSAGE_POST(
        arabicLabel = "منشور أو رسالة محددة",
        englishLabel = "Specific Message / Post",
        descriptionAr = "رابط مباشر لمنشور محدد داخل قناة مع رقم الرسالة."
    ),
    PRIVATE_INVITE(
        arabicLabel = "رابط دعوة خاص",
        englishLabel = "Private Invite Link",
        descriptionAr = "رابط انضمام خاص (t.me/+hash أو joinchat) لمجموعة أو قناة."
    ),
    BOT(
        arabicLabel = "بوت تيليجرام",
        englishLabel = "Telegram Bot",
        descriptionAr = "حساب بوت آلي ينتهك السياسات أو يمارس الاحتيال."
    );

    companion object {
        fun fromRaw(raw: String?): TelegramLinkType =
            entries.firstOrNull { it.name == raw } ?: PUBLIC_ENTITY
    }
}

enum class ViolationCategory(
    val arabicTitle: String,
    val englishTitle: String,
    val arabicSub: String,
    val recommendedEmail: String,
    val recommendedSubjectPrefix: String,
    val defaultSeverity: ReportSeverity,
    val useNoToScamBot: Boolean,
    val tosReference: String
) {
    SCAM_FRAUD(
        arabicTitle = "احتيال ونصب مالي",
        englishTitle = "Financial Scam & Fraud",
        arabicSub = "استثمارات وهمية، سرقة أموال، عملات رقمية مضللة، أو تسول احتيالي",
        recommendedEmail = "abuse@telegram.org",
        recommendedSubjectPrefix = "[SCAM REPORT]",
        defaultSeverity = ReportSeverity.HIGH,
        useNoToScamBot = true,
        tosReference = "Telegram ToS Section 1 & Anti-Scam Policy"
    ),
    IMPERSONATION(
        arabicTitle = "انتحال شخصية أو جهة رسمية",
        englishTitle = "Impersonation & Fake Identity",
        arabicSub = "انتحال حسابات أفراد، بنوك، علامات تجارية، أو دعم فني وهمي",
        recommendedEmail = "abuse@telegram.org",
        recommendedSubjectPrefix = "[IMPERSONATION REPORT]",
        defaultSeverity = ReportSeverity.HIGH,
        useNoToScamBot = true,
        tosReference = "Telegram Impersonation & Verified Identity Policy"
    ),
    PRIVACY_DOXXING(
        arabicTitle = "تشهير وابتزاز وانتهاك خصوصية",
        englishTitle = "Doxxing, Extortion & Personal Data Leak",
        arabicSub = "نشر صور شخصية أو أرقام هواتف أو وثائق خاصة دون إذن أو ابتزاز",
        recommendedEmail = "abuse@telegram.org",
        recommendedSubjectPrefix = "[URGENT PRIVACY / DOXXING]",
        defaultSeverity = ReportSeverity.CRITICAL,
        useNoToScamBot = false,
        tosReference = "Telegram Privacy Policy & Non-Consensual Content Rules"
    ),
    VIOLENCE_EXTREMISM(
        arabicTitle = "عنف، تطرف، أو تحريض",
        englishTitle = "Violence, Extremism & Terrorism",
        arabicSub = "التحريض على العنف، الجماعات المتطرفة، أو التهديد المباشر بالأذى",
        recommendedEmail = "abuse@telegram.org",
        recommendedSubjectPrefix = "[URGENT VIOLENCE / EXTREMISM]",
        defaultSeverity = ReportSeverity.CRITICAL,
        useNoToScamBot = false,
        tosReference = "Telegram Terms of Service - Zero Tolerance on Public Violence"
    ),
    CHILD_SAFETY(
        arabicTitle = "استغلال أو إيذاء القاصرين",
        englishTitle = "Child Safety & Exploitation (CSAE)",
        arabicSub = "أي محتوى يهدد سلامة الأطفال أو يستغل القاصرين بأي شكل",
        recommendedEmail = "stopCA@telegram.org",
        recommendedSubjectPrefix = "[CRITICAL CHILD SAFETY REPORT]",
        defaultSeverity = ReportSeverity.CRITICAL,
        useNoToScamBot = false,
        tosReference = "Telegram Child Safety Zero-Tolerance Directive"
    ),
    MALWARE_PHISHING(
        arabicTitle = "برمجيات خبيثة وتصيد حسابات",
        englishTitle = "Malware, APK Trojans & Phishing Links",
        arabicSub = "ملفات APK ملغومة، روابط سرقة جلسات تيليجرام، أو اختراق",
        recommendedEmail = "security@telegram.org",
        recommendedSubjectPrefix = "[PHISHING & MALWARE ALERT]",
        defaultSeverity = ReportSeverity.HIGH,
        useNoToScamBot = true,
        tosReference = "Telegram Security & Anti-Malware Policy"
    ),
    COPYRIGHT_DMCA(
        arabicTitle = "انتهاك حقوق ملكية فكرية (DMCA)",
        englishTitle = "Copyright Infringement (DMCA)",
        arabicSub = "قرصنة دورات، كتب، أفلام، أو محتوى محمي بحقوق الطبع والنشر",
        recommendedEmail = "dmca@telegram.org",
        recommendedSubjectPrefix = "[DMCA TAKEDOWN NOTICE]",
        defaultSeverity = ReportSeverity.MEDIUM,
        useNoToScamBot = false,
        tosReference = "Telegram DMCA & Intellectual Property Policy"
    ),
    ILLEGAL_GOODS(
        arabicTitle = "تجارة مواد ممنوعة أو غير قانونية",
        englishTitle = "Illegal Goods, Counterfeit & Contraband",
        arabicSub = "بيع مواد محظورة، بطاقات مسروقة، أو وثائق مزورة",
        recommendedEmail = "abuse@telegram.org",
        recommendedSubjectPrefix = "[ILLEGAL GOODS REPORT]",
        defaultSeverity = ReportSeverity.HIGH,
        useNoToScamBot = false,
        tosReference = "Telegram Terms of Service - Prohibited Illegal Activities"
    );

    companion object {
        fun fromRaw(raw: String?): ViolationCategory =
            entries.firstOrNull { it.name == raw } ?: SCAM_FRAUD
    }
}

enum class ReportSeverity(val arabicLabel: String, val englishLabel: String) {
    CRITICAL("حرج وعاجل جداً", "CRITICAL"),
    HIGH("خطورة عالية", "HIGH"),
    MEDIUM("متوسط", "MEDIUM");

    companion object {
        fun fromRaw(raw: String?): ReportSeverity =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

enum class ReportStatus(val arabicLabel: String) {
    DRAFT("مسودة جاهزة"),
    SUBMITTED("تم تقديم البلاغ"),
    RESOLVED("تم حظر/إزالة المحتوى");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class TelegramReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUrl: String = "",
    val entityHandle: String = "",
    val linkType: String = TelegramLinkType.PUBLIC_ENTITY.name,
    val violationCategory: String = ViolationCategory.SCAM_FRAUD.name,
    val severity: String = ReportSeverity.HIGH.name,
    val status: String = ReportStatus.SUBMITTED.name,
    val evidenceNotes: String = "",
    val generatedStatement: String = "",
    val submissionChannels: String = "IN_APP",
    val reportCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedLinkType: TelegramLinkType
        get() = TelegramLinkType.fromRaw(linkType)

    val parsedCategory: ViolationCategory
        get() = ViolationCategory.fromRaw(violationCategory)

    val parsedSeverity: ReportSeverity
        get() = ReportSeverity.fromRaw(severity)

    val parsedStatus: ReportStatus
        get() = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class CustomTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val violationCategory: String = ViolationCategory.SCAM_FRAUD.name,
    val bodyText: String = "",
    val targetEmail: String = "abuse@telegram.org",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ViolationCategory
        get() = ViolationCategory.fromRaw(violationCategory)
}

data class ParsedTelegramTarget(
    val rawInput: String,
    val normalizedHttpsUrl: String,
    val telegramDeepLinkUri: String,
    val entityHandle: String,
    val messageId: String?,
    val inviteHash: String?,
    val linkType: TelegramLinkType,
    val isValidTelegramTarget: Boolean
)
