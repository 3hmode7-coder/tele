package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ReportRepository
import com.example.ui.AuthScreen
import com.example.ui.ChannelsGuideScreen
import com.example.ui.InspectorScreen
import com.example.ui.ReportViewModel
import com.example.ui.TemplatesScreen
import com.example.ui.TrackerScreen
import com.example.ui.signOut
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TeleReportTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    INSPECTOR(
        titleRes = R.string.nav_inspector,
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_tab_inspector"
    ),
    TRACKER(
        titleRes = R.string.nav_tracker,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_tracker"
    ),
    TEMPLATES(
        titleRes = R.string.nav_templates,
        selectedIcon = Icons.Filled.Description,
        unselectedIcon = Icons.Outlined.Description,
        testTag = "nav_tab_templates"
    ),
    GUIDE(
        titleRes = R.string.nav_guide,
        selectedIcon = Icons.Filled.Policy,
        unselectedIcon = Icons.Outlined.Policy,
        testTag = "nav_tab_guide"
    )
}

class MainActivity : ComponentActivity() {

    private val _incomingSharedText = MutableStateFlow<String?>(null)
    val incomingSharedText: StateFlow<String?> = _incomingSharedText.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractSharedLinkFromIntent(intent)

        setContent {
            MyApplicationTheme {
                val sharedText by incomingSharedText.collectAsStateWithLifecycle()
                TeleReportAppRoot(
                    pendingSharedText = sharedText,
                    onConsumeSharedText = { _incomingSharedText.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedLinkFromIntent(intent)
    }

    private fun extractSharedLinkFromIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!shared.isNullOrBlank()) {
                        _incomingSharedText.value = shared.trim()
                    }
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val selectedText = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                if (!selectedText.isNullOrBlank()) {
                    _incomingSharedText.value = selectedText.trim()
                }
            }
        }
    }
}

@Composable
fun TeleReportAppRoot(
    pendingSharedText: String?,
    onConsumeSharedText: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            pendingSharedLink = pendingSharedText,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedMainScaffold(
                currentUserId = uid,
                userEmail = user.email ?: user.displayName ?: "مستخدم موثّق",
                pendingSharedText = pendingSharedText,
                onConsumeSharedText = onConsumeSharedText
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedMainScaffold(
    currentUserId: String,
    userEmail: String,
    pendingSharedText: String?,
    onConsumeSharedText: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ReportViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ReportViewModel(ReportRepository(db), currentUserId)
            }
        }
    )

    var currentTab by rememberSaveable { mutableStateOf(TeleReportTab.INSPECTOR) }

    // Mandatory BackHandler for secondary tabs to return cleanly to the main Inspector tab
    BackHandler(enabled = currentTab != TeleReportTab.INSPECTOR) {
        currentTab = TeleReportTab.INSPECTOR
    }

    // Automatically forward any shared link received from Telegram Share Sheet into the Inspector
    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            viewModel.onUrlInputChanged(pendingSharedText, fromShareSheet = true)
            currentTab = TeleReportTab.INSPECTOR
            onConsumeSharedText()
        }
    }

    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val customTemplatesState by viewModel.customTemplatesState.collectAsStateWithLifecycle()
    val filterStatus by viewModel.trackerFilterStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.trackerSearchQuery.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "TeleReport • درع بلاغات تيليجرام",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!isExpandedScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TeleReportTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TeleReportTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (currentTab) {
                        TeleReportTab.INSPECTOR -> {
                            InspectorScreen(
                                formState = formState,
                                onUrlChanged = { viewModel.onUrlInputChanged(it) },
                                onCategorySelected = { viewModel.onCategorySelected(it) },
                                onSeveritySelected = { viewModel.onSeveritySelected(it) },
                                onNotesChanged = { viewModel.onEvidenceNotesChanged(it) },
                                onClearTemplate = { viewModel.clearAppliedTemplate() },
                                onSaveReport = { channel, status ->
                                    viewModel.saveCurrentReport(channelUsed = channel, status = status)
                                },
                                onDismissBanner = { viewModel.dismissBanner() }
                            )
                        }

                        TeleReportTab.TRACKER -> {
                            TrackerScreen(
                                reportsState = reportsState,
                                filterStatus = filterStatus,
                                searchQuery = searchQuery,
                                onFilterStatusChanged = { viewModel.setTrackerFilterStatus(it) },
                                onSearchQueryChanged = { viewModel.setTrackerSearchQuery(it) },
                                onUpdateReportStatus = { report, status, channel, inc ->
                                    viewModel.updateExistingReportStatus(report, status, channel, inc)
                                },
                                onDeleteReport = { viewModel.deleteReport(it) }
                            )
                        }

                        TeleReportTab.TEMPLATES -> {
                            TemplatesScreen(
                                builtInTemplates = viewModel.builtInTemplates,
                                customTemplatesState = customTemplatesState,
                                onUseTemplateInInspector = { title, cat, body ->
                                    viewModel.applyTemplatePreset(title, cat, body)
                                    currentTab = TeleReportTab.INSPECTOR
                                },
                                onCreateCustomTemplate = { title, cat, body, email, onDone ->
                                    viewModel.createNewCustomTemplate(title, cat, body, email, onDone)
                                },
                                onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) }
                            )
                        }

                        TeleReportTab.GUIDE -> {
                            ChannelsGuideScreen(
                                currentStatement = formState.generatedStatement
                            )
                        }
                    }
                }
            }
        }
    }
}
