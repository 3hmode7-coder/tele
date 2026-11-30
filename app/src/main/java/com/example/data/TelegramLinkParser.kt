package com.example.data

object TelegramLinkParser {

    // Matches t.me, telegram.me, telegram.dog, tg://resolve, or @username anywhere in shared text
    private val URL_REGEX = Regex(
        """(?:https?://)?(?:www\.)?(?:t\.me|telegram\.me|telegram\.dog)/([^\s"<>]+)""",
        RegexOption.IGNORE_CASE
    )
    private val TG_RESOLVE_REGEX = Regex(
        """tg://resolve\?domain=([a-zA-Z0-9_]+)(?:&post=(\d+))?""",
        RegexOption.IGNORE_CASE
    )
    private val TG_JOIN_REGEX = Regex(
        """tg://join\?invite=([a-zA-Z0-9_\-]+)""",
        RegexOption.IGNORE_CASE
    )
    private val HANDLE_REGEX = Regex("""@([a-zA-Z0-9_]{4,32})""")

    fun parseSharedTextOrUrl(input: String): ParsedTelegramTarget {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ParsedTelegramTarget(
                rawInput = "",
                normalizedHttpsUrl = "",
                telegramDeepLinkUri = "tg://",
                entityHandle = "",
                messageId = null,
                inviteHash = null,
                linkType = TelegramLinkType.PUBLIC_ENTITY,
                isValidTelegramTarget = false
            )
        }

        // 1. Check tg://join?invite=...
        TG_JOIN_REGEX.find(trimmed)?.let { match ->
            val hash = match.groupValues[1]
            return ParsedTelegramTarget(
                rawInput = trimmed,
                normalizedHttpsUrl = "https://t.me/+$hash",
                telegramDeepLinkUri = "tg://join?invite=$hash",
                entityHandle = "invite:+$hash",
                messageId = null,
                inviteHash = hash,
                linkType = TelegramLinkType.PRIVATE_INVITE,
                isValidTelegramTarget = true
            )
        }

        // 2. Check tg://resolve?domain=...
        TG_RESOLVE_REGEX.find(trimmed)?.let { match ->
            val domain = match.groupValues[1]
            val postId = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
            val isBot = domain.endsWith("bot", ignoreCase = true)
            val linkType = when {
                postId != null -> TelegramLinkType.MESSAGE_POST
                isBot -> TelegramLinkType.BOT
                else -> TelegramLinkType.PUBLIC_ENTITY
            }
            val httpsUrl = if (postId != null) "https://t.me/$domain/$postId" else "https://t.me/$domain"
            val tgUri = if (postId != null) "tg://resolve?domain=$domain&post=$postId" else "tg://resolve?domain=$domain"
            return ParsedTelegramTarget(
                rawInput = trimmed,
                normalizedHttpsUrl = httpsUrl,
                telegramDeepLinkUri = tgUri,
                entityHandle = "@$domain",
                messageId = postId,
                inviteHash = null,
                linkType = linkType,
                isValidTelegramTarget = true
            )
        }

