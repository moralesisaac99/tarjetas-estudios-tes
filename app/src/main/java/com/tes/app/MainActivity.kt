package com.tes.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tes.app.core.domain.scheduler.ReviewOutcome
import com.tes.app.core.sync.folder_watcher.SafSyncWorker
import com.tes.app.core.sync.importer.ImportOutcome
import com.tes.app.designsystem.theme.TesDesign
import com.tes.app.designsystem.theme.TesTheme
import com.tes.app.feature.concept_detail.ConceptDetailScreen
import com.tes.app.feature.concept_detail.ConceptDetailViewModel
import com.tes.app.feature.library.LibraryScreen
import com.tes.app.feature.notifications.MicroDefNotificationWorker
import com.tes.app.feature.notifications.NotificationScheduler
import com.tes.app.feature.settings.SettingsScreen
import com.tes.app.feature.sync_inbox.SyncInboxScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MainTab(val title: String, val badge: String) {
    LIBRARY("Biblioteca", "LIB"),
    SYNC("Sincronizar", "SAF"),
    SETTINGS("Ajustes", "CFG")
}

class MainActivity : ComponentActivity() {

    private val deepLinkConceptId = MutableStateFlow<String?>(null)

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permiso gestionado por Android */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractDeepLink(intent)
        askNotificationPermissionIfNeeded()

        val appContainer = (application as TesApp).appContainer

