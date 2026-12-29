package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.namedOnScreen
import com.example.firebase.AiRepository
import com.example.firebase.AuthGateScreen
import com.example.firebase.FirestoreHumanDesignStore
import com.example.firebase.FirestoreProvider
import com.example.firebase.FirestoreSocialAndPodsRepository
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.HumanDesignStore
import com.example.firebase.LabFrameCategory
import com.example.firebase.LocalHumanDesignRepository
import com.example.firebase.LocalSynthesisAiRepository
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.ResonanceRepository
import com.example.firebase.StudyLibraryStore
import com.example.firebase.authStateFlow
import com.example.ui.screens.AiConsultantScreen
import com.example.ui.screens.BodyGraphScreen
import com.example.ui.screens.ResonanceNetworkScreen
import com.example.ui.screens.ScienceLabScreen
import com.example.ui.screens.SocialHomeScreen
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.HumanDesignTheme
import com.example.ui.viewmodel.AiConsultantViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

internal object TestAuthBridge {
    @Volatile
    var overrideUidForUnitTests: String? = null
}

/** How often the twin's swarm takes a step. */
private const val TWIN_SWARM_MOMENT_MS = 2_000L

private enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    BODYGRAPH("bodygraph", R.string.nav_bodygraph, Icons.Filled.Hub, Icons.Outlined.Hub),
    RESONANCE("resonance", R.string.nav_resonance, Icons.Filled.Groups, Icons.Outlined.Groups),
    SCIENCE("science", R.string.nav_science, Icons.Filled.Science, Icons.Outlined.Science),
    AI_CONSULTANT("ai_consultant", R.string.nav_ai_consultant, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themePreset by remember { mutableStateOf(AppThemePreset.load(this)) }
            val testOverrideUid = TestAuthBridge.overrideUidForUnitTests

            HumanDesignTheme(preset = themePreset) {
                if (testOverrideUid != null) {
                    HumanDesignWorkspace(
                        effectiveUserId = testOverrideUid,
                        useCloud = false,
                        currentUserEmail = null,
                        currentUserName = null,
                        themePreset = themePreset,
                        onSelectThemePreset = { chosen ->
                            themePreset = chosen
                            AppThemePreset.save(this, chosen)
                        },
                    )
                } else {
                    val firebaseAuth = remember {
                        runCatching {
                            if (FirebaseApp.getApps(this).isEmpty()) {
                                FirebaseApp.initializeApp(this)
                            }
                            Firebase.auth
                        }.getOrNull()
                    }
                    LaunchedEffect(firebaseAuth) {
                        if (firebaseAuth != null) {
                            GoogleAuthHelper.attemptAutoSignIn(this@MainActivity)
                        }
                    }
                    val currentUser by (firebaseAuth?.authStateFlow() ?: flowOf(null))
                        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

                    val signedIn = currentUser
                    if (signedIn == null) {
                        AuthGateScreen(onSignedIn = {})
                    } else {
                        HumanDesignWorkspace(
                            effectiveUserId = signedIn.uid,
                            useCloud = true,
                            currentUserEmail = signedIn.email,
                            currentUserName = signedIn.displayName,
                            themePreset = themePreset,
                            onSelectThemePreset = { chosen ->
                                themePreset = chosen
                                AppThemePreset.save(this, chosen)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HumanDesignWorkspace(
    effectiveUserId: String,
    useCloud: Boolean,
    currentUserEmail: String?,
    currentUserName: String?,
    themePreset: AppThemePreset,
    onSelectThemePreset: (AppThemePreset) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val store: HumanDesignStore = remember(context, useCloud) {
        if (useCloud) {
            FirestoreHumanDesignStore(context, FirestoreProvider.get(context))
        } else {
            LocalHumanDesignRepository(context)
        }
    }
    val studyLibrary = remember(context) { StudyLibraryStore(context) }
    val resonanceRepository = remember(context, useCloud) {
        if (useCloud) {
            ResonanceRepository(context, FirestoreProvider.get(context), Firebase.auth)
        } else {
            ResonanceRepository(context)
        }
    }
    val socialAndPodsRepo: FirestoreSocialAndPodsRepository? = remember(context, useCloud) {
        if (useCloud) {
            FirestoreSocialAndPodsRepository(context, FirestoreProvider.get(context))
        } else {
            null
        }
    }
    val aiRepository: AiRepository = remember(context) { LocalSynthesisAiRepository(context.applicationContext) }
    // One shared local store keeps Home and the original Network > Social entry in sync.
    val opportunityAndSocialStore = remember(context) { OpportunityAndSocialStore(context) }

    LaunchedEffect(useCloud, effectiveUserId) {
        if (useCloud && store is FirestoreHumanDesignStore) {
            store.ensureUserRoot(
                userId = effectiveUserId,
                displayName = currentUserName ?: "Resident",
                email = currentUserEmail,
            )
            store.migrateLocalRecordsIfCloudEmpty(effectiveUserId)
        }
    }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_${useCloud}_$effectiveUserId",
        factory = MainViewModel.Factory(
            context = context,
            userId = effectiveUserId,
            repository = store,
            studyLibrary = studyLibrary,
            resonanceRepository = resonanceRepository,
            socialAndPodsRepo = socialAndPodsRepo,
        ),
    )
    val aiViewModel: AiConsultantViewModel = viewModel(
        key = "ai_${useCloud}_$effectiveUserId",
        factory = AiConsultantViewModel.Factory(effectiveUserId, store, studyLibrary, aiRepository),
    )

    val atlasState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(
        atlasState.selectedChartId,
        atlasState.calculatedChart,
        atlasState.allFrameCharts,
        atlasState.secondaryProgression,
    ) {
        aiViewModel.bindChart(
            chartId = atlasState.selectedChartId,
            chart = atlasState.calculatedChart,
            frameCharts = atlasState.allFrameCharts,
            progression = atlasState.secondaryProgression,
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(atlasState.snackbarMessage) {
        val msg = atlasState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearSnackbar()
    }

    var selectedTabName by rememberSaveable { mutableStateOf(TopDestination.HOME.name) }
    val activeTab = TopDestination.entries.firstOrNull { it.name == selectedTabName } ?: TopDestination.HOME
    // The twin's swarm moves with the person: the part of the app they are in is the place it is at.
    val twinPlaces = listOf(activeTab) + (TopDestination.entries - activeTab)
    val twinPlaceNames = twinPlaces.map { stringResource(it.labelRes) }
    val twinIsOn = atlasState.digitalTwinAgent.enabled && atlasState.digitalTwinAgent.traits != null
    val screen = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(twinIsOn, twinPlaceNames, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            do {
                mainViewModel.twinSwarmMoves(twinPlaceNames, if (twinIsOn) namedOnScreen(screen) else emptyList())
                delay(TWIN_SWARM_MOMENT_MS)
            } while (twinIsOn)
        }
    }
    val isWideLayout = LocalConfiguration.current.screenWidthDp >= 720
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    val unreadNotifications = atlasState.notifications.count { !it.read }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (activeTab == TopDestination.HOME) "Circle Home" else stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (activeTab == TopDestination.HOME) {
                            Text(
                                text = "Stories, conversations & resonance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            atlasState.activeFrameChart?.let { chart ->
                                Text(
                                    text = "${chart.zodiacFrame.shortLabel} · ${chart.type.name} · ${chart.authority.name} · ${chart.profile.code}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    if (useCloud) {
                        Box {
                            IconButton(
                                onClick = { accountMenuExpanded = true },
                                modifier = Modifier.testTag("account_menu_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifications > 0) {
                                            Badge { Text("$unreadNotifications") }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (unreadNotifications > 0) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                                        contentDescription = "Account and Notifications",
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = accountMenuExpanded,
                                onDismissRequest = { accountMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = currentUserName?.ifBlank { null }
                                                    ?: atlasState.ownResidentProfile?.displayName
                                                    ?: "Signed-In Resident",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            currentUserEmail?.let { mail ->
                                                Text(
                                                    text = mail,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (unreadNotifications > 0) {
                                                Text(
                                                    text = "$unreadNotifications unread notification(s) in Circle Social",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    },
                                    enabled = false,
                                    onClick = {},
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Sign Out") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                                    },
                                    onClick = {
                                        accountMenuExpanded = false
                                        scope.launch { GoogleAuthHelper.signOut(context) }
                                    },
                                    modifier = Modifier.testTag("account_sign_out_button"),
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { themeMenuExpanded = true },
                            modifier = Modifier.testTag("theme_menu_button"),
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Switch app color theme")
                        }
                        DropdownMenu(
                            expanded = themeMenuExpanded,
                            onDismissRequest = { themeMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Color Theme") },
                                enabled = false,
                                onClick = {},
                            )
                            AppThemePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(preset.label, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                preset.tagline,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(preset.swatch)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                        )
                                    },
                                    trailingIcon = {
                                        if (preset == themePreset) {
                                            Icon(Icons.Filled.Check, contentDescription = "Active theme", modifier = Modifier.size(16.dp))
                                        }
                                    },
                                    onClick = {
                                        onSelectThemePreset(preset)
                                        themeMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("theme_preset_${preset.id}"),
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isWideLayout) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TopDestination.entries.forEach { dest ->
                        val selected = activeTab == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTabName = dest.name },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                            modifier = Modifier.testTag("nav_tab_${dest.route}"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (isWideLayout) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight().padding(top = 8.dp),
                ) {
                    TopDestination.entries.forEach { dest ->
                        val selected = activeTab == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTabName = dest.name },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag("rail_tab_${dest.route}"),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                when (activeTab) {
                    TopDestination.HOME -> SocialHomeScreen(
                        state = atlasState,
                        store = opportunityAndSocialStore,
                        socialRepo = socialAndPodsRepo,
                        onShowMessage = mainViewModel::showMessage,
                        onBlockResident = mainViewModel::blockResident,
                        onReportContent = mainViewModel::reportContent,
                        onMarkNotificationRead = mainViewModel::markNotificationRead,
                        onOpenChart = { selectedTabName = TopDestination.BODYGRAPH.name },
                    )

                    TopDestination.BODYGRAPH -> BodyGraphScreen(
                        state = atlasState,
                        onSelectChart = mainViewModel::selectChart,
                        onSelectZodiacFrame = mainViewModel::selectZodiacFrame,
                        onSaveChart = mainViewModel::saveChart,
                        onDeleteChart = mainViewModel::deleteChart,
                        onOpenInspector = mainViewModel::openInspector,
                        onSaveMechanicNote = mainViewModel::saveMechanicNote,
                        onSelectMapKind = mainViewModel::selectMapKind,
                        onSelectQuestionLens = mainViewModel::selectQuestionLens,
                        onSelectTopicFocus = mainViewModel::selectTopicFocus,
                        onUpdateTransitInstant = mainViewModel::updateTransitInstant,
                        onSelectTransitFrame = mainViewModel::selectTransitFrame,
                        onUpdateProgressionInstant = mainViewModel::updateProgressionInstant,
                        onSelectProgressionFrame = mainViewModel::selectProgressionFrame,
                        onUpdateReturnsYear = mainViewModel::updateReturnsYear,
                        onShowMessage = mainViewModel::showMessage,
                    )

                    TopDestination.RESONANCE -> ResonanceNetworkScreen(
                        state = atlasState,
                        onSelectMapKind = mainViewModel::selectMapKind,
                        onSelectQuestionLens = mainViewModel::selectQuestionLens,
                        onSelectTopicFocus = mainViewModel::selectTopicFocus,
                        onSaveResonanceBeacon = mainViewModel::saveResonanceBeaconProfile,
                        onProposeResonanceExchange = mainViewModel::proposeResonanceExchange,
                        onRespondToResonanceLink = mainViewModel::respondToResonanceLink,
                        onAskCoachForExchange = { match ->
                            selectedTabName = TopDestination.AI_CONSULTANT.name
                            aiViewModel.requestCustomExchangeCoachPlan(match)
                        },
                        onUpdateTransitInstant = mainViewModel::updateTransitInstant,
                        onSelectTransitFrame = mainViewModel::selectTransitFrame,
                        onUpdateProgressionInstant = mainViewModel::updateProgressionInstant,
                        onSelectProgressionFrame = mainViewModel::selectProgressionFrame,
                        onUpdateReturnsYear = mainViewModel::updateReturnsYear,
                        onSelectPartnerSavedChart = mainViewModel::selectPartnerSavedChart,
                        onApplyCustomPartner = mainViewModel::applyCustomPartnerInput,
                        r16Store = mainViewModel.r16Store,
                        onSelectChart = mainViewModel::selectChart,
                        onShowMessage = mainViewModel::showMessage,
                        socialRepo = socialAndPodsRepo,
                        opportunityAndSocialStore = opportunityAndSocialStore,
                        onSaveResidentIdentity = mainViewModel::saveFullResidentIdentity,
                        onBlockResident = mainViewModel::blockResident,
                        onReportContent = mainViewModel::reportContent,
                        onMarkNotificationRead = mainViewModel::markNotificationRead,
                    )

                    TopDestination.SCIENCE -> ScienceLabScreen(
                        state = atlasState,
                        onAddExperiment = mainViewModel::addExperiment,
                        onUpdateExperiment = mainViewModel::updateExperimentOutcome,
                        onDeleteExperiment = mainViewModel::deleteExperiment,
                        onAddClaimTrial = mainViewModel::addClaimTrial,
                        onResolveClaimTrial = mainViewModel::resolveClaimTrial,
                        onDeleteClaimTrial = mainViewModel::deleteClaimTrial,
                        r16Store = mainViewModel.r16Store,
                        onSelectChart = mainViewModel::selectChart,
                        onShowMessage = mainViewModel::showMessage,
                        onShareLabFinding = mainViewModel::shareLabFindingToCircle,
                        onSaveVaultEntry = mainViewModel::saveMyLifeVaultEntry,
                        onDeleteVaultEntry = mainViewModel::deleteMyLifeVaultEntry,
                        onShareVaultToCircle = mainViewModel::shareMyLifeEntryToCircle,
                        onToggleDigitalTwin = mainViewModel::toggleDigitalTwin,
                        onDispatchSwarmProposal = mainViewModel::dispatchSwarmProposal,
                        onTwinHears = mainViewModel::twinHears,
                        onTwinMeets = mainViewModel::twinMeets,
                        onTwinBack = mainViewModel::twinGoesBack,
                        onTwinWear = mainViewModel::twinWears,
                        onTwinLookBack = mainViewModel::twinLookGoesBack,
                        swarmView = mainViewModel.swarmView,
                        onImportStudyUri = aiViewModel::importStudyDocument,
                        onAddStudyNote = aiViewModel::addStudyNote,
                        onToggleStudyDoc = aiViewModel::toggleStudyDoc,
                        onDeleteStudyDoc = aiViewModel::deleteStudyDoc,
                    )

                    TopDestination.AI_CONSULTANT -> AiConsultantScreen(
                        chart = atlasState.calculatedChart,
                        state = aiState,
                        isSignedInUser = atlasState.isSignedInUser,
                        onSelectMode = aiViewModel::setMode,
                        onSendMessage = aiViewModel::sendUserMessage,
                        onAnalyzeChoice = aiViewModel::analyzeChoiceDilemma,
                        onSynthesizeManual = aiViewModel::synthesizeSelfManualDraft,
                        onConfirmSaveManual = aiViewModel::saveConsentedSelfManual,
                        onDismissDraftManual = aiViewModel::dismissDraftManual,
                        onDeleteManual = aiViewModel::deleteSelfManual,
                        onDistillResonanceProfile = aiViewModel::distillResonanceProfileFromCoach,
                        onConfirmSaveResonanceProfile = { name, location, goals, offering, seeking, open, publishCloud ->
                            aiViewModel.dismissDraftResonanceProfile()
                            mainViewModel.saveResonanceBeaconProfile(name, location, goals, offering, seeking, open, publishCloud)
                        },
                        onDismissResonanceDraft = aiViewModel::dismissDraftResonanceProfile,
                        onImportStudyUri = aiViewModel::importStudyDocument,
                        onAddStudyNote = aiViewModel::addStudyNote,
                        onToggleStudyDoc = aiViewModel::toggleStudyDoc,
                        onDeleteStudyDoc = aiViewModel::deleteStudyDoc,
                        onSaveClaimToLab = { category: LabFrameCategory, claim: String, criterion: String, confidence: Int ->
                            mainViewModel.addClaimTrial(category, claim, criterion, confidence)
                        },
                        onClearChat = aiViewModel::clearHistory,
                        onDismissInfo = aiViewModel::clearInfoMessage,
                        atlasState = atlasState,
                        onToggleDigitalTwin = mainViewModel::toggleDigitalTwin,
                        onDispatchSwarmProposal = mainViewModel::dispatchSwarmProposal,
                        onTwinHears = mainViewModel::twinHears,
                        onTwinMeets = mainViewModel::twinMeets,
                        onTwinBack = mainViewModel::twinGoesBack,
                        onTwinWear = mainViewModel::twinWears,
                        onTwinLookBack = mainViewModel::twinLookGoesBack,
                        swarmView = mainViewModel.swarmView,
                    )
                }
            }
        }
    }
}
