package com.example

import com.example.data.ReportSeverity
import com.example.data.TelegramLinkParser
import com.example.data.TelegramLinkType
import com.example.data.ViolationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun parseSharedTelegramPostUrl_extractsHandleAndMessageId() {
        val shared = "شاهد هذه القناة المشبوهة https://t.me/crypto_scam_channel/512 فوراً"
        val parsed = TelegramLinkParser.parseSharedTextOrUrl(shared)

        assertTrue(parsed.isValidTelegramTarget)
        assertEquals("https://t.me/crypto_scam_channel/512", parsed.normalizedHttpsUrl)
        assertEquals("tg://resolve?domain=crypto_scam_channel&post=512", parsed.telegramDeepLinkUri)
        assertEquals("@crypto_scam_channel", parsed.entityHandle)
        assertEquals("512", parsed.messageId)
        assertEquals(TelegramLinkType.MESSAGE_POST, parsed.linkType)
    }

    @Test
    fun parsePrivateInviteLink_extractsInviteHash() {
        val parsed = TelegramLinkParser.parseSharedTextOrUrl("https://t.me/+XyZ987AbC")

        assertTrue(parsed.isValidTelegramTarget)
        assertEquals("https://t.me/+XyZ987AbC", parsed.normalizedHttpsUrl)
        assertEquals("tg://join?invite=XyZ987AbC", parsed.telegramDeepLinkUri)
        assertEquals("XyZ987AbC", parsed.inviteHash)
        assertEquals(TelegramLinkType.PRIVATE_INVITE, parsed.linkType)
    }

    @Test
    fun generateFormalAbuseStatement_containsBilingualReportDetails() {
        val parsed = TelegramLinkParser.parseSharedTextOrUrl("https://t.me/fake_bank_support_bot")
        val statement = TelegramLinkParser.generateFormalAbuseStatement(
            parsedTarget = parsed,
            category = ViolationCategory.IMPERSONATION,
            severity = ReportSeverity.HIGH,
            evidenceNotes = "Impersonates bank customer support and asks for OTP codes."
        )

        assertTrue(statement.contains("https://t.me/fake_bank_support_bot"))
        assertTrue(statement.contains("@fake_bank_support_bot"))
        assertTrue(statement.contains("Impersonates bank customer support"))
    }
}
