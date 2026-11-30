package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BuiltInTemplatePreset
import com.example.data.CustomTemplate
import com.example.data.ParsedTelegramTarget
import com.example.data.ReportRepository
import com.example.data.ReportSeverity
import com.example.data.ReportStatus
import com.example.data.TelegramLinkParser
import com.example.data.TelegramReport
import com.example.data.ViolationCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class InspectorFormState(
    val rawUrlInput: String = "",
    val parsedTarget: ParsedTelegramTarget = TelegramLinkParser.parseSharedTextOrUrl(""),
    val selectedCategory: ViolationCategory = ViolationCategory.SCAM_FRAUD,
    val selectedSeverity: ReportSeverity = ReportSeverity.HIGH,
    val evidenceNotes: String = "",
    val customTemplateBody: String? = null,
    val selectedTemplateTitle: String? = null,
    val generatedStatement: String = "",
    val isSaving: Boolean = false,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false,
    val receivedViaShareIntent: Boolean = false
)

class ReportViewModel(
    private val repository: ReportRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _formState = MutableStateFlow(InspectorFormState())
    val formState: StateFlow<InspectorFormState> = _formState.asStateFlow()

    private val _trackerFilterStatus = MutableStateFlow<ReportStatus?>(null)
    val trackerFilterStatus: StateFlow<ReportStatus?> = _trackerFilterStatus.asStateFlow()

    private val _trackerSearchQuery = MutableStateFlow("")
    val trackerSearchQuery: StateFlow<String> = _trackerSearchQuery.asStateFlow()

    val builtInTemplates: List<BuiltInTemplatePreset> = TelegramLinkParser.getBuiltInTemplates()

    val reportsState: StateFlow<UiState<List<TelegramReport>>> = repository.observeReports(currentUserId)
        .map<List<TelegramReport>, UiState<List<TelegramReport>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reports", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل سجل البلاغات"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val customTemplatesState: StateFlow<UiState<List<CustomTemplate>>> = repository.observeCustomTemplates(currentUserId)
        .map<List<CustomTemplate>, UiState<List<CustomTemplate>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing custom templates", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل القوالب المخصصة"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        refreshGeneratedStatement()
    }

    fun onUrlInputChanged(newInput: String, fromShareSheet: Boolean = false) {
        val parsed = TelegramLinkParser.parseSharedTextOrUrl(newInput)
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = parsed,
                category = current.selectedCategory,
                severity = current.selectedSeverity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = current.customTemplateBody
            )
            current.copy(
                rawUrlInput = newInput,
                parsedTarget = parsed,
                generatedStatement = stmt,
                receivedViaShareIntent = if (fromShareSheet) true else current.receivedViaShareIntent,
                bannerMessage = if (fromShareSheet && parsed.isValidTelegramTarget) {
                    "تم استلام الرابط من مشاركة تيليجرام بنجاح (${parsed.entityHandle})"
                } else current.bannerMessage,
                isErrorBanner = false
            )
        }
    }

    fun onCategorySelected(category: ViolationCategory) {
        _formState.update { current ->
            val newSeverity = category.defaultSeverity
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = category,
                severity = newSeverity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = current.customTemplateBody
            )
            current.copy(
                selectedCategory = category,
                selectedSeverity = newSeverity,
                generatedStatement = stmt
            )
        }
    }

    fun onSeveritySelected(severity: ReportSeverity) {
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = current.selectedCategory,
                severity = severity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = current.customTemplateBody
            )
            current.copy(
                selectedSeverity = severity,
                generatedStatement = stmt
            )
        }
    }

    fun onEvidenceNotesChanged(notes: String) {
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = current.selectedCategory,
                severity = current.selectedSeverity,
                evidenceNotes = notes,
                customTemplateBody = current.customTemplateBody
            )
            current.copy(
                evidenceNotes = notes,
                generatedStatement = stmt
            )
        }
    }

    fun applyTemplatePreset(title: String, category: ViolationCategory, bodyText: String) {
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = category,
                severity = category.defaultSeverity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = bodyText
            )
            current.copy(
                selectedCategory = category,
                selectedSeverity = category.defaultSeverity,
                customTemplateBody = bodyText,
                selectedTemplateTitle = title,
                generatedStatement = stmt,
                bannerMessage = "تم تطبيق القالب: $title",
                isErrorBanner = false
            )
        }
    }

    fun clearAppliedTemplate() {
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = current.selectedCategory,
                severity = current.selectedSeverity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = null
            )
            current.copy(
                customTemplateBody = null,
                selectedTemplateTitle = null,
                generatedStatement = stmt
            )
        }
    }

    private fun refreshGeneratedStatement() {
        _formState.update { current ->
            val stmt = TelegramLinkParser.generateFormalAbuseStatement(
                parsedTarget = current.parsedTarget,
                category = current.selectedCategory,
                severity = current.selectedSeverity,
                evidenceNotes = current.evidenceNotes,
                customTemplateBody = current.customTemplateBody
            )
            current.copy(generatedStatement = stmt)
        }
    }

    fun dismissBanner() {
        _formState.update { it.copy(bannerMessage = null) }
    }

    fun setTrackerFilterStatus(status: ReportStatus?) {
        _trackerFilterStatus.value = status
    }

    fun setTrackerSearchQuery(query: String) {
        _trackerSearchQuery.value = query
    }

    fun saveCurrentReport(
        channelUsed: String,
        status: ReportStatus = ReportStatus.SUBMITTED,
        onSavedSuccess: () -> Unit = {}
    ) {
        val state = _formState.value
        val targetUrl = state.parsedTarget.normalizedHttpsUrl.ifBlank { state.rawUrlInput.trim() }
        if (targetUrl.length < 5) {
            _formState.update {
                it.copy(
                    bannerMessage = "يرجى إدخال رابط تيليجرام أو معرّف قناة (@username) صالح أولاً.",
                    isErrorBanner = true
                )
            }
            return
        }

        _formState.update { it.copy(isSaving = true, bannerMessage = null) }
        viewModelScope.launch {
            val result = repository.createReport(
                targetUrl = targetUrl,
                entityHandle = state.parsedTarget.entityHandle.ifBlank { targetUrl.take(40) },
                linkType = state.parsedTarget.linkType,
                violationCategory = state.selectedCategory,
                severity = state.selectedSeverity,
                status = status,
                evidenceNotes = state.evidenceNotes,
                generatedStatement = state.generatedStatement,
                submissionChannels = channelUsed
            )
            result.fold(
                onSuccess = {
                    _formState.update {
                        it.copy(
                            isSaving = false,
                            bannerMessage = "تم توثيق البلاغ وحفظه في سجلك السحابي بنجاح.",
                            isErrorBanner = false
                        )
                    }
                    onSavedSuccess()
                },
                onFailure = { err ->
                    _formState.update {
                        it.copy(
                            isSaving = false,
                            bannerMessage = err.localizedMessage ?: "تعذّر حفظ البلاغ في قاعدة البيانات.",
                            isErrorBanner = true
                        )
                    }
                }
            )
        }
    }

    fun updateExistingReportStatus(
        report: TelegramReport,
        newStatus: ReportStatus,
        additionalChannel: String? = null,
        incrementCount: Boolean = false
    ) {
        viewModelScope.launch {
            val existingChannels = report.submissionChannels.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            if (!additionalChannel.isNullOrBlank()) {
                existingChannels.add(additionalChannel)
            }
            val updatedChannels = existingChannels.joinToString(",").ifBlank { "IN_APP" }
            val updatedCount = if (incrementCount) (report.reportCount + 1L).coerceAtMost(1000L) else report.reportCount

            val result = repository.updateReportStatusAndCount(
                reportId = report.id,
                newStatus = newStatus,
                newCount = updatedCount,
                newChannels = updatedChannels
            )
            result.onFailure { err ->
                _formState.update {
                    it.copy(
                        bannerMessage = err.localizedMessage ?: "تعذّر تحديث حالة البلاغ.",
                        isErrorBanner = true
                    )
                }
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            val result = repository.deleteReport(reportId)
            result.onFailure { err ->
                _formState.update {
                    it.copy(
                        bannerMessage = err.localizedMessage ?: "تعذّر حذف البلاغ.",
                        isErrorBanner = true
                    )
                }
            }
        }
    }

    fun createNewCustomTemplate(
        title: String,
        category: ViolationCategory,
        bodyText: String,
        targetEmail: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createCustomTemplate(
                title = title,
                violationCategory = category,
                bodyText = bodyText,
                targetEmail = targetEmail
            )
            result.fold(
                onSuccess = {
                    _formState.update {
                        it.copy(
                            bannerMessage = "تم حفظ القالب المخصص بنجاح.",
                            isErrorBanner = false
                        )
                    }
                    onComplete()
                },
                onFailure = { err ->
                    _formState.update {
                        it.copy(
                            bannerMessage = err.localizedMessage ?: "تعذّر حفظ القالب.",
                            isErrorBanner = true
                        )
                    }
                }
            )
        }
    }

    fun deleteCustomTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteCustomTemplate(templateId)
        }
    }

    companion object {
        private const val TAG = "ReportViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
