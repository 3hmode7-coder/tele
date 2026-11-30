package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInTemplatePreset
import com.example.data.CustomTemplate
import com.example.data.ViolationCategory
import com.example.ui.theme.CrimsonAlert

@Composable
fun TemplatesScreen(
    builtInTemplates: List<BuiltInTemplatePreset>,
    customTemplatesState: UiState<List<CustomTemplate>>,
    onUseTemplateInInspector: (title: String, category: ViolationCategory, bodyText: String) -> Unit,
    onCreateCustomTemplate: (title: String, category: ViolationCategory, bodyText: String, targetEmail: String, onDone: () -> Unit) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(ViolationCategory.SCAM_FRAUD) }
    var newEmail by remember { mutableStateOf(ViolationCategory.SCAM_FRAUD.recommendedEmail) }
    var newBody by remember {
        mutableStateOf(
            "Hello Telegram Abuse Team,\nI am reporting the link {URL} ({HANDLE}) for violating Telegram Terms of Service ({CATEGORY}).\nAdditional details:\n{NOTES}\nPlease investigate and take appropriate action."
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مكتبة قوالب البلاغات المعتمدة",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "قوالب ثنائية اللغة جاهزة للإرسال الفوري إلى فريق أمان تيليجرام",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = { showCreateForm = !showCreateForm },
                    modifier = Modifier.testTag("toggle_new_template_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("قالب جديد")
                }
            }
        }

        // Collapsible Form to Create Custom Cloud Template
        item {
            AnimatedVisibility(visible = showCreateForm) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(18.dp)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "إنشاء قالب بلاغ مخصص (يُحفظ في حسابك السحابي)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("عنوان القالب") },
                            placeholder = { Text("مثال: بلاغ قنوات تسريب الاختبارات") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_template_title_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ViolationCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = newCategory == cat,
                                    onClick = {
                                        newCategory = cat
                                        newEmail = cat.recommendedEmail
                                    },
                                    label = { Text(cat.arabicTitle) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newEmail,
                            onValueChange = { newEmail = it },
                            label = { Text("البريد الرسمي المستهدف") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = newBody,
                            onValueChange = { newBody = it },
                            label = { Text("نص القالب (استخدم {URL} و {HANDLE} و {NOTES})") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_template_body_input"),
                            minLines = 4,
                            maxLines = 7,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { showCreateForm = false },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("إلغاء")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onCreateCustomTemplate(
                                        newTitle,
                                        newCategory,
                                        newBody,
                                        newEmail
                                    ) {
                                        newTitle = ""
                                        showCreateForm = false
                                    }
                                },
                                modifier = Modifier.testTag("save_custom_template_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("حفظ القالب")
                            }
                        }
                    }
                }
            }
        }

        // User's Custom Saved Templates Section
        if (customTemplatesState is UiState.Success && customTemplatesState.data.isNotEmpty()) {
            item {
                Text(
                    text = "قوالبي المخصصة (${customTemplatesState.data.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(customTemplatesState.data, key = { "custom_${it.id}" }) { tpl ->
                TemplatePresetCard(
                    title = tpl.title,
                    category = tpl.parsedCategory,
                    targetEmail = tpl.targetEmail,
                    bodyText = tpl.bodyText,
                    isCustom = true,
                    onApply = {
                        onUseTemplateInInspector(tpl.title, tpl.parsedCategory, tpl.bodyText)
                    },
                    onCopy = {
                        TelegramIntentDispatcher.copyTextToClipboard(context, tpl.title, tpl.bodyText)
                    },
                    onDelete = { onDeleteCustomTemplate(tpl.id) }
                )
            }
        }

        item {
            Text(
                text = "القوالب الرسمية المعتمدة (${builtInTemplates.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        items(builtInTemplates, key = { it.id }) { preset ->
            TemplatePresetCard(
                title = preset.title,
                category = preset.category,
                targetEmail = preset.targetEmail,
                bodyText = preset.bodyText,
                isCustom = false,
                onApply = {
                    onUseTemplateInInspector(preset.title, preset.category, preset.bodyText)
                },
                onCopy = {
                    TelegramIntentDispatcher.copyTextToClipboard(context, preset.title, preset.bodyText)
                },
                onDelete = null
            )
        }
    }
}

@Composable
private fun TemplatePresetCard(
    title: String,
    category: ViolationCategory,
    targetEmail: String,
    bodyText: String,
    isCustom: Boolean,
    onApply: () -> Unit,
    onCopy: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${category.arabicTitle} • $targetEmail",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (isCustom && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف القالب",
                            tint = CrimsonAlert
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(10.dp)
            ) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onApply,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استخدام في فاحص الروابط")
                }

                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ")
                }
            }
        }
    }
}