        setContent {
            val settings by appContainer.preferences.state.collectAsState()
            val pendingDeepLink by deepLinkConceptId.collectAsState()

            TesTheme(preset = settings.themePreset) {
                TesRoot(
                    container = appContainer,
                    pendingDeepLinkId = pendingDeepLink,
                    onConsumeDeepLink = { deepLinkConceptId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        val conceptId = intent?.getStringExtra(MicroDefNotificationWorker.EXTRA_CONCEPT_ID)
        if (!conceptId.isNullOrBlank()) {
            deepLinkConceptId.value = conceptId
        }
    }

    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TesRoot(
    container: DefaultAppContainer,
    pendingDeepLinkId: String?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by container.preferences.state.collectAsState()
    val concepts by container.dao.observeAllConcepts().collectAsState(initial = emptyList())
    val courses by container.dao.observeCourses().collectAsState(initial = emptyList())
    val quarantine by container.dao.observeQuarantine().collectAsState(initial = emptyList())

    var activeTabName by rememberSaveable { mutableStateOf(MainTab.LIBRARY.name) }
    val activeTab = MainTab.valueOf(activeTabName)

    var conceptStack by rememberSaveable(
        stateSaver = listSaver<List<String>, String>(
            save = { ArrayList(it) },
            restore = { it.toList() }
        )
    ) { mutableStateOf<List<String>>(emptyList()) }
    var syncStatusBanner by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    var isSyncing by rememberSaveable { mutableStateOf(false) }

    val detailViewModel: ConceptDetailViewModel = viewModel(
        factory = ConceptDetailViewModel.Factory(
            dao = container.dao,
            visualResolver = container.visualResolver,
            preferences = container.preferences
        )
    )
    val detailState by detailViewModel.uiState.collectAsState()

    LaunchedEffect(pendingDeepLinkId) {
        if (!pendingDeepLinkId.isNullOrBlank()) {
            conceptStack = listOf(pendingDeepLinkId)
            onConsumeDeepLink()
        }
    }

    val currentConceptId = conceptStack.lastOrNull()
    LaunchedEffect(currentConceptId) {
        if (currentConceptId != null) {
            detailViewModel.loadConcept(currentConceptId)
        }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            container.preferences.setSafFolderUri(uri)
            SafSyncWorker.schedulePeriodic(
                context = context,
                intervalHours = settings.syncIntervalHours,
                replaceExisting = true
            )
            syncStatusBanner = "Carpeta vinculada. Ejecutando primer escaneo..."
            scope.launch {
                isSyncing = true
                val report = container.folderScanner.scanRootFolder(uri)
                val summary = "${report.importedPacks} paquetes (${report.importedConcepts} tarjetas), ${report.syncedMediaFiles} medios"
                container.preferences.setLastSyncSummary(summary)
                syncStatusBanner = if (report.errors.isEmpty()) {
                    "Sincronizacion lista: $summary"
                } else {
                    "Sincronizado con avisos: ${report.errors.first()}"
                }
                isSyncing = false
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val markdown = container.markdownExporter.exportAllToMarkdown()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(markdown.toByteArray(Charsets.UTF_8))
                    }
                }
                settingsFeedback = "Biblioteca TES exportada a Markdown correctamente."
            }
        }
    }

    if (currentConceptId != null) {
        BackHandler {
            conceptStack = conceptStack.dropLast(1)
        }
        ConceptDetailScreen(
            uiState = detailState,
            templateStyle = settings.cardTemplate,
            onToggleTemplate = { newStyle ->
                container.preferences.setCardTemplate(newStyle)
            },
            onBack = {
                conceptStack = conceptStack.dropLast(1)
            },
            onSelectRelatedConcept = { targetId ->
                conceptStack = conceptStack + targetId
            },
            onRequestWikiDownload = { id ->
                detailViewModel.requestWikiDownload(id)
            },
            onDiscardWikiImage = { id ->
                detailViewModel.discardWikiImage(id)
            },
            onMarkMastered = { id ->
                detailViewModel.recordReview(id, ReviewOutcome.MASTERED) {
                    conceptStack = conceptStack.dropLast(1)
                }
            },
            onRepeatSoon = { id ->
                detailViewModel.recordReview(id, ReviewOutcome.REPEAT_SOON) {
                    conceptStack = conceptStack.dropLast(1)
                }
            }
        )
        return
    }

    val tokens = TesDesign.tokens

    Scaffold(
        containerColor = tokens.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "TES · ${activeTab.title}",
                        style = tokens.typography.microDefinition,
                        color = tokens.colors.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.colors.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = tokens.colors.surface) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTabName = tab.name },
                        icon = { Text(tab.badge, style = tokens.typography.monoMeta) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                MainTab.LIBRARY -> LibraryScreen(
                    concepts = concepts,
                    courses = courses,
                    onSelectConcept = { id -> conceptStack = conceptStack + id }
                )

                MainTab.SYNC -> SyncInboxScreen(
                    safFolderUri = settings.safFolderUri,
                    lastSyncSummary = settings.lastSyncSummary,
                    statusBanner = syncStatusBanner,
                    isSyncing = isSyncing,
                    quarantineItems = quarantine,
                    onPickSafFolder = { safFolderLauncher.launch(null) },
                    onSyncNow = {
                        val uri = container.preferences.getSafUri() ?: return@SyncInboxScreen
                        scope.launch {
                            isSyncing = true
                            val report = container.folderScanner.scanRootFolder(uri)
                            val ts = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                            val summary = "$ts · ${report.importedPacks} paquetes (${report.importedConcepts} tarjetas), ${report.syncedMediaFiles} medios"
                            container.preferences.setLastSyncSummary(summary)
                            syncStatusBanner = if (report.errors.isEmpty()) {
                                "Sincronizado: $summary"
                            } else {
                                "Avisos (${report.errors.size}): ${report.errors.first()}"
                            }
                            isSyncing = false
                        }
                    },
                    onImportPastedJson = { rawJson ->
                        scope.launch {
                            val stamp = System.currentTimeMillis()
                            val outcome = withContext(Dispatchers.IO) {
                                container.packImporter.importRawJson("manual-$stamp.json", rawJson)
                            }
                            syncStatusBanner = when (outcome) {
                                is ImportOutcome.Imported ->
                                    "Importado '${outcome.packId}' (${outcome.count} tarjetas)."
                                is ImportOutcome.SkippedUnchanged ->
                                    "Este paquete ya estaba importado sin cambios."
                                is ImportOutcome.Quarantined ->
                                    "Paquete en cuarentena: ${outcome.reason}"
                            }
                        }
                    },
                    onDismissQuarantineItem = { id ->
                        scope.launch(Dispatchers.IO) {
                            container.dao.deleteQuarantineEntry(id)
                        }
                    }
                )

                MainTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    availableCourses = courses,
                    totalConcepts = concepts.size,
                    feedbackMessage = settingsFeedback,
                    onSelectIntervalMinutes = { mins ->
                        container.preferences.setNotificationIntervalMinutes(mins)
                        NotificationScheduler.schedulePeriodic(
                            context = context,
                            intervalMinutes = mins,
                            courseFilter = settings.activeCourseFilter,
                            replaceExisting = true
                        )
                        settingsFeedback = "Frecuencia actualizada a cada $mins minutos."
                    },
                    onSelectCourseFilter = { course ->
                        container.preferences.setActiveCourseFilter(course)
                        NotificationScheduler.schedulePeriodic(
                            context = context,
                            intervalMinutes = settings.notificationIntervalMinutes,
                            courseFilter = course,
                            replaceExisting = true
                        )
                        settingsFeedback = if (course == null) {
                            "Modo parcial desactivado: todas las materias."
                        } else {
                            "Modo parcial activo: solo '$course'."
                        }
                    },
                    onToggleWikimedia = { enabled ->
                        container.preferences.setAllowWikimediaAutoFetch(enabled)
                    },
                    onSelectTheme = { preset ->
                        container.preferences.setThemePreset(preset)
                    },
                    onSelectCardTemplate = { style ->
                        container.preferences.setCardTemplate(style)
                    },
                    onSendTestNotification = {
                        NotificationScheduler.sendImmediateTest(
                            context = context,
                            courseFilter = settings.activeCourseFilter
                        )
                        settingsFeedback = "Notificacion de prueba enviada a la barra."
                    },
                    onExportMarkdown = {
                        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        exportMarkdownLauncher.launch("tes-biblioteca-$date.md")
                    }
                )
            }
        }
    }
}
