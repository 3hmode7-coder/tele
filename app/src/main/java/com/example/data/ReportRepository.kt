package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class ReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Secondary convenience constructor resolving the provisioned custom database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً لحفظ أو مزامنة البلاغات.")
    }

    fun observeReports(userId: String): Flow<List<TelegramReport>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/reports"
        emitAll(
            db.collection("users").document(userId).collection("reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TelegramReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomTemplates(userId: String): Flow<List<CustomTemplate>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/templates"
        emitAll(
            db.collection("users").document(userId).collection("templates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createReport(
        targetUrl: String,
        entityHandle: String,
        linkType: TelegramLinkType,
        violationCategory: ViolationCategory,
        severity: ReportSeverity,
        status: ReportStatus,
        evidenceNotes: String,
        generatedStatement: String,
        submissionChannels: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports"
        return try {
            val uid = requireUserId()
            val cleanUrl = targetUrl.trim().take(500)
            val cleanHandle = entityHandle.trim().ifBlank { "@unknown" }.take(120)
            val cleanNotes = evidenceNotes.trim().take(2000)
            val cleanStatement = generatedStatement.trim().take(4000)
            val cleanChannels = submissionChannels.trim().ifBlank { "IN_APP" }.take(200)

            require(cleanUrl.length >= 5) { "الرابط المدخل قصير جداً (يجب أن يكون 5 أحرف على الأقل)." }
            require(cleanStatement.length >= 10) { "نص البلاغ قصير جداً." }

            val docRef = db.collection("users").document(uid).collection("reports").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "targetUrl" to cleanUrl,
                "entityHandle" to cleanHandle,
                "linkType" to linkType.name,
                "violationCategory" to violationCategory.name,
                "severity" to severity.name,
                "status" to status.name,
                "evidenceNotes" to cleanNotes,
                "generatedStatement" to cleanStatement,
                "submissionChannels" to cleanChannels,
                "reportCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatusAndCount(
        reportId: String,
        newStatus: ReportStatus,
        newCount: Long,
        newChannels: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "معرّف البلاغ غير صالح." }
            val safeCount = newCount.coerceIn(1L, 1000L)
            val safeChannels = newChannels.trim().take(200)
            val docRef = db.collection("users").document(uid).collection("reports").document(reportId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "reportCount" to safeCount,
                    "submissionChannels" to safeChannels,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "معرّف البلاغ غير صالح." }
            val docRef = db.collection("users").document(uid).collection("reports").document(reportId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCustomTemplate(
        title: String,
        violationCategory: ViolationCategory,
        bodyText: String,
        targetEmail: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanBody = bodyText.trim().take(3000)
            val cleanEmail = targetEmail.trim().ifBlank { "abuse@telegram.org" }.take(120)

            require(cleanTitle.length >= 2) { "عنوان القالب يجب أن يكون حرفين على الأقل." }
            require(cleanBody.length >= 10) { "نص القالب يجب أن يكون 10 أحرف على الأقل." }

            val docRef = db.collection("users").document(uid).collection("templates").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "violationCategory" to violationCategory.name,
                "bodyText" to cleanBody,
                "targetEmail" to cleanEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTemplate(templateId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "معرّف القالب غير صالح." }
            val docRef = db.collection("users").document(uid).collection("templates").document(templateId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