@Composable
fun ChannelsGuideScreen(
    currentStatement: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        RoundedCornerShape(20.dp)
                    ),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "كيف تعمل إضافة TeleReport مع تيليجرام؟",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "1. من داخل تطبيق تيليجرام، اضغط مطولاً على أي رسالة أو رابط قناة مخالفة ثم اختر (مشاركة / Share).\n" +
                            "2. اختر أيقونة (TeleReport) من قائمة مشاركة أندرويد.\n" +
                            "3. سيقوم التطبيق تلقائياً باستخراج المعرّف ورقم المنشور وتجهيز نص البلاغ الرسمي باللغتين العربية والإنجليزية.\n" +
                            "4. اضغط على قناة الإبلاغ المناسبة لإرسال البلاغ وتوثيقه في سجلك السحابي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            Text(
                text = "قنوات وبوتات الإبلاغ الرسمية المعتمدة في تيليجرام",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            OfficialChannelCard(
                title = "بوت مكافحة الاحتيال والانتحال (@notoscam)",
                subtitle = "الحساب الرسمي الموثق في تيليجرام للإبلاغ عن قنوات النصب المالي وانتحال الشخصية",
                badgeText = "بوت رسمي موثق",
                actionLabel = "فتح @notoscam في تيليجرام",
                onAction = {
                    TelegramIntentDispatcher.openOfficialTelegramBot(
                        context = context,
                        botUsername = "notoscam",
                        statement = currentStatement
                    )
                }
            )
        }

        item {
            OfficialChannelCard(
                title = "فريق مكافحة الإساءة والمحتوى المخالف (abuse@telegram.org)",
                subtitle = "البريد الرسمي المباشر للإبلاغ عن القنوات المخالفة، الابتزاز، التشهير، التطرف، والمواد الممنوعة",
                badgeText = "البريد الرئيسي للأمان",
                actionLabel = "مراسلة abuse@telegram.org",
                onAction = {
                    TelegramIntentDispatcher.dispatchOfficialAbuseEmail(
                        context = context,
                        category = ViolationCategory.SCAM_FRAUD,
                        parsedTarget = com.example.data.TelegramLinkParser.parseSharedTextOrUrl("https://t.me"),
                        statement = currentStatement,
                        overrideEmail = "abuse@telegram.org"
                    )
                }
            )
        }

        item {
            OfficialChannelCard(
                title = "وحدة حماية الطفل والقاصرين (stopCA@telegram.org)",
                subtitle = "قناة الطوارئ المخصصة للإبلاغ الفوري عن أي محتوى يمس سلامة الأطفال أو يستغل القاصرين",
                badgeText = "أولوية قصوى 24/7",
                actionLabel = "مراسلة stopCA@telegram.org",
                onAction = {
                    TelegramIntentDispatcher.dispatchOfficialAbuseEmail(
                        context = context,
                        category = ViolationCategory.CHILD_SAFETY,
                        parsedTarget = com.example.data.TelegramLinkParser.parseSharedTextOrUrl("https://t.me"),
                        statement = currentStatement,
                        overrideEmail = "stopCA@telegram.org"
                    )
                }
            )
        }

        item {
            OfficialChannelCard(
                title = "قسم حقوق الملكية الفكرية (dmca@telegram.org)",
                subtitle = "مخصص لأصحاب الحقوق للإبلاغ عن القنوات التي تنشر محتوى محمي بحقوق الطبع والنشر دون إذن",
                badgeText = "DMCA Takedown",
                actionLabel = "مراسلة dmca@telegram.org",
                onAction = {
                    TelegramIntentDispatcher.dispatchOfficialAbuseEmail(
                        context = context,
                        category = ViolationCategory.COPYRIGHT_DMCA,
                        parsedTarget = com.example.data.TelegramLinkParser.parseSharedTextOrUrl("https://t.me"),
                        statement = currentStatement,
                        overrideEmail = "dmca@telegram.org"
                    )
                }
            )
        }

        item {
            OfficialChannelCard(
                title = "فريق الثغرات والبرمجيات الخبيثة (security@telegram.org)",
                subtitle = "للإبلاغ عن صفحات التصيّد الاحتيالي (Phishing) والملفات التنفيذية الملغومة (Trojan APKs)",
                badgeText = "الأمن السيبراني",
                actionLabel = "مراسلة security@telegram.org",
                onAction = {
                    TelegramIntentDispatcher.dispatchOfficialAbuseEmail(
                        context = context,
                        category = ViolationCategory.MALWARE_PHISHING,
                        parsedTarget = com.example.data.TelegramLinkParser.parseSharedTextOrUrl("https://t.me"),
                        statement = currentStatement,
                        overrideEmail = "security@telegram.org"
                    )
                }
            )
        }

        item {
            OfficialChannelCard(
                title = "بوابة دعم تيليجرام عبر الويب (telegram.org/support)",
                subtitle = "نموذج التواصل الرسمي عبر الويب لرفع الشكاوى والبلاغات الموثقة مباشرة لإدارة تيليجرام",
                badgeText = "بوابة الويب",
                actionLabel = "فتح بوابة الدعم ونسخ البلاغ",
                onAction = {
                    TelegramIntentDispatcher.openTelegramSupportPortal(
                        context = context,
                        statement = currentStatement
                    )
                }
            )
        }
    }
}

@Composable
private fun OfficialChannelCard(
    title: String,
    subtitle: String,
    badgeText: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
