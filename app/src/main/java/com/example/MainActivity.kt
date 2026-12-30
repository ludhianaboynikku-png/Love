package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiAssistantViewModel
import com.example.auth.performSignOut
import com.example.data.EmbroideryRepository
import com.example.data.LanguagePreferences
import com.example.i18n.AppLanguage
import com.example.i18n.LocalizedStrings
import com.example.i18n.stringsFor
import com.example.model.BuyRequest
import com.example.model.ConditionChoice
import com.example.model.CustomOrder
import com.example.model.FlowAction
import com.example.model.KarigarRole
import com.example.model.MachineType
import com.example.model.MainCategory
import com.example.model.PaymentRecord
import com.example.model.PricingEngine
import com.example.model.PublicKarigarItem
import com.example.model.PublicMachineItem
import com.example.model.Quotation
import com.example.model.SellListing
import com.example.ui.AppViewModel
import com.example.ui.CommissionSummaryData
import com.example.ui.PaymentPrefill
import com.example.ui.UiState
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.FloatingAiOverlay
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.StartupLanguageOverlay
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyHubScreen
import com.example.ui.screens.CategoryFlowScreen
import com.example.ui.screens.CommissionSummaryScreen
import com.example.ui.screens.ContactPayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KarigarScreen
import com.example.ui.screens.OwnerInboxScreen
import com.example.ui.screens.PaymentCheckoutSheet
import com.example.ui.screens.QuoteAndPriceScreen
import com.example.ui.screens.SellHubScreen
import com.example.ui.theme.DeepEmbroideryTheme
import com.example.util.LocalAiVoiceGuide
import com.example.util.VoiceAssistantHelper
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    AARI(Icons.Rounded.PrecisionManufacturing, Icons.Outlined.PrecisionManufacturing, "nav_aari"),
    MULTI(Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_multi"),
    ASSISTANT(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_assistant"),
    MORE(Icons.Rounded.ContactPhone, Icons.Outlined.ContactPhone, "nav_more")
}

enum class HomeHub { BUY, SELL, KAAM_CHAHIYE, STAFF_CHAHIYE }

private fun buildPublicCatalogWithRates(publicMachines: List<PublicMachineItem>): List<PublicMachineItem> {
    val baseCatalog = PricingEngine.officialPriceList.mapIndexed { idx, p ->
        PublicMachineItem(
            id = "cat_$idx",
            ownerUid = "official",
            category = if (p.machineType == MachineType.AARI) "AARI" else "MULTI",
            machineType = p.machineType.code,
            condition = "NEW",
            title = p.title,
            company = "Any Brand",
            heads = p.heads.toLong(),
            needles = p.needles.toLong(),
            year = 2025L,
            areaSize = p.area,
            rateInr = p.newPriceInr
        )
    }
    return publicMachines + baseCatalog
}

class MainActivity : ComponentActivity() {
    private val lastInteractionAt = AtomicLong(System.currentTimeMillis())
    private val idlePromptShown = AtomicBoolean(false)
    private lateinit var voiceHelper: VoiceAssistantHelper

    @Volatile
    private var activeLanguage: AppLanguage = AppLanguage.ENGLISH

    @Volatile
    private var hasConfirmedLanguage: Boolean = false

    @Volatile
    private var wentToBackground: Boolean = false

    @Volatile
    private var lastGuidanceKey: String = ""

    @Volatile
    private var lastGuidanceAt: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        voiceHelper = VoiceAssistantHelper(applicationContext)

        enableEdgeToEdge()
        setContent {
            DeepEmbroideryTheme {
                AppRoot(
                    lastInteractionAt = lastInteractionAt,
                    idlePromptShown = idlePromptShown,
                    voiceHelper = voiceHelper,
                    onLanguageSynced = { lang, confirmed ->
                        activeLanguage = lang
                        hasConfirmedLanguage = confirmed
                    },
                    onSpeakGuidance = { rawKey ->
                        val now = System.currentTimeMillis()
                        if (rawKey != lastGuidanceKey || now - lastGuidanceAt >= 1_800L) {
                            lastGuidanceKey = rawKey
                            lastGuidanceAt = now
                            val lang = activeLanguage
                            voiceHelper.speak(VoiceAssistantHelper.errorGuidanceSpeech(rawKey, lang), lang)
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackground) {
            wentToBackground = false
            val lang = activeLanguage
            voiceHelper.speak(VoiceAssistantHelper.welcomeSpeech(lang), lang)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wentToBackground = true
            val lang = activeLanguage
            voiceHelper.speak(VoiceAssistantHelper.goodbyeSpeech(lang), lang, isGoodbye = true)
            Toast.makeText(applicationContext, VoiceAssistantHelper.goodbyeToastShort(lang), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            voiceHelper.shutdownAfterSpeech()
        }
        super.onDestroy()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastInteractionAt.set(System.currentTimeMillis())
        idlePromptShown.set(false)
    }
}

@Composable
private fun AppRoot(
    lastInteractionAt: AtomicLong,
    idlePromptShown: AtomicBoolean,
    voiceHelper: VoiceAssistantHelper,
    onLanguageSynced: (AppLanguage, Boolean) -> Unit,
    onSpeakGuidance: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val currentLanguage by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val hasSelectedStored by langPrefs.hasSelectedLanguageFlow.collectAsStateWithLifecycle(initialValue = false)
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var hasSelectedLaunchLanguage by rememberSaveable { mutableStateOf(false) }
    var hasSpokenColdWelcome by rememberSaveable { mutableStateOf(false) }
    var showSignInScreen by remember { mutableStateOf(false) }
    var isFloatingAiChatOpen by remember { mutableStateOf(false) }
    var aiBubbleMessage by remember { mutableStateOf<String?>(null) }

    val aiViewModel: AiAssistantViewModel = viewModel()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStatus by aiViewModel.status.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        delay(500L)
        voiceHelper.preWarm()
    }

    LaunchedEffect(currentLanguage, hasSelectedStored, hasSelectedLaunchLanguage) {
        val confirmed = hasSelectedStored || hasSelectedLaunchLanguage
        onLanguageSynced(currentLanguage, confirmed)
    }

    // 1-minute idle voice prompt: polls AtomicLong passively (ZERO recompositions on touch!).
    LaunchedEffect(hasSelectedLaunchLanguage, currentLanguage.code, isFloatingAiChatOpen) {
        if (!hasSelectedLaunchLanguage || isFloatingAiChatOpen) return@LaunchedEffect
        while (true) {
            delay(5_000L)
            val elapsed = System.currentTimeMillis() - lastInteractionAt.get()
            if (elapsed >= 60_000L && idlePromptShown.compareAndSet(false, true)) {
                aiBubbleMessage = VoiceAssistantHelper.idleBubbleShort(currentLanguage)
                voiceHelper.speak(VoiceAssistantHelper.idlePromptSpeech(currentLanguage), currentLanguage)
            }
        }
    }

    // Auto-tuck the speech tooltip after 6s while keeping the AI orb always visible
    LaunchedEffect(aiBubbleMessage) {
        if (!aiBubbleMessage.isNullOrBlank()) {
            delay(6_000L)
            aiBubbleMessage = null
        }
    }

    val firebaseAuth = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
    DisposableEffect(firebaseAuth) {
        val auth = firebaseAuth ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { updatedAuth ->
            currentUser = updatedAuth.currentUser
            if (updatedAuth.currentUser != null) {
                showSignInScreen = false
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val firestoreAvailable = remember(context, currentUser?.uid) {
        if (currentUser == null) false
        else runCatching {
            val databaseId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId)
            true
        }.getOrDefault(false)
    }

    var publicMachines by remember { mutableStateOf<List<PublicMachineItem>>(emptyList()) }
    var publicKarigar by remember { mutableStateOf<List<PublicKarigarItem>>(emptyList()) }
    LaunchedEffect(context) {
        delay(600L)
        try {
            val repo = withContext(Dispatchers.IO) {
                if (FirebaseApp.getApps(context).isNotEmpty()) EmbroideryRepository(context) else null
            } ?: return@LaunchedEffect
            launch {
                try {
                    repo.observePublicMachines()
                        .distinctUntilChanged()
                        .flowOn(Dispatchers.IO)
                        .collect { items -> publicMachines = items }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }
            launch {
                try {
                    repo.observePublicKarigar()
                        .distinctUntilChanged()
                        .flowOn(Dispatchers.IO)
                        .collect { items -> publicKarigar = items }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Keep app responsive with local catalog even if network/Firestore is unavailable
        }
    }

    val direction = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val aiVoiceGuide = remember(currentLanguage, onSpeakGuidance) {
        { rawKey: String ->
            lastInteractionAt.set(System.currentTimeMillis())
            idlePromptShown.set(false)
            aiBubbleMessage = VoiceAssistantHelper.errorGuidanceBubble(rawKey, currentLanguage)
            onSpeakGuidance(rawKey)
        }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalAiVoiceGuide provides aiVoiceGuide
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val user = currentUser
            if (showSignInScreen && user == null) {
                AuthScreen(
                    strings = strings,
                    currentLanguage = currentLanguage,
                    onLanguageClick = { showLanguageSheet = true },
                    onAuthSuccess = {
                        currentUser = firebaseAuth?.currentUser
                        showSignInScreen = false
                    },
                    onContinueWithoutSignIn = { showSignInScreen = false }
                )
            } else if (user != null && firestoreAvailable) {
                key(user.uid) {
                    AuthenticatedAppScaffold(
                        uid = user.uid,
                        userName = user.displayName.orEmpty(),
                        userEmail = user.email.orEmpty(),
                        isEmailVerified = user.isEmailVerified,
                        currentLanguage = currentLanguage,
                        publicMachines = publicMachines,
                        publicKarigar = publicKarigar,
                        aiViewModel = aiViewModel,
                        onLanguageClick = { showLanguageSheet = true }
                    )
                }
            } else {
                LocalAppScaffold(
                    currentLanguage = currentLanguage,
                    publicMachines = publicMachines,
                    publicKarigar = publicKarigar,
                    aiViewModel = aiViewModel,
                    onLanguageClick = { showLanguageSheet = true },
                    onSignInClick = { showSignInScreen = true }
                )
            }

            // Always-visible, un-hideable, freely draggable AI Assistant orb across EVERY screen!
            FloatingAiOverlay(
                strings = strings,
                bubbleMessage = aiBubbleMessage,
                isChatOpen = isFloatingAiChatOpen,
                messages = aiMessages,
                status = aiStatus,
                onOrbClick = {
                    lastInteractionAt.set(System.currentTimeMillis())
                    idlePromptShown.set(false)
                    aiBubbleMessage = null
                    isFloatingAiChatOpen = true
                },
                onDismissChat = {
                    lastInteractionAt.set(System.currentTimeMillis())
                    idlePromptShown.set(false)
                    isFloatingAiChatOpen = false
                },
                onSendMessage = { prompt ->
                    lastInteractionAt.set(System.currentTimeMillis())
                    idlePromptShown.set(false)
                    aiViewModel.sendMessage(prompt)
                },
                onRetry = aiViewModel::retryLastMessage,
                onClearChat = aiViewModel::clearChat,
                onOpenNewOrder = { isFloatingAiChatOpen = false },
                onOpenParts = { isFloatingAiChatOpen = false },
                onOpenCatalog = { isFloatingAiChatOpen = false }
            )

            // Show Language picker on every fresh app open (saved language pre-highlighted!)
            StartupLanguageOverlay(
                visible = !hasSelectedLaunchLanguage,
                currentLanguage = currentLanguage,
                onSelectLanguage = { selected ->
                    hasSelectedLaunchLanguage = true
                    hasSpokenColdWelcome = true
                    onLanguageSynced(selected, true)
                    lastInteractionAt.set(System.currentTimeMillis())
                    idlePromptShown.set(false)
                    aiBubbleMessage = VoiceAssistantHelper.welcomeBubbleShort(selected)
                    scope.launch { langPrefs.saveLanguage(selected) }
                    voiceHelper.speak(VoiceAssistantHelper.welcomeSpeech(selected), selected)
                }
            )
        }

        if (showLanguageSheet) {
            LanguagePickerSheet(
                currentLanguage = currentLanguage,
                title = strings.selectLanguage,
                onSelect = { selected ->
                    showLanguageSheet = false
                    lastInteractionAt.set(System.currentTimeMillis())
                    idlePromptShown.set(false)
                    aiBubbleMessage = VoiceAssistantHelper.welcomeBubbleShort(selected)
                    scope.launch { langPrefs.saveLanguage(selected) }
                    voiceHelper.speak(VoiceAssistantHelper.welcomeSpeech(selected), selected)
                },
                onDismiss = { showLanguageSheet = false }
            )
        }
    }
}

@Composable
private fun LocalAppScaffold(
    currentLanguage: AppLanguage,
    publicMachines: List<PublicMachineItem>,
    publicKarigar: List<PublicKarigarItem>,
    aiViewModel: AiAssistantViewModel,
    onLanguageClick: () -> Unit,
    onSignInClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var activeHub by remember { mutableStateOf<HomeHub?>(null) }
    var presetCondition by remember { mutableStateOf<ConditionChoice?>(null) }
    var presetAction by remember { mutableStateOf<FlowAction?>(null) }
    var moreSubTab by remember { mutableIntStateOf(0) } // 0=Contact, 1=Quote, 2=Saman
    val snackbarHostState = remember { SnackbarHostState() }
    val catalogWithRates = remember(publicMachines) { buildPublicCatalogWithRates(publicMachines) }

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStatus by aiViewModel.status.collectAsStateWithLifecycle()

    var localQuotes by remember { mutableStateOf<List<Quotation>>(emptyList()) }
    var localPayments by remember { mutableStateOf<List<PaymentRecord>>(emptyList()) }
    var commissionSummary by remember { mutableStateOf<CommissionSummaryData?>(null) }
    var paymentPrefill by remember { mutableStateOf<PaymentPrefill?>(null) }

    if (currentTab != AppTab.HOME && commissionSummary == null) {
        BackHandler {
            activeHub = null
            presetCondition = null
            presetAction = null
            currentTab = AppTab.HOME
        }
    }

    fun showNotice(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun openCategory(
        category: MainCategory,
        condition: ConditionChoice? = null,
        action: FlowAction? = null
    ) {
        commissionSummary = null
        activeHub = null
        presetCondition = condition
        presetAction = action
        when (category) {
            MainCategory.AARI -> currentTab = AppTab.AARI
            MainCategory.MULTI -> currentTab = AppTab.MULTI
            MainCategory.PARTS -> {
                moreSubTab = 2
                currentTab = AppTab.MORE
            }
            MainCategory.KARIGAR -> {
                activeHub = HomeHub.KAAM_CHAHIYE
                currentTab = AppTab.HOME
            }
        }
    }

    fun askAiScoped(prompt: String) {
        activeHub = null
        currentTab = AppTab.ASSISTANT
        if (prompt.isNotBlank()) aiViewModel.sendMessage(prompt)
    }

    AppShellLayout(
        strings = strings,
        currentLanguage = currentLanguage,
        currentTab = currentTab,
        snackbarHostState = snackbarHostState,
        onLanguageClick = onLanguageClick,
        onSelectTab = { tab ->
            commissionSummary = null
            activeHub = null
            presetCondition = null
            presetAction = null
            if (tab == AppTab.MORE && moreSubTab == 2) moreSubTab = 0
            currentTab = tab
        }
    ) {
        val activeSummary = commissionSummary
        if (activeSummary != null) {
            CommissionSummaryScreen(
                summary = activeSummary,
                strings = strings,
                onBack = { commissionSummary = null },
                onPayNow = { prefill -> paymentPrefill = prefill }
            )
        } else {
            when (currentTab) {
                AppTab.HOME -> when (activeHub) {
                    HomeHub.BUY -> BuyHubScreen(
                        publicMachines = catalogWithRates,
                        onStartBuyCategory = { cat, cond, act -> openCategory(cat, cond, act) },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.SELL -> SellHubScreen(
                        onStartSellCategory = { cat, cond, act -> openCategory(cat, cond, act) },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.KAAM_CHAHIYE -> KarigarScreen(
                        fixedRole = KarigarRole.SEEKING_WORK,
                        publicKarigar = publicKarigar,
                        currentUserId = "local",
                        defaultName = "",
                        isSignedIn = false,
                        isSaving = false,
                        onRequireSignIn = onSignInClick,
                        onSubmitKarigar = { _, done -> done() },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.STAFF_CHAHIYE -> KarigarScreen(
                        fixedRole = KarigarRole.HIRING,
                        publicKarigar = publicKarigar,
                        currentUserId = "local",
                        defaultName = "",
                        isSignedIn = false,
                        isSaving = false,
                        onRequireSignIn = onSignInClick,
                        onSubmitKarigar = { _, done -> done() },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    null -> HomeScreen(
                        strings = strings,
                        publicMachines = publicMachines,
                        onSelectCategory = { openCategory(it) },
                        onNavigateQuote = {
                            moreSubTab = 1
                            currentTab = AppTab.MORE
                        },
                        onAskAi = ::askAiScoped,
                        onOpenBuyHub = { activeHub = HomeHub.BUY },
                        onOpenSellHub = { activeHub = HomeHub.SELL },
                        onOpenKaamChahiye = { activeHub = HomeHub.KAAM_CHAHIYE },
                        onOpenStaffChahiye = { activeHub = HomeHub.STAFF_CHAHIYE }
                    )
                }

                AppTab.AARI -> CategoryFlowScreen(
                    category = MainCategory.AARI,
                    strings = strings,
                    currentUserId = "local",
                    defaultName = "",
                    defaultEmail = "",
                    isSignedIn = false,
                    isSaving = false,
                    onRequireSignIn = onSignInClick,
                    onSubmitCustomOrder = { _, done -> done() },
                    onSubmitBuyRequest = { _, done -> done() },
                    onSubmitSellListing = { _, done -> done() },
                    onAskAiScoped = ::askAiScoped,
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )

                AppTab.MULTI -> CategoryFlowScreen(
                    category = MainCategory.MULTI,
                    strings = strings,
                    currentUserId = "local",
                    defaultName = "",
                    defaultEmail = "",
                    isSignedIn = false,
                    isSaving = false,
                    onRequireSignIn = onSignInClick,
                    onSubmitCustomOrder = { _, done -> done() },
                    onSubmitBuyRequest = { _, done -> done() },
                    onSubmitSellListing = { _, done -> done() },
                    onAskAiScoped = ::askAiScoped,
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )

                AppTab.ASSISTANT -> AiAssistantScreen(
                    strings = strings,
                    messages = aiMessages,
                    status = aiStatus,
                    onSendMessage = aiViewModel::sendMessage,
                    onRetry = aiViewModel::retryLastMessage,
                    onClearChat = aiViewModel::clearChat,
                    onOpenNewOrder = { openCategory(MainCategory.AARI) },
                    onOpenParts = { openCategory(MainCategory.PARTS) },
                    onOpenCatalog = {
                        activeHub = HomeHub.BUY
                        currentTab = AppTab.HOME
                    }
                )

                AppTab.MORE -> MoreHubScreen(
                    strings = strings,
                    subTab = moreSubTab,
                    onSelectSubTab = { moreSubTab = it },
                    currentLanguage = currentLanguage,
                    currentUserId = "local",
                    userName = "",
                    userEmail = "",
                    isAdminOwner = false,
                    quotationsState = UiState.Success(localQuotes),
                    paymentsState = UiState.Success(localPayments),
                    isSaving = false,
                    onSaveQuote = { quote, done ->
                        localQuotes = listOf(quote.copy(id = "q_${UUID.randomUUID()}")) + localQuotes
                        showNotice("Saved on device. Sign in with Google for cloud backup.")
                        done()
                    },
                    onDeleteQuote = { id -> localQuotes = localQuotes.filterNot { it.id == id } },
                    onSubmitInquiry = { _, done ->
                        showNotice("Sign in with Google to submit privately to owner.")
                        done()
                    },
                    onSubmitCustomOrder = { _, done -> done() },
                    onSubmitBuyRequest = { _, done -> done() },
                    onSubmitSellListing = { _, done -> done() },
                    onAskAiScoped = ::askAiScoped,
                    onOpenLanguagePicker = onLanguageClick,
                    onOpenPaySheet = { paymentPrefill = it },
                    onShowCommissionSummary = { commissionSummary = it },
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    onSignOut = {},
                    isSignedIn = false,
                    onSignInClick = onSignInClick,
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )
            }
        }
    }

    paymentPrefill?.let { prefill ->
        PaymentCheckoutSheet(
            prefill = prefill,
            strings = strings,
            currentUserId = "local",
            defaultName = "",
            defaultEmail = "",
            isSaving = false,
            onSavePayment = { record, onDone ->
                localPayments = listOf(record.copy(id = "p_${UUID.randomUUID()}")) + localPayments
                showNotice("Payment reference noted for this session.")
                onDone()
            },
            onDismiss = { paymentPrefill = null }
        )
    }
}

@Composable
private fun AuthenticatedAppScaffold(
    uid: String,
    userName: String,
    userEmail: String,
    isEmailVerified: Boolean,
    currentLanguage: AppLanguage,
    publicMachines: List<PublicMachineItem>,
    publicKarigar: List<PublicKarigarItem>,
    aiViewModel: AiAssistantViewModel,
    onLanguageClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }
    val isAdminOwner = remember(userEmail, isEmailVerified) {
        isEmailVerified && userEmail.equals(PricingEngine.OWNER_ADMIN_EMAIL, ignoreCase = true)
    }

    val viewModel: AppViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AppViewModel(
                    repository = EmbroideryRepository(db),
                    currentUserId = uid,
                    userEmail = userEmail,
                    userDisplayName = userName
                )
            }
        }
    )

    LaunchedEffect(currentLanguage.code) {
        viewModel.syncLanguageToProfile(currentLanguage.code)
    }

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStatus by aiViewModel.status.collectAsStateWithLifecycle()

    val quotesState by viewModel.quotations.collectAsStateWithLifecycle()
    val paymentsState by viewModel.payments.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val paymentPrefill by viewModel.paymentSheetPrefill.collectAsStateWithLifecycle()
    val commissionSummary by viewModel.commissionSummary.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var activeHub by remember { mutableStateOf<HomeHub?>(null) }
    var presetCondition by remember { mutableStateOf<ConditionChoice?>(null) }
    var presetAction by remember { mutableStateOf<FlowAction?>(null) }
    var moreSubTab by remember { mutableIntStateOf(0) } // 0=Contact, 1=Quote, 2=Saman, 3=OwnerInbox
    val snackbarHostState = remember { SnackbarHostState() }
    val catalogWithRates = remember(publicMachines) { buildPublicCatalogWithRates(publicMachines) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != AppTab.HOME && commissionSummary == null) {
        BackHandler {
            activeHub = null
            presetCondition = null
            presetAction = null
            currentTab = AppTab.HOME
        }
    }

    fun openCategory(
        category: MainCategory,
        condition: ConditionChoice? = null,
        action: FlowAction? = null
    ) {
        viewModel.closeCommissionSummary()
        activeHub = null
        presetCondition = condition
        presetAction = action
        when (category) {
            MainCategory.AARI -> currentTab = AppTab.AARI
            MainCategory.MULTI -> currentTab = AppTab.MULTI
            MainCategory.PARTS -> {
                moreSubTab = 2
                currentTab = AppTab.MORE
            }
            MainCategory.KARIGAR -> {
                activeHub = HomeHub.KAAM_CHAHIYE
                currentTab = AppTab.HOME
            }
        }
    }

    fun askAiScoped(prompt: String) {
        activeHub = null
        currentTab = AppTab.ASSISTANT
        if (prompt.isNotBlank()) aiViewModel.sendMessage(prompt)
    }

    AppShellLayout(
        strings = strings,
        currentLanguage = currentLanguage,
        currentTab = currentTab,
        snackbarHostState = snackbarHostState,
        onLanguageClick = onLanguageClick,
        onSelectTab = { tab ->
            viewModel.closeCommissionSummary()
            activeHub = null
            presetCondition = null
            presetAction = null
            if (tab == AppTab.MORE && moreSubTab == 2) moreSubTab = 0
            currentTab = tab
        }
    ) {
        val activeSummary = commissionSummary
        if (activeSummary != null) {
            CommissionSummaryScreen(
                summary = activeSummary,
                strings = strings,
                onBack = { viewModel.closeCommissionSummary() },
                onPayNow = { prefill -> viewModel.openPaymentSheet(prefill) }
            )
        } else {
            when (currentTab) {
                AppTab.HOME -> when (activeHub) {
                    HomeHub.BUY -> BuyHubScreen(
                        publicMachines = catalogWithRates,
                        onStartBuyCategory = { cat, cond, act -> openCategory(cat, cond, act) },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.SELL -> SellHubScreen(
                        onStartSellCategory = { cat, cond, act -> openCategory(cat, cond, act) },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.KAAM_CHAHIYE -> KarigarScreen(
                        fixedRole = KarigarRole.SEEKING_WORK,
                        publicKarigar = publicKarigar,
                        currentUserId = uid,
                        defaultName = userName,
                        isSignedIn = true,
                        isSaving = isSaving,
                        onRequireSignIn = {},
                        onSubmitKarigar = { submission, done ->
                            viewModel.submitKarigarSubmission(submission, strings.savedSuccess, done)
                        },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    HomeHub.STAFF_CHAHIYE -> KarigarScreen(
                        fixedRole = KarigarRole.HIRING,
                        publicKarigar = publicKarigar,
                        currentUserId = uid,
                        defaultName = userName,
                        isSignedIn = true,
                        isSaving = isSaving,
                        onRequireSignIn = {},
                        onSubmitKarigar = { submission, done ->
                            viewModel.submitKarigarSubmission(submission, strings.savedSuccess, done)
                        },
                        onAskAi = ::askAiScoped,
                        onBack = { activeHub = null }
                    )
                    null -> HomeScreen(
                        strings = strings,
                        publicMachines = publicMachines,
                        onSelectCategory = { openCategory(it) },
                        onNavigateQuote = {
                            moreSubTab = 1
                            currentTab = AppTab.MORE
                        },
                        onAskAi = ::askAiScoped,
                        onOpenBuyHub = { activeHub = HomeHub.BUY },
                        onOpenSellHub = { activeHub = HomeHub.SELL },
                        onOpenKaamChahiye = { activeHub = HomeHub.KAAM_CHAHIYE },
                        onOpenStaffChahiye = { activeHub = HomeHub.STAFF_CHAHIYE }
                    )
                }

                AppTab.AARI -> CategoryFlowScreen(
                    category = MainCategory.AARI,
                    strings = strings,
                    currentUserId = uid,
                    defaultName = userName,
                    defaultEmail = userEmail,
                    isSignedIn = true,
                    isSaving = isSaving,
                    onRequireSignIn = {},
                    onSubmitCustomOrder = { order, done -> viewModel.submitCustomOrder(order, strings.savedSuccess, done) },
                    onSubmitBuyRequest = { req, done -> viewModel.submitBuyRequest(req, strings.savedSuccess, done) },
                    onSubmitSellListing = { listing, done -> viewModel.submitSellListing(listing, strings.savedSuccess, done) },
                    onAskAiScoped = ::askAiScoped,
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )

                AppTab.MULTI -> CategoryFlowScreen(
                    category = MainCategory.MULTI,
                    strings = strings,
                    currentUserId = uid,
                    defaultName = userName,
                    defaultEmail = userEmail,
                    isSignedIn = true,
                    isSaving = isSaving,
                    onRequireSignIn = {},
                    onSubmitCustomOrder = { order, done -> viewModel.submitCustomOrder(order, strings.savedSuccess, done) },
                    onSubmitBuyRequest = { req, done -> viewModel.submitBuyRequest(req, strings.savedSuccess, done) },
                    onSubmitSellListing = { listing, done -> viewModel.submitSellListing(listing, strings.savedSuccess, done) },
                    onAskAiScoped = ::askAiScoped,
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )

                AppTab.ASSISTANT -> AiAssistantScreen(
                    strings = strings,
                    messages = aiMessages,
                    status = aiStatus,
                    onSendMessage = aiViewModel::sendMessage,
                    onRetry = aiViewModel::retryLastMessage,
                    onClearChat = aiViewModel::clearChat,
                    onOpenNewOrder = { openCategory(MainCategory.AARI) },
                    onOpenParts = { openCategory(MainCategory.PARTS) },
                    onOpenCatalog = {
                        activeHub = HomeHub.BUY
                        currentTab = AppTab.HOME
                    }
                )

                AppTab.MORE -> MoreHubScreen(
                    strings = strings,
                    subTab = moreSubTab,
                    onSelectSubTab = { moreSubTab = it },
                    currentLanguage = currentLanguage,
                    currentUserId = uid,
                    userName = userName,
                    userEmail = userEmail,
                    isAdminOwner = isAdminOwner,
                    quotationsState = quotesState,
                    paymentsState = paymentsState,
                    isSaving = isSaving,
                    onSaveQuote = { quote, done -> viewModel.saveQuotation(quote, strings.savedSuccess, done) },
                    onDeleteQuote = { viewModel.deleteQuotation(it) },
                    onSubmitInquiry = { inq, done -> viewModel.submitInquiry(inq, strings.savedSuccess, done) },
                    onSubmitCustomOrder = { order, done -> viewModel.submitCustomOrder(order, strings.savedSuccess, done) },
                    onSubmitBuyRequest = { req, done -> viewModel.submitBuyRequest(req, strings.savedSuccess, done) },
                    onSubmitSellListing = { listing, done -> viewModel.submitSellListing(listing, strings.savedSuccess, done) },
                    onAskAiScoped = ::askAiScoped,
                    onOpenLanguagePicker = onLanguageClick,
                    onOpenPaySheet = { viewModel.openPaymentSheet(it) },
                    onShowCommissionSummary = { viewModel.openCommissionSummary(it) },
                    onBackToHome = {
                        presetCondition = null
                        presetAction = null
                        currentTab = AppTab.HOME
                    },
                    onSignOut = {
                        val manager = credentialManager
                        if (manager != null) {
                            performSignOut(manager, scope)
                        } else {
                            runCatching { Firebase.auth.signOut() }
                        }
                    },
                    isSignedIn = true,
                    initialCondition = presetCondition,
                    initialAction = presetAction
                )
            }
        }
    }

    paymentPrefill?.let { prefill ->
        PaymentCheckoutSheet(
            prefill = prefill,
            strings = strings,
            currentUserId = uid,
            defaultName = userName,
            defaultEmail = userEmail,
            isSaving = isSaving,
            onSavePayment = { record, onDone -> viewModel.submitPaymentRecord(record, strings.savedSuccess, onDone) },
            onDismiss = { viewModel.closePaymentSheet() }
        )
    }
}

@Composable
private fun MoreHubScreen(
    strings: LocalizedStrings,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    currentLanguage: AppLanguage,
    currentUserId: String,
    userName: String,
    userEmail: String,
    isAdminOwner: Boolean,
    quotationsState: UiState<List<Quotation>>,
    paymentsState: UiState<List<PaymentRecord>>,
    isSaving: Boolean,
    onSaveQuote: (Quotation, () -> Unit) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onSubmitInquiry: (com.example.model.Inquiry, () -> Unit) -> Unit,
    onSubmitCustomOrder: (CustomOrder, () -> Unit) -> Unit,
    onSubmitBuyRequest: (BuyRequest, () -> Unit) -> Unit,
    onSubmitSellListing: (SellListing, () -> Unit) -> Unit,
    onAskAiScoped: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenPaySheet: (PaymentPrefill) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit,
    onBackToHome: () -> Unit,
    onSignOut: () -> Unit,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit = {},
    initialCondition: ConditionChoice? = null,
    initialAction: FlowAction? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val tabItems = remember(isAdminOwner) {
            buildList {
                add(0 to strings.navMore)
                add(1 to "Rate")
                add(2 to "Saman")
                if (isAdminOwner) add(3 to "Inbox")
            }
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                tabItems.forEachIndexed { idx, (tabId, label) ->
                    SegmentedButton(
                        selected = subTab == tabId,
                        onClick = { onSelectSubTab(tabId) },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabItems.size),
                        modifier = Modifier.testTag(
                            when (tabId) {
                                0 -> "more_subtab_contact"
                                1 -> "more_subtab_quote"
                                2 -> "more_subtab_parts"
                                else -> "more_subtab_inbox"
                            }
                        )
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (subTab) {
            0 -> ContactPayScreen(
                strings = strings,
                currentLanguage = currentLanguage,
                currentUserId = currentUserId,
                userName = userName,
                userEmail = userEmail,
                paymentsState = paymentsState,
                isSaving = isSaving,
                onSubmitInquiry = onSubmitInquiry,
                onOpenLanguagePicker = onOpenLanguagePicker,
                onOpenPaySheet = onOpenPaySheet,
                onSignOut = onSignOut,
                isSignedIn = isSignedIn,
                onSignInClick = onSignInClick
            )
            1 -> QuoteAndPriceScreen(
                strings = strings,
                currentUserId = currentUserId,
                defaultCustomerName = userName,
                quotationsState = quotationsState,
                isSaving = isSaving,
                onSaveQuote = onSaveQuote,
                onDeleteQuote = onDeleteQuote,
                onShowCommissionSummary = onShowCommissionSummary
            )
            2 -> CategoryFlowScreen(
                category = MainCategory.PARTS,
                strings = strings,
                currentUserId = currentUserId,
                defaultName = userName,
                defaultEmail = userEmail,
                isSignedIn = isSignedIn,
                isSaving = isSaving,
                onRequireSignIn = onSignInClick,
                onSubmitCustomOrder = onSubmitCustomOrder,
                onSubmitBuyRequest = onSubmitBuyRequest,
                onSubmitSellListing = onSubmitSellListing,
                onAskAiScoped = onAskAiScoped,
                onBackToHome = onBackToHome,
                initialCondition = initialCondition,
                initialAction = initialAction
            )
            3 -> if (isAdminOwner) {
                OwnerInboxScreen()
            }
        }
    }
}

@Composable
private fun AppShellLayout(
    strings: LocalizedStrings,
    currentLanguage: AppLanguage,
    currentTab: AppTab,
    snackbarHostState: SnackbarHostState,
    onLanguageClick: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    content: @Composable () -> Unit
) {
    fun tabLabel(tab: AppTab): String = when (tab) {
        AppTab.HOME -> strings.navHome
        AppTab.AARI -> "Aari"
        AppTab.MULTI -> "Multi"
        AppTab.ASSISTANT -> strings.navAssistant
        AppTab.MORE -> strings.navMore
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.statusBarsPadding()) {
                    BrandTopHeader(
                        strings = strings,
                        currentLanguage = currentLanguage,
                        onLanguageClick = onLanguageClick
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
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
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
                content()
            }
        }
    }
}
