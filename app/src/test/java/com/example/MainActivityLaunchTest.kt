package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun assertNoVisiblePhoneNumber() {
        val withSpaces = rule.onAllNodesWithText("9988 333 050", substring = true).fetchSemanticsNodes()
        val rawDigits = rule.onAllNodesWithText("9988333050", substring = true).fetchSemanticsNodes()
        assertTrue("Phone number with spaces must not be visible", withSpaces.isEmpty())
        assertTrue("Raw phone digits must not be visible", rawDigits.isEmpty())
    }

    private fun pickLanguageIfShown(tag: String = "startup_lang_en") {
        val overlayNodes = rule.onAllNodes(hasTestTag("startup_language_dialog")).fetchSemanticsNodes()
        if (overlayNodes.isNotEmpty()) {
            rule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            rule.waitForIdle()
        }
    }

    @Test
    fun appOpensOnHomeWithSearchSeparateCategoriesAndNoVisiblePhone() {
        // 0. Fresh launch shows Language selection first; subsequent launches open straight into Home with saved language welcome.
        pickLanguageIfShown("startup_lang_en")

        // 1. Default landing screen is HOME with always-visible AI orb, top search bar, NO top message icon, and zero visible phone digits.
        rule.onNodeWithTag("floating_ai_orb").assertIsDisplayed()
        assertTrue(
            "Top header message/WhatsApp icon must be removed",
            rule.onAllNodes(hasTestTag("header_whatsapp_logo_button")).fetchSemanticsNodes().isEmpty()
        )
        rule.onNodeWithTag("brand_logo_whatsapp_button").assertIsDisplayed()
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
        assertNoVisiblePhoneNumber()

        // Tapping floating AI orb opens chat dialog cleanly and minimizes back to Home.
        rule.onNodeWithTag("floating_ai_orb").performClick()
        rule.onNodeWithTag("floating_ai_chat_dialog").assertIsDisplayed()
        rule.onNodeWithTag("floating_ai_chat_close").performClick()
        rule.onNodeWithTag("floating_ai_orb").assertIsDisplayed()

        // Search filters strictly privacy-safe machine cards (photo, video, category, area only).
        rule.onNodeWithTag("home_area_search_input").performTextInput("Aari")
        rule.waitForIdle()
        assertNoVisiblePhoneNumber()
        rule.onNodeWithTag("home_search_clear_button").performClick()

        // Check AI bar and 3 separate category doors on Home.
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_aari_card"))
        rule.onNodeWithTag("cat_aari_card").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_multi_card"))
        rule.onNodeWithTag("cat_multi_card").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_parts_card"))
        rule.onNodeWithTag("cat_parts_card").assertIsDisplayed()

        // 2. Aari category flow: strictly Aari -> New -> customer-entered Length x Width + final details.
        rule.onNodeWithTag("nav_aari").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_heads_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("cat_area_length").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("cat_area_width").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("cat_area_length_swap").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("cat_area_length_alt_toggle").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_area_length_alt").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("cat_area_width_alt").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("final_address_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("final_email_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("final_mobile_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("final_location_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("submit_category_new_button").performScrollTo().performClick()
        rule.onNodeWithTag("cat_form_error").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("floating_ai_bubble").assertIsDisplayed()

        // 3. Multi category flow: strictly Multi -> Old -> Buy vs Sell choice.
        rule.onNodeWithTag("nav_multi").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_old").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_action_buy").assertIsDisplayed()
        rule.onNodeWithTag("cat_action_sell").assertIsDisplayed()

        // 4. AI Assistant tab works and Back returns to HOME.
        rule.onNodeWithTag("nav_assistant").assertIsDisplayed().performClick()
        rule.onNodeWithTag("assistant_input_field").assertIsDisplayed()
        rule.onNodeWithTag("assistant_whatsapp_link_button").assertIsDisplayed()
        assertNoVisiblePhoneNumber()
        rule.runOnUiThread {
            rule.activity.onBackPressedDispatcher.onBackPressed()
        }
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()

        // 5. More tab: Contact, Rate, Saman (Owner Inbox hidden when signed out).
        rule.onNodeWithTag("nav_more").assertIsDisplayed().performClick()
        assertNoVisiblePhoneNumber()
        rule.onNodeWithTag("more_subtab_parts").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_action_buy").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_action_sell"))
        rule.onNodeWithTag("cat_action_sell").assertIsDisplayed()
        rule.onNodeWithTag("more_subtab_quote").assertIsDisplayed().performClick()
        rule.onNodeWithTag("quote_area_length").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("quote_area_width").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("more_subtab_contact").assertIsDisplayed().performClick()
        assertTrue(rule.onAllNodesWithText("Inbox", substring = false).fetchSemanticsNodes().isEmpty())

        // Live language switch keeps phone number hidden.
        rule.onNodeWithTag("language_picker_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("lang_option_hi").assertIsDisplayed().performClick()
        assertNoVisiblePhoneNumber()

        // Verify Floating AI chat also dismisses cleanly via system Back press.
        rule.onNodeWithTag("floating_ai_orb").assertIsDisplayed().performClick()
        rule.onNodeWithTag("floating_ai_chat_dialog").assertIsDisplayed()
        rule.runOnUiThread {
            rule.activity.onBackPressedDispatcher.onBackPressed()
        }
        rule.waitForIdle()
        rule.onNodeWithTag("floating_ai_orb").assertIsDisplayed()
    }

    @Test
    fun buyAndSellHubsAndPartsElectronicMechanicalFlowWork() {
        pickLanguageIfShown("startup_lang_en")

        // Separate Buy Hub on Home
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_buy_card"))
        rule.onNodeWithTag("home_buy_card").assertIsDisplayed().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("buy_hub_screen").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("buy_hub_search"))
        rule.onNodeWithTag("buy_hub_search").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("buy_filter_AARI"))
        rule.onNodeWithTag("buy_filter_AARI").assertIsDisplayed().performClick()
        assertNoVisiblePhoneNumber()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("buy_hub_back"))
        rule.onNodeWithTag("buy_hub_back").assertIsDisplayed().performClick()

        // Separate Sell Hub -> Sell Saman (Wholesale / Single) -> New Saman -> Electronic Banner
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_sell_card"))
        rule.onNodeWithTag("home_sell_card").assertIsDisplayed().performClick()
        rule.onNodeWithTag("sell_hub_screen").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("sell_hub_parts"))
        rule.onNodeWithTag("sell_hub_parts").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed().performClick()

        // Action SELL is retained -> PartsCategoryForm opens directly with Wholesale + Electronic/Mechanical banner
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("parts_type_banner"))
        rule.onNodeWithTag("parts_type_banner").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("parts_kind_electronic"))
        rule.onNodeWithTag("parts_kind_electronic").assertIsDisplayed().performClick()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("parts_sale_wholesale"))
        rule.onNodeWithTag("parts_sale_wholesale").assertIsDisplayed()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_parts_rate_input"))
        rule.onNodeWithTag("cat_parts_rate_input").assertIsDisplayed()
        rule.onNodeWithTag("cat_parts_qty_input").assertIsDisplayed()
        assertNoVisiblePhoneNumber()

        // Back returns cleanly to New/Old choice, then Home
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_back_button"))
        rule.onNodeWithTag("cat_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed()
        rule.onNodeWithTag("cat_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
    }

    @Test
    fun startupLanguageOverlayDismissesViaBackWithoutBlocking() {
        val overlayShown = rule.onAllNodes(hasTestTag("startup_language_dialog")).fetchSemanticsNodes().isNotEmpty()
        if (overlayShown) {
            rule.runOnUiThread {
                rule.activity.onBackPressedDispatcher.onBackPressed()
            }
            rule.waitForIdle()
        }
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
        rule.onNodeWithTag("nav_aari").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cat_choice_new").assertIsDisplayed()
        rule.onNodeWithTag("cat_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
    }

    @Test
    fun karigarCategoryFlowHasBothRolesMultiAariAndZeroPii() {
        pickLanguageIfShown("startup_lang_en")

        // 1. Separate "Kaam Chahiye" category (Workers looking for work)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_kaam_chahiye_card"))
        rule.onNodeWithTag("cat_kaam_chahiye_card").assertIsDisplayed().performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("kaam_seeking_screen").assertIsDisplayed()
        rule.onNodeWithTag("karigar_privacy_banner").assertIsDisplayed()
        rule.onNodeWithTag("karigar_worker_filter_helper").assertIsDisplayed()
        rule.onNodeWithTag("karigar_worker_filter_operator").assertIsDisplayed()
        rule.onNodeWithTag("karigar_machine_filter_multi").assertIsDisplayed()
        rule.onNodeWithTag("karigar_machine_filter_aari").assertIsDisplayed()
        rule.onNodeWithTag("karigar_tab_form").assertIsDisplayed().performClick()
        rule.onNodeWithTag("karigar_form_worker_karigar").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_worker_operator").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_worker_helper").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithTag("karigar_form_machine_multi").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_machine_aari").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithTag("karigar_current_area_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_count_plus").assertIsDisplayed().performClick()
        rule.onNodeWithTag("karigar_count_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_name_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_preferred_area_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_salary_1_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_salary_2_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_mobile_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_address_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_ask_ai_button").performScrollTo()
        rule.onNodeWithTag("submit_karigar_button").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("karigar_form_error").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("floating_ai_bubble").assertIsDisplayed()
        assertNoVisiblePhoneNumber()

        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("karigar_back_button"))
        rule.onNodeWithTag("karigar_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()

        // 2. Separate "Staff Chahiye" category (Factories hiring Karigar / Operator / Helper)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("cat_staff_chahiye_card"))
        rule.onNodeWithTag("cat_staff_chahiye_card").assertIsDisplayed().performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("staff_hiring_screen").assertIsDisplayed()
        rule.onNodeWithTag("karigar_worker_filter_helper").assertIsDisplayed()
        rule.onNodeWithTag("karigar_machine_filter_multi").assertIsDisplayed()
        rule.onNodeWithTag("karigar_machine_filter_aari").assertIsDisplayed()
        rule.onNodeWithTag("karigar_tab_form").assertIsDisplayed().performClick()
        rule.onNodeWithTag("karigar_form_worker_karigar").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_worker_operator").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_worker_helper").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_machine_multi").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_form_machine_aari").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_count_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_salary_1_input").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("karigar_salary_2_input").performScrollTo().assertIsDisplayed()
        assertNoVisiblePhoneNumber()

        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("karigar_back_button"))
        rule.onNodeWithTag("karigar_back_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("home_area_search_input").assertIsDisplayed()
    }
}
