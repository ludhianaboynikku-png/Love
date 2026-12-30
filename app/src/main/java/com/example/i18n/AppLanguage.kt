package com.example.i18n

import com.example.model.MachineType

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "हिन्दी", "Hindi"),
    PUNJABI("pa", "ਪੰਜਾਬੀ", "Punjabi"),
    GUJARATI("gu", "ગુજરાતી", "Gujarati"),
    URDU("ur", "اردو", "Urdu", isRtl = true),
    CHINESE("zh", "中文", "Chinese"),
    SPANISH("es", "Español", "Spanish"),
    ARABIC("ar", "العربية", "Arabic", isRtl = true),
    FRENCH("fr", "Français", "French"),
    BENGALI("bn", "বাংলা", "Bengali"),
    MARATHI("mr", "मराठी", "Marathi"),
    TAMIL("ta", "தமிழ்", "Tamil"),
    TELUGU("te", "తెలుగు", "Telugu"),
    RUSSIAN("ru", "Русский", "Russian");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class LocalizedStrings(
    val brandName: String,
    val tagline: String,
    val navHome: String,
    val navQuote: String,
    val navSell: String,
    val navBuy: String,
    val navMore: String,
    val signInTitle: String,
    val signInSubtitle: String,
    val signInWithGoogle: String,
    val signOut: String,
    val selectLanguage: String,
    val quickSell: String,
    val quickBuy: String,
    val quickQuote: String,
    val quickPay: String,
    val commissionTitle: String,
    val tier1Label: String,
    val tier2Label: String,
    val tier3Label: String,
    val tier1Value: String,
    val tier2Value: String,
    val tier3Value: String,
    val priceListTitle: String,
    val quotationTitle: String,
    val newPriceLabel: String,
    val usedRangeLabel: String,
    val calculatedRateLabel: String,
    val customRateLabel: String,
    val commissionLabel: String,
    val netPayoutLabel: String,
    val totalPayableLabel: String,
    val machineTypeLabel: String,
    val typeMulti: String,
    val typeMultiSeq: String,
    val typeMultiSeqCoding: String,
    val typeAari: String,
    val typeSequence: String,
    val typeAny: String,
    val aariAreaLabel: String,
    val companyOptionalLabel: String,
    val modelLabel: String,
    val headsLabel: String,
    val needlesLabel: String,
    val yearLabel: String,
    val ageYearsLabel: String,
    val stateLabel: String,
    val countryLabel: String,
    val addressLabel: String,
    val nameLabel: String,
    val emailLabel: String,
    val mobileLabel: String,
    val notesLabel: String,
    val preferredAreaLabel: String,
    val budgetMinLabel: String,
    val budgetMaxLabel: String,
    val pickPhoto: String,
    val pickVideo: String,
    val photoSelected: String,
    val videoSelected: String,
    val submitSell: String,
    val submitBuy: String,
    val saveQuote: String,
    val shareWhatsApp: String,
    val proceedPayment: String,
    val myListings: String,
    val myRequests: String,
    val savedQuotes: String,
    val contactTitle: String,
    val contactFormTitle: String,
    val subjectLabel: String,
    val messageLabel: String,
    val sendInquiry: String,
    val whatsappBtn: String,
    val callBtn: String,
    val facebookBtn: String,
    val paymentTitle: String,
    val paymentSubtitle: String,
    val paymentHistory: String,
    val payViaUpi: String,
    val payViaGateway: String,
    val payViaBank: String,
    val utrLabel: String,
    val upiIdLabel: String,
    val recordPayment: String,
    val emptyState: String,
    val savedSuccess: String,
    val deleteLabel: String,
    val requiredFieldsHint: String,
    val secureCloudBadge: String,
    val verifiedOwnerLabel: String,
    val navAssistant: String = "Assistant",
    val navOrder: String = "Order",
    val newMachineOrderTitle: String = "New Machine Order",
    val partsOrderTitle: String = "New / Old Saman",
    val usedBuyTitle: String = "Used Buy",
    val buyNowWhatsApp: String = "Buy on WhatsApp",
    val openWhatsAppLink: String = "Open WhatsApp",
    val assistantTitle: String = "AI Assistant",
    val assistantSubtitle: String = "Ask anything about machines, parts, specs & orders",
    val assistantHint: String = "Type your question in any language...",
    val requiredAreaLabel: String = "Working Area (Width × Height mm) *",
    val areaRequiredError: String = "Please enter Width × Height working area (mm).",
    val conditionNew: String = "New",
    val conditionOld: String = "Old",
    val conditionAny: String = "Any",
    val showcaseTitle: String = "Machines Gallery",
    val privacyBadgeText: String = "Photos & videos only • Direct WhatsApp deal"
) {
    fun machineTypeName(type: MachineType): String = when (type) {
        MachineType.MULTI -> typeMulti
        MachineType.MULTI_SEQUENCE -> typeMultiSeq
        MachineType.MULTI_SEQUENCE_CODING -> typeMultiSeqCoding
        MachineType.AARI -> typeAari
        MachineType.SEQUENCE -> typeSequence
        MachineType.ANY -> typeAny
    }
}

fun stringsFor(language: AppLanguage): LocalizedStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.HINDI -> HindiStrings
    AppLanguage.PUNJABI -> PunjabiStrings
    AppLanguage.GUJARATI -> GujaratiStrings
    AppLanguage.URDU -> UrduStrings
    AppLanguage.CHINESE -> ChineseStrings
    AppLanguage.SPANISH -> SpanishStrings
    AppLanguage.ARABIC -> ArabicStrings
    AppLanguage.FRENCH -> FrenchStrings
    AppLanguage.BENGALI -> BengaliStrings
    AppLanguage.MARATHI -> MarathiStrings
    AppLanguage.TAMIL -> TamilStrings
    AppLanguage.TELUGU -> TeluguStrings
    AppLanguage.RUSSIAN -> RussianStrings
}
