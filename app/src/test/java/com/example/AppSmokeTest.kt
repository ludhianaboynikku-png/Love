package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AssistantStatus
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.BuyRequest
import com.example.model.CatalogShowcaseItem
import com.example.model.CustomOrder
import com.example.model.MachineType
import com.example.model.Quotation
import com.example.model.SellListing
import com.example.ui.CommissionSummaryData
import com.example.ui.CommissionSummarySource
import com.example.ui.PaymentPrefill
import com.example.ui.UiState
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommissionSummaryScreen
import com.example.ui.screens.ContactPayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderAndPartsScreen
import com.example.ui.screens.PaymentCheckoutSheet
import com.example.ui.screens.QuoteAndPriceScreen
import com.example.ui.screens.SellScreen
import com.example.ui.theme.DeepEmbroideryTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun ensureFirebaseInitialized() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("1:411552875519:android:892192f5bf517f83e29dca")
                .setApiKey("AIzaSyDOkJTlIsKWGX4ozFosl_iMcAog9WM5Pvw")
                .setProjectId("gen-lang-client-0571286208")
                .build()
            FirebaseApp.initializeApp(context, options)
        }
    }

    @Test
    fun authScreenAndLanguagePickerRenderAndSwitchCleanly() {
        var lang by mutableStateOf(AppLanguage.ENGLISH)
        var showSheet by mutableStateOf(false)
        composeTestRule.setContent {
            DeepEmbroideryTheme {
                val strings = stringsFor(lang)
                val dir = if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    AuthScreen(
                        strings = strings,
                        currentLanguage = lang,
                        onLanguageClick = { showSheet = true },
                        onAuthSuccess = {}
                    )
                    if (showSheet) {
                        LanguagePickerSheet(
                            currentLanguage = lang,
                            title = strings.selectLanguage,
                            onSelect = {
                                lang = it
                                showSheet = false
                            },
                            onDismiss = { showSheet = false }
                        )
                    }
                }
            }
        }
        composeTestRule.onNodeWithTag("auth_language_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("lang_option_hi").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("auth_language_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("lang_option_ur").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("auth_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_guest_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }

    @Test
    fun allScreensRenderCleanlyWithoutExposingPartyPii() {
        var summary: CommissionSummaryData? = null
        var tab by mutableStateOf(0)
        val strings = stringsFor(AppLanguage.ENGLISH)
        val showcase = listOf(
            CatalogShowcaseItem(
                id = "c1",
                title = "12H Multi Standard",
                company = "Any Brand",
                machineType = MachineType.MULTI,
                heads = 12,
                needles = 9,
                year = 2025,
                areaSize = "400 × 800 mm",
                conditionLabel = "New / Used Available",
                priceHintInr = 1_150_000L
            )
        )
        val sampleSell = SellListing(
            id = "s1",
            userId = "u1",
            model = "12H Seq",
            machineType = "MULTI_SEQUENCE",
            heads = 12L,
            year = 2024L,
            state = "Punjab",
            country = "India",
            estimatedRate = 1_000_000L,
            askingRate = 950_000L,
            commissionAmount = 19_000L,
            sellerName = "Private Party",
            sellerMobile = "9876543210",
            address = "Secret Street 123"
        )
        val sampleBuy = BuyRequest(
            id = "b1",
            userId = "u1",
            preferredCompany = "Any",
            machineType = "ANY",
            preferredArea = "Ludhiana",
            budgetMax = 600_000L,
            estimatedCommission = 12_000L
        )
        val sampleOrder = CustomOrder(
            id = "o1",
            userId = "u1",
            orderKind = "NEW_MACHINE",
            company = "Tajima",
            machineType = "AARI",
            heads = 39L,
            areaSize = "500 × 1200 mm",
            itemTitle = "Tajima 39H Aari"
        )
        val sampleQuote = Quotation(
            id = "q1",
            userId = "u1",
            modelLabel = "12H Multi",
            machineType = "MULTI",
            heads = 12L,
            needles = 9L,
            calculatedPrice = 1_150_000L,
            commissionAmount = 23_000L
        )

        composeTestRule.setContent {
            DeepEmbroideryTheme {
                when (tab) {
                    0 -> AiAssistantScreen(
                        strings = strings,
                        messages = emptyList(),
                        status = AssistantStatus.Idle,
                        onSendMessage = {},
                        onRetry = {},
                        onClearChat = {},
                        onOpenNewOrder = { tab = 3 },
                        onOpenParts = { tab = 3 },
                        onOpenCatalog = { tab = 1 }
                    )

                    1 -> HomeScreen(
                        strings = strings,
                        publicMachines = listOf(
                            com.example.model.PublicMachineItem(
                                id = "c1",
                                category = "MULTI",
                                machineType = "MULTI",
                                condition = "OLD",
                                title = "12H Multi Standard",
                                heads = 12L,
                                needles = 9L,
                                year = 2024L,
                                areaSize = "400 × 800 mm"
                            )
                        ),
                        onSelectCategory = { tab = 3 },
                        onNavigateQuote = { tab = 4 }
                    )
                    2 -> SellScreen(
                        strings = strings,
                        currentUserId = "u1",
                        defaultName = "Deep",
                        defaultEmail = "d@example.com",
                        listingsState = UiState.Success(listOf(sampleSell)),
                        isSaving = false,
                        onSubmitListing = { _, done -> done() },
                        onDeleteListing = {},
                        onShowCommissionSummary = { summary = it; tab = 7 }
                    )
                    3 -> OrderAndPartsScreen(
                        strings = strings,
                        currentUserId = "u1",
                        defaultName = "Deep",
                        defaultEmail = "d@example.com",
                        customOrdersState = UiState.Success(listOf(sampleOrder)),
                        buyRequestsState = UiState.Success(listOf(sampleBuy)),
                        isSaving = false,
                        onSubmitCustomOrder = { _, done -> done() },
                        onDeleteCustomOrder = {},
                        onSubmitBuyRequest = { _, done -> done() },
                        onDeleteBuyRequest = {},
                        onShowCommissionSummary = { summary = it; tab = 7 }
                    )
                    4 -> QuoteAndPriceScreen(
                        strings = strings,
                        currentUserId = "u1",
                        defaultCustomerName = "Deep",
                        quotationsState = UiState.Success(listOf(sampleQuote)),
                        isSaving = false,
                        onSaveQuote = { _, done -> done() },
                        onDeleteQuote = {},
                        onShowCommissionSummary = { summary = it; tab = 7 }
                    )
                    5 -> ContactPayScreen(
                        strings = strings,
                        currentLanguage = AppLanguage.ENGLISH,
                        currentUserId = "u1",
                        userName = "Deep",
                        userEmail = "d@example.com",
                        paymentsState = UiState.Success(emptyList()),
                        isSaving = false,
                        onSubmitInquiry = { _, done -> done() },
                        onOpenLanguagePicker = {},
                        onOpenPaySheet = {},
                        onSignOut = {}
                    )
                    6 -> PaymentCheckoutSheet(
                        prefill = PaymentPrefill("Machine Booking", 1_150_000L, 23_000L),
                        strings = strings,
                        currentUserId = "u1",
                        defaultName = "Deep",
                        defaultEmail = "d@example.com",
                        isSaving = false,
                        onSavePayment = { _, done -> done() },
                        onDismiss = {}
                    )
                    7 -> CommissionSummaryScreen(
                        summary = summary ?: CommissionSummaryData(
                            CommissionSummarySource.NEW_ORDER,
                            "Tajima 39H Aari",
                            3_600_000L,
                            72_000L,
                            listOf("Working Area" to "500 × 1200 mm")
                        ),
                        strings = strings,
                        onBack = { tab = 1 },
                        onPayNow = { tab = 6 }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("assistant_whatsapp_link_button").assertIsDisplayed()
        composeTestRule.runOnIdle { tab = 1 }
        composeTestRule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("9876543210", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Secret Street", substring = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.runOnIdle { tab = 2 }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { tab = 3 }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { tab = 4 }
        composeTestRule.onNodeWithTag("quote_tab_1").performClick()
        composeTestRule.runOnIdle { tab = 5 }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { tab = 6 }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { tab = 7 }
        composeTestRule.onNodeWithTag("commission_summary_card").performScrollTo().assertIsDisplayed()
    }
}
