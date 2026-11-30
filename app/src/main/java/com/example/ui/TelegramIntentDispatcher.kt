package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.ParsedTelegramTarget
import com.example.data.ViolationCategory

object TelegramIntentDispatcher {

    fun copyTextToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "تم نسخ نص البلاغ الرسمي إلى الحافظة", Toast.LENGTH_SHORT).show()
    }

    fun readClipboardText(context: Context): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val item = clipboard?.primaryClip?.getItemAt(0)
        return item?.coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    }

    /**
     * Copies the formal report statement to clipboard and opens the target link directly in Telegram
     * so the user can tap ⋮ -> Report -> Paste statement immediately.
     */
    fun openTargetInTelegramAndCopyReport(
        context: Context,
        parsedTarget: ParsedTelegramTarget,
        statement: String
    ) {
        copyTextToClipboard(context, "Telegram Violation Report", statement)
        val deepLinkUri = Uri.parse(
            parsedTarget.telegramDeepLinkUri.ifBlank {
                parsedTarget.normalizedHttpsUrl.ifBlank { "https://t.me" }
            }
        )
        val httpsFallbackUri = Uri.parse(
            parsedTarget.normalizedHttpsUrl.ifBlank { "https://t.me" }
        )

        try {
            val tgIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(tgIntent)
        } catch (_: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, httpsFallbackUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "تم نسخ نص البلاغ. افتح تطبيق تيليجرام للصق البلاغ.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Copies the formal report statement and opens Telegram's official @notoscam verification bot
     * (or @TelegramSupport / @ Abuse) directly in Telegram.
     */
    fun openOfficialTelegramBot(
        context: Context,
        botUsername: String,
        statement: String
    ) {
        copyTextToClipboard(context, "Telegram Bot Report", statement)
        val cleanBot = botUsername.removePrefix("@").trim()
        val tgUri = Uri.parse("tg://resolve?domain=$cleanBot")
        val webUri = Uri.parse("https://t.me/$cleanBot")

        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, tgUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, webUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "تم نسخ البلاغ. ابحث عن @$cleanBot في تيليجرام وألصق الرسالة.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Launches an email client pre-filled with the appropriate official Telegram abuse/DMCA/stopCA address,
     * formal subject line, and bilingual report body.
     */
    fun dispatchOfficialAbuseEmail(
        context: Context,
        category: ViolationCategory,
        parsedTarget: ParsedTelegramTarget,
        statement: String,
        overrideEmail: String? = null
    ) {
        val targetEmail = overrideEmail?.takeIf { it.isNotBlank() } ?: category.recommendedEmail
        val handleOrUrl = parsedTarget.entityHandle.ifBlank { parsedTarget.normalizedHttpsUrl }
        val subject = "${category.recommendedSubjectPrefix} Violation Report: $handleOrUrl"

        val mailtoUri = Uri.fromParts("mailto", targetEmail, null)
        val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, statement)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(emailIntent)
        } catch (_: Exception) {
            // Fallback to ACTION_SEND share chooser if no default mailto app is configured
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, "إلى: $targetEmail\nالموضوع: $subject\n\n$statement")
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "إرسال البلاغ عبر البريد أو المشاركة")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                copyTextToClipboard(context, "Email Report", "To: $targetEmail\nSubject: $subject\n\n$statement")
            }
        }
    }

    /**
     * Shares the formal report statement across any app via Android Share Sheet.
     */
    fun shareReportStatement(
        context: Context,
        parsedTarget: ParsedTelegramTarget,
        statement: String
    ) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "بلاغ عن رابط مخالف في تيليجرام: ${parsedTarget.entityHandle}")
                putExtra(Intent.EXTRA_TEXT, statement)
            }
            context.startActivity(
                Intent.createChooser(intent, "مشاركة نص البلاغ").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            copyTextToClipboard(context, "Telegram Report", statement)
        }
    }

    /**
     * Opens Telegram's official Web Support & Abuse portal (telegram.org/support) after copying statement.
     */
    fun openTelegramSupportPortal(
        context: Context,
        statement: String
    ) {
        copyTextToClipboard(context, "Telegram Support Report", statement)
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://telegram.org/support")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "تم نسخ نص البلاغ إلى الحافظة", Toast.LENGTH_SHORT).show()
        }
    }
}