        // 3. Check https://t.me/... or t.me/...
        URL_REGEX.find(trimmed)?.let { match ->
            val path = match.groupValues[1].trimEnd('/', '.', ',', ')', ']')
            // Private invite link: t.me/+HASH or t.me/joinchat/HASH
            if (path.startsWith("+")) {
                val hash = path.removePrefix("+").substringBefore("/")
                return ParsedTelegramTarget(
                    rawInput = trimmed,
                    normalizedHttpsUrl = "https://t.me/+$hash",
                    telegramDeepLinkUri = "tg://join?invite=$hash",
                    entityHandle = "invite:+$hash",
                    messageId = null,
                    inviteHash = hash,
                    linkType = TelegramLinkType.PRIVATE_INVITE,
                    isValidTelegramTarget = hash.isNotBlank()
                )
            }
            if (path.startsWith("joinchat/", ignoreCase = true)) {
                val hash = path.substringAfter("/").substringBefore("/")
                return ParsedTelegramTarget(
                    rawInput = trimmed,
                    normalizedHttpsUrl = "https://t.me/joinchat/$hash",
                    telegramDeepLinkUri = "tg://join?invite=$hash",
                    entityHandle = "invite:$hash",
                    messageId = null,
                    inviteHash = hash,
                    linkType = TelegramLinkType.PRIVATE_INVITE,
                    isValidTelegramTarget = hash.isNotBlank()
                )
            }
            // Private channel post link: t.me/c/123456789/45
            if (path.startsWith("c/")) {
                val segments = path.split("/")
                val channelId = segments.getOrNull(1) ?: ""
                val msgId = segments.getOrNull(2)
                return ParsedTelegramTarget(
                    rawInput = trimmed,
                    normalizedHttpsUrl = "https://t.me/$path",
                    telegramDeepLinkUri = "https://t.me/$path",
                    entityHandle = "channel_id:$channelId",
                    messageId = msgId,
                    inviteHash = null,
                    linkType = TelegramLinkType.MESSAGE_POST,
                    isValidTelegramTarget = channelId.isNotBlank()
                )
            }

            // Standard public entity or post: t.me/username or t.me/username/123
            val cleanPath = path.substringBefore("?")
            val segments = cleanPath.split("/").filter { it.isNotBlank() }
            val username = segments.firstOrNull()?.removePrefix("@") ?: ""
            val msgId = segments.getOrNull(1)?.takeIf { it.all(Char::isDigit) }
            val isBot = username.endsWith("bot", ignoreCase = true)
            val linkType = when {
                msgId != null -> TelegramLinkType.MESSAGE_POST
                isBot -> TelegramLinkType.BOT
                else -> TelegramLinkType.PUBLIC_ENTITY
            }
            val httpsUrl = if (msgId != null) "https://t.me/$username/$msgId" else "https://t.me/$username"
            val tgUri = if (msgId != null) "tg://resolve?domain=$username&post=$msgId" else "tg://resolve?domain=$username"
            return ParsedTelegramTarget(
                rawInput = trimmed,
                normalizedHttpsUrl = httpsUrl,
                telegramDeepLinkUri = tgUri,
                entityHandle = "@$username",
                messageId = msgId,
                inviteHash = null,
                linkType = linkType,
                isValidTelegramTarget = username.length >= 3
            )
        }

        // 4. Check @username handle
        HANDLE_REGEX.find(trimmed)?.let { match ->
            val username = match.groupValues[1]
            val isBot = username.endsWith("bot", ignoreCase = true)
            return ParsedTelegramTarget(
                rawInput = trimmed,
                normalizedHttpsUrl = "https://t.me/$username",
                telegramDeepLinkUri = "tg://resolve?domain=$username",
                entityHandle = "@$username",
                messageId = null,
                inviteHash = null,
                linkType = if (isBot) TelegramLinkType.BOT else TelegramLinkType.PUBLIC_ENTITY,
                isValidTelegramTarget = true
            )
        }

        // 5. Fallback if user typed a bare username without @ or t.me/
        val bareUsername = trimmed.removePrefix("@").trim()
        if (bareUsername.matches(Regex("^[a-zA-Z0-9_]{4,32}$"))) {
            val isBot = bareUsername.endsWith("bot", ignoreCase = true)
            return ParsedTelegramTarget(
                rawInput = trimmed,
                normalizedHttpsUrl = "https://t.me/$bareUsername",
                telegramDeepLinkUri = "tg://resolve?domain=$bareUsername",
                entityHandle = "@$bareUsername",
                messageId = null,
                inviteHash = null,
                linkType = if (isBot) TelegramLinkType.BOT else TelegramLinkType.PUBLIC_ENTITY,
                isValidTelegramTarget = true
            )
        }

        return ParsedTelegramTarget(
            rawInput = trimmed,
            normalizedHttpsUrl = trimmed.take(500),
            telegramDeepLinkUri = trimmed,
            entityHandle = trimmed.take(60),
            messageId = null,
            inviteHash = null,
            linkType = TelegramLinkType.PUBLIC_ENTITY,
            isValidTelegramTarget = false
        )
    }

    /**
     * Generates a formal bilingual (English + Arabic) abuse report statement
     * ready to be sent to Telegram's moderation team, @notoscam bot, or official abuse emails.
     */
    fun generateFormalAbuseStatement(
        parsedTarget: ParsedTelegramTarget,
        category: ViolationCategory,
        severity: ReportSeverity,
        evidenceNotes: String,
        customTemplateBody: String? = null
    ): String {
        val cleanUrl = parsedTarget.normalizedHttpsUrl.ifBlank { parsedTarget.rawInput }
        val cleanHandle = parsedTarget.entityHandle.ifBlank { "N/A" }
        val cleanNotes = evidenceNotes.trim().ifBlank {
            "This entity actively distributes violating content in breach of ${category.tosReference}."
        }

        if (!customTemplateBody.isNullOrBlank()) {
            return customTemplateBody
                .replace("{URL}", cleanUrl)
                .replace("{HANDLE}", cleanHandle)
                .replace("{CATEGORY}", "${category.englishTitle} (${category.arabicTitle})")
                .replace("{NOTES}", cleanNotes)
                .take(3900)
        }

        val postLineEn = if (parsedTarget.messageId != null) {
            "\n- Direct Message/Post ID: #${parsedTarget.messageId}"
        } else ""

        val inviteLineEn = if (parsedTarget.inviteHash != null) {
            "\n- Private Invite Hash: ${parsedTarget.inviteHash}"
        } else ""

        return buildString {
            appendLine("${category.recommendedSubjectPrefix} Formal Abuse & Terms of Service Violation Report")
            appendLine("==================================================")
            appendLine("1. TARGET ENTITY DETAILS:")
            appendLine("- Target URL: $cleanUrl")
            appendLine("- Entity Identifier / Handle: $cleanHandle")
            append("- Entity Type: ${parsedTarget.linkType.englishLabel} (${parsedTarget.linkType.arabicLabel})")
            append(postLineEn)
            appendLine(inviteLineEn)
            appendLine()
            appendLine("2. VIOLATION CLASSIFICATION:")
            appendLine("- Violation Category: ${category.englishTitle} / ${category.arabicTitle}")
            appendLine("- Severity Level: ${severity.englishLabel} (${severity.arabicLabel})")
            appendLine("- Violated Policy: ${category.tosReference}")
            appendLine()
            appendLine("3. EVIDENCE & CONTEXT (تفاصيل المخالفة والأدلة):")
            appendLine(cleanNotes)
            appendLine()
            appendLine("4. REQUESTED ACTION:")
            appendLine("We kindly request the Telegram Trust & Safety / Abuse Moderation Team to investigate the above link/entity and take immediate enforcement action (content removal / channel suspension) in accordance with Telegram's Terms of Service.")
            appendLine("---")
            append("نرجو من فريق الأمان في تيليجرام مراجعة هذا الرابط المخالف واتخاذ الإجراء اللازم لإيقاف الحساب أو المحتوى المنتهك للسياسات.")
        }.take(3900)
    }

    fun getBuiltInTemplates(): List<BuiltInTemplatePreset> = listOf(
        BuiltInTemplatePreset(
            id = "preset_scam_crypto",
            title = "بلاغ نصب مالي واستثمار وهمي (@notoscam)",
            category = ViolationCategory.SCAM_FRAUD,
            targetEmail = "abuse@telegram.org",
            bodyText = """
[SCAM & FRAUD REPORT]
Target Link: {URL}
Account/Channel Handle: {HANDLE}
Category: {CATEGORY}

Hello Telegram Anti-Scam Team (@notoscam),
This channel/account is operating a fraudulent financial scheme, deceiving users into transferring money/cryptocurrency under false promises.
Additional Evidence:
{NOTES}

Please mark this entity with a [SCAM] badge or suspend it immediately to protect Telegram users.
---
بلاغ احتيال مالي: يقوم هذا الحساب/القناة بالنصب المالي واستدراج المستخدمين، نرجو حظره أو وضع علامة SCAM عليه.
            """.trimIndent()
        ),
        BuiltInTemplatePreset(
            id = "preset_impersonation",
            title = "بلاغ انتحال شخصية أو علامة تجارية",
            category = ViolationCategory.IMPERSONATION,
            targetEmail = "abuse@telegram.org",
            bodyText = """
[IMPERSONATION REPORT]
Impersonating Link: {URL}
Impersonator Handle: {HANDLE}

Hello Telegram Support & @notoscam,
The reported entity ({URL}) is deliberately impersonating an official person/brand to mislead users and solicit sensitive information.
Context & Proof:
{NOTES}

We request immediate removal of the impersonating account/channel.
---
بلاغ انتحال هوية: ينتحل هذا الحساب صفة شخصية أو جهة رسمية لتضليل المستخدمين.
            """.trimIndent()
        ),
        BuiltInTemplatePreset(
            id = "preset_doxxing_extortion",
            title = "بلاغ ابتزاز وتشهير ونشر بيانات شخصية",
            category = ViolationCategory.PRIVACY_DOXXING,
            targetEmail = "abuse@telegram.org",
            bodyText = """
[URGENT PRIVACY & DOXXING VIOLATION]
Violating Link / Post: {URL}
Channel/Account Handle: {HANDLE}

Urgent Notice to Telegram Abuse Team,
The link above publishes private personal information (non-consensual photos, phone numbers, identity documents, or extortion threats) without consent, directly violating Telegram's Privacy Policy.
Details:
{NOTES}

Please remove the violating post/channel urgently.
---
بلاغ عاجل عن انتهاك خصوصية وتشهير وابتزاز عبر نشر بيانات وصور خاصة دون إذن.
            """.trimIndent()
        ),
        BuiltInTemplatePreset(
            id = "preset_malware_phishing",
            title = "بلاغ روابط تصيّد وبرمجيات خبيثة (APK)",
            category = ViolationCategory.MALWARE_PHISHING,
            targetEmail = "security@telegram.org",
            bodyText = """
[PHISHING & MALWARE ALERT]
Malicious Link: {URL}
Source Handle: {HANDLE}

Hello Telegram Security & Abuse Team,
This link distributes credential-harvesting phishing pages / trojan APK files designed to hijack Telegram accounts and user devices.
Technical Notes:
{NOTES}

Please block this link and terminate the distributing channel/bot immediately.
---
بلاغ أمني: ينشر هذا الرابط ملفات خبيثة أو صفحات تصيّد لسرقة حسابات تيليجرام.
            """.trimIndent()
        ),
        BuiltInTemplatePreset(
            id = "preset_child_safety",
            title = "بلاغ عاجل لحماية القاصرين (stopCA)",
            category = ViolationCategory.CHILD_SAFETY,
            targetEmail = "stopCA@telegram.org",
            bodyText = """
[CRITICAL CHILD SAFETY REPORT]
Violating URL: {URL}
Entity Handle: {HANDLE}

To Telegram Child Safety Team (stopCA@telegram.org),
We are reporting severe child safety / exploitation violations at {URL}.
Additional details:
{NOTES}

Immediate takedown and account termination requested under Telegram's Zero-Tolerance policy.
            """.trimIndent()
        ),
        BuiltInTemplatePreset(
            id = "preset_dmca",
            title = "إشعار انتهاك حقوق ملكية فكرية (DMCA)",
            category = ViolationCategory.COPYRIGHT_DMCA,
            targetEmail = "dmca@telegram.org",
            bodyText = """
[DMCA COPYRIGHT INFRINGEMENT NOTICE]
Infringing Telegram Link: {URL}
Channel Handle: {HANDLE}

To Telegram DMCA Agent (dmca@telegram.org),
The content hosted at {URL} infringes upon copyrighted material without authorization from the rights holder.
Description of Copyrighted Work & Infringement:
{NOTES}

I have a good faith belief that the use of the material in the manner complained of is not authorized by the copyright owner, its agent, or the law. Please remove or disable access to this content.
            """.trimIndent()
        )
    )
}

data class BuiltInTemplatePreset(
    val id: String,
    val title: String,
    val category: ViolationCategory,
    val targetEmail: String,
    val bodyText: String
)
