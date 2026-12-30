package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class MainCategory(val code: String, val displayLabel: String) {
    AARI("AARI", "Aari"),
    MULTI("MULTI", "Multi"),
    PARTS("PARTS", "Saman / Parts"),
    KARIGAR("KARIGAR", "Karigar")
}

enum class ConditionChoice(val code: String, val displayLabel: String) {
    NEW("NEW", "New"),
    OLD("OLD", "Old")
}

enum class FlowAction(val code: String, val displayLabel: String) {
    BUY("BUY", "Buy"),
    SELL("SELL", "Sell")
}

enum class MachineType(val code: String) {
    MULTI("MULTI"),
    MULTI_SEQUENCE("MULTI_SEQUENCE"),
    MULTI_SEQUENCE_CODING("MULTI_SEQUENCE_CODING"),
    AARI("AARI"),
    SEQUENCE("SEQUENCE"),
    ANY("ANY");

    companion object {
        val multiOnlyTypes: List<MachineType> = listOf(
            MULTI, MULTI_SEQUENCE, MULTI_SEQUENCE_CODING
        )
        val sellAndQuoteTypes: List<MachineType> = listOf(
            MULTI, MULTI_SEQUENCE, MULTI_SEQUENCE_CODING, AARI, SEQUENCE
        )
        val buyerTypes: List<MachineType> = listOf(
            ANY, MULTI, MULTI_SEQUENCE, MULTI_SEQUENCE_CODING, AARI, SEQUENCE
        )
        fun fromCode(raw: String?): MachineType =
            entries.firstOrNull { it.code == raw } ?: MULTI
    }
}

object AariAreas {
    val allBrands = listOf(
        "Tajima", "Barudan", "SWF", "ZSK", "Feiya",
        "Maya", "Jack", "Richpeace", "Brother", "SinFu",
        "Lejia", "Promaker", "Usha", "Any Brand"
    )

    val headOptions = listOf(1, 2, 4, 6, 8, 9, 12, 15, 18, 20, 24)
    val aariHeadOptions = listOf(1, 2, 4, 6, 8, 9, 12, 15, 18, 20, 24, 28, 30, 32, 36, 39)
    val multiHeadOptions = listOf(1, 2, 4, 6, 8, 9, 12, 15, 18, 20, 24)
    val needleOptions = listOf(6, 9, 12, 15)
}

object PartsCategories {
    val all = listOf(
        "Main Board / Computer Panel",
        "Rotary Hook / Shuttle / Bobbin",
        "Servo Motor / Drive / Belt",
        "Frame / Pantograph / Clamp",
        "Sequence / Coding Attachment",
        "Thread / Zari / Needles",
        "Tension / Sensor / Power Supply",
        "Other Saman"
    )
    val conditions = listOf("NEW", "OLD", "ANY")
}

@Keep
@IgnoreExtraProperties
data class CustomOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderKind: String = "NEW_MACHINE", // NEW_MACHINE or PARTS
    val company: String = "",
    val machineType: String = "MULTI",
    val heads: Long = 12L,
    val areaSize: String = "",
    val condition: String = "NEW", // NEW, OLD, ANY
    val category: String = "",
    val itemTitle: String = "",
    val quantity: Long = 1L,
    val estimatedRate: Long = 0L,
    val contactEmail: String = "",
    val contactMobile: String = "",
    val contactAddress: String = "",
    val notes: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Strictly privacy-safe machine catalog item for browsing.
 * Intentionally holds NO seller/party name, phone, email, or address.
 */
data class CatalogShowcaseItem(
    val id: String,
    val title: String,
    val company: String,
    val machineType: MachineType,
    val heads: Int,
    val needles: Int,
    val year: Int,
    val areaSize: String,
    val conditionLabel: String,
    val priceHintInr: Long,
    val photoUri: String = "",
    val videoUri: String = "",
    val fallbackDrawableRes: Int = 0
)

/**
 * Zero-PII Firestore projection stored in /public_machines.
 * Holds ONLY photo, video, category, model/machine info, working area size, and rate (INR).
 */
@Keep
@IgnoreExtraProperties
data class PublicMachineItem(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val category: String = "MULTI", // AARI or MULTI
    val machineType: String = "MULTI",
    val condition: String = "OLD", // NEW or OLD
    val title: String = "",
    val company: String = "",
    val heads: Long = 12L,
    val needles: Long = 9L,
    val year: Long = 2024L,
    val areaSize: String = "",
    val rateInr: Long = 0L,
    val photoRef: String = "",
    val videoRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val mobile: String = "",
    val address: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SellListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val company: String = "",
    val model: String = "",
    val machineType: String = "MULTI",
    val aariArea: String = "",
    val heads: Long = 12L,
    val needles: Long = 9L,
    val year: Long = 2024L,
    val state: String = "",
    val country: String = "India",
    val address: String = "",
    val estimatedRate: Long = 0L,
    val askingRate: Long = 0L,
    val commissionAmount: Long = 0L,
    val netPayout: Long = 0L,
    val sellerName: String = "",
    val sellerEmail: String = "",
    val sellerMobile: String = "",
    val notes: String = "",
    val photoRef: String = "",
    val videoRef: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BuyRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredCompany: String = "",
    val machineType: String = "ANY",
    val aariArea: String = "",
    val preferredArea: String = "",
    val headsRequired: Long = 0L,
    val budgetMin: Long = 0L,
    val budgetMax: Long = 0L,
    val estimatedCommission: Long = 0L,
    val buyerName: String = "",
    val buyerEmail: String = "",
    val buyerMobile: String = "",
    val buyerAddress: String = "",
    val notes: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Quotation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelLabel: String = "",
    val machineType: String = "MULTI",
    val aariArea: String = "",
    val heads: Long = 12L,
    val needles: Long = 9L,
    val newPriceBase: Long = 0L,
    val machineAgeYears: Long = 0L,
    val calculatedPrice: Long = 0L,
    val customRate: Long = 0L,
    val commissionAmount: Long = 0L,
    val totalPayable: Long = 0L,
    val customerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Inquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val mobile: String = "",
    val address: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceTitle: String = "",
    val machineAmount: Long = 0L,
    val commissionAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val paymentMethod: String = "UPI_INTENT",
    val transactionRef: String = "",
    val payerName: String = "",
    val payerEmail: String = "",
    val payerMobile: String = "",
    val status: String = "PENDING_VERIFICATION",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class KarigarRole(val code: String, val label: String) {
    SEEKING_WORK("SEEKING_WORK", "Kaam Chahiye"),
    HIRING("HIRING", "Karigar / Helper Chahiye")
}

enum class KarigarWorkerType(val code: String, val label: String) {
    KARIGAR("KARIGAR", "Karigar"),
    OPERATOR("OPERATOR", "Operator"),
    HELPER("HELPER", "Helper");

    companion object {
        fun fromCode(raw: String?): KarigarWorkerType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: KARIGAR
    }
}

/**
 * Strictly zero-PII public Karigar / Operator / Helper projection stored in /public_karigar.
 * ONLY stores role (SEEKING_WORK / HIRING), workerType (KARIGAR / OPERATOR / HELPER),
 * machineCategory (MULTI / AARI), personCount, displayName, and 1/2-machine salary in INR.
 * NO mobile, phone, email, address, current area, preferred area, or location allowed.
 */
@Keep
@IgnoreExtraProperties
data class PublicKarigarItem(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val role: String = "SEEKING_WORK", // SEEKING_WORK or HIRING
    val workerType: String = "KARIGAR", // KARIGAR, OPERATOR, or HELPER
    val machineCategory: String = "MULTI", // MULTI or AARI
    val personCount: Long = 1L,
    val displayName: String = "",
    val salaryOneMachineInr: Long = 0L,
    val salaryTwoMachinesInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Private full Karigar / Operator / Helper submission stored under /users/{userId}/karigar_submissions.
 * Full details (current area, preferred area, mobile, address, notes) are visible ONLY to
 * the submitting user and the verified Owner Inbox (ludhiana.boy.nikku@gmail.com).
 */
@Keep
@IgnoreExtraProperties
data class KarigarSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "SEEKING_WORK", // SEEKING_WORK or HIRING
    val workerType: String = "KARIGAR", // KARIGAR, OPERATOR, or HELPER
    val machineCategory: String = "MULTI", // MULTI or AARI
    val personCount: Long = 1L,
    val name: String = "",
    val currentArea: String = "",
    val preferredArea: String = "",
    val salaryOneMachineInr: Long = 0L,
    val salaryTwoMachinesInr: Long = 0L,
    val mobile: String = "",
    val address: String = "",
    val notes: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PaymentMethod(val code: String) {
    UPI_INTENT("UPI_INTENT"),
    RAZORPAY_CHECKOUT("RAZORPAY_CHECKOUT"),
    BANK_TRANSFER("BANK_TRANSFER")
}

data class PriceListItem(
    val title: String,
    val machineType: MachineType,
    val heads: Int,
    val needles: Int,
    val area: String,
    val newPriceInr: Long,
    val usedPriceLowInr: Long,
    val usedPriceHighInr: Long
)

data class QuoteBreakdown(
    val newPriceBase: Long,
    val depreciatedRate: Long,
    val effectiveRate: Long,
    val commissionAmount: Long,
    val netSellerPayout: Long,
    val totalBuyerPayable: Long,
    val commissionTierLabel: String
)

object PricingEngine {
    const val OWNER_WHATSAPP_NUMBER = "919988333050"
    const val OWNER_ADMIN_EMAIL = "ludhiana.boy.nikku@gmail.com"
    const val OWNER_FACEBOOK_URL = "https://www.facebook.com/share/1CDF6Ko63p/"
    const val BRAND_TITLE = "Deep Computer Embroidery"
    const val RATE_DISCLAIMER = "High Speed Rate • + GST • Rate varies as per Dollar (USD) rate"
    const val SLOW_SPEED_NOTE = "Slow speed / normal machines are currently not coming from China, which is why they are cheaper."

    /**
     * Exact commission rule requested by Deep Computer Embroidery:
     * - Below ₹3,00,000 => ₹6,000 flat
     * - ₹3,00,000 to ₹4,50,000 => ₹10,000 flat
     * - Above ₹4,50,000 => 2% of machine price
     */
    fun calculateCommission(priceInr: Long): Long {
        if (priceInr <= 0L) return 0L
        return when {
            priceInr < 300_000L -> 6_000L
            priceInr <= 450_000L -> 10_000L
            else -> (priceInr * 0.02).roundToLong()
        }
    }

    fun commissionTierCode(priceInr: Long): String = when {
        priceInr < 300_000L -> "FLAT_6000"
        priceInr <= 450_000L -> "FLAT_10000"
        else -> "PERCENT_2"
    }

    /**
     * Baseline new High Speed machine pricing tuned to ₹14 Lakh + GST for a 12-head 9-needle Multi machine.
     * Slow speed / normal machines are currently not coming from China, hence they are cheaper.
     * Final rates vary up/down based on USD (Dollar) exchange rate.
     */
    fun estimateNewMachinePrice(
        machineType: MachineType,
        heads: Int,
        needles: Int,
        aariArea: String = ""
    ): Long {
        val safeHeads = when (machineType) {
            MachineType.AARI -> heads.coerceIn(1, 39)
            else -> heads.coerceIn(1, 24)
        }
        val safeNeedles = needles.coerceIn(1, 24)
        val type = if (machineType == MachineType.ANY) MachineType.MULTI else machineType

        val headBase = when (type) {
            MachineType.AARI -> when {
                safeHeads <= 1 -> 320_000L
                safeHeads <= 2 -> 470_000L
                safeHeads <= 4 -> 700_000L
                safeHeads <= 6 -> 950_000L
                else -> 950_000L + (safeHeads - 6) * 100_000L
            }
            else -> when {
                safeHeads <= 1 -> 340_000L
                safeHeads <= 2 -> 510_000L
                safeHeads <= 4 -> 750_000L
                safeHeads <= 6 -> 960_000L
                safeHeads <= 9 -> 1_180_000L
                safeHeads <= 12 -> 1_400_000L
                safeHeads <= 15 -> 1_660_000L
                safeHeads <= 18 -> 1_940_000L
                safeHeads <= 20 -> 2_140_000L
                else -> 2_140_000L + (safeHeads - 20) * 105_000L
            }
        }

        val attachmentPremium = when (type) {
            MachineType.MULTI -> 0L
            MachineType.SEQUENCE -> 90_000L
            MachineType.MULTI_SEQUENCE -> 160_000L
            MachineType.MULTI_SEQUENCE_CODING -> 290_000L
            MachineType.AARI -> when {
                aariArea.contains("600") -> 180_000L
                aariArea.contains("500") -> 130_000L
                aariArea.contains("450") -> 95_000L
                aariArea.contains("400") -> 65_000L
                aariArea.contains("350") -> 35_000L
                else -> 0L
            }
            MachineType.ANY -> 0L
        }

        val needleAdjustment = (safeNeedles - 9) * 18_000L
        return (headBase + attachmentPremium + needleAdjustment).coerceAtLeast(150_000L)
    }

    /**
     * Estimates resale value from age (years) and calculates exact commission breakdown.
     */
    fun calculateQuote(
        machineType: MachineType,
        heads: Int,
        needles: Int,
        ageYears: Int,
        aariArea: String = "",
        customRateOverride: Long? = null
    ): QuoteBreakdown {
        val newBase = estimateNewMachinePrice(machineType, heads, needles, aariArea)
        val clampedAge = ageYears.coerceIn(0, 25)
        val retention = when (clampedAge) {
            0 -> 1.00
            1 -> 0.86
            2 -> 0.74
            3 -> 0.64
            4 -> 0.56
            5 -> 0.49
            6 -> 0.43
            7 -> 0.38
            8 -> 0.34
            9 -> 0.31
            else -> (0.31 - (clampedAge - 9) * 0.015).coerceAtLeast(0.18)
        }
        val depreciated = ((newBase * retention) / 1000.0).roundToLong() * 1000L
        val effective = customRateOverride?.takeIf { it > 0L } ?: depreciated
        val commission = calculateCommission(effective)
        val netPayout = (effective - commission).coerceAtLeast(0L)
        return QuoteBreakdown(
            newPriceBase = newBase,
            depreciatedRate = depreciated,
            effectiveRate = effective,
            commissionAmount = commission,
            netSellerPayout = netPayout,
            totalBuyerPayable = effective + commission,
            commissionTierLabel = commissionTierCode(effective)
        )
    }

    private val HEADS_REGEX = Regex("""(\d{1,2})\s*[hH](?:ead)?""")

    /**
     * Infer approximate heads & type bonus when a seller types a model string like "12H Seq Coding 2021".
     */
    fun inferHeadsFromModel(modelText: String, fallbackHeads: Int): Int {
        val match = HEADS_REGEX.find(modelText)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (parsed != null && parsed in 1..40) parsed else fallbackHeads
    }

    val officialPriceList: List<PriceListItem> = listOf(
        PriceListItem("12H 9N Multi Standard", MachineType.MULTI, 12, 9, "", 1_400_000L, 510_000L, 950_000L),
        PriceListItem("12H 9N Multi + Sequence", MachineType.MULTI_SEQUENCE, 12, 9, "", 1_560_000L, 610_000L, 1_090_000L),
        PriceListItem("12H 12N Multi + Seq + Coding", MachineType.MULTI_SEQUENCE_CODING, 12, 12, "", 1_744_000L, 710_000L, 1_250_000L),
        PriceListItem("9H 9N Multi Compact", MachineType.MULTI, 9, 9, "", 1_180_000L, 420_000L, 780_000L),
        PriceListItem("6H 9N Multi + Sequence", MachineType.MULTI_SEQUENCE, 6, 9, "", 1_120_000L, 390_000L, 720_000L),
        PriceListItem("15H 9N High-Output Multi", MachineType.MULTI, 15, 9, "", 1_660_000L, 660_000L, 1_160_000L),
        PriceListItem("2H Aari", MachineType.AARI, 2, 6, "", 451_000L, 195_000L, 340_000L),
        PriceListItem("4H Aari", MachineType.AARI, 4, 6, "", 711_000L, 290_000L, 510_000L),
        PriceListItem("6H Aari", MachineType.AARI, 6, 6, "", 1_026_000L, 460_000L, 740_000L),
        PriceListItem("12H Aari", MachineType.AARI, 12, 6, "", 1_550_000L, 620_000L, 1_060_000L),
        PriceListItem("1H Multi Startup", MachineType.MULTI, 1, 12, "", 394_000L, 160_000L, 295_000L),
        PriceListItem("18H Multi + Seq + Coding", MachineType.MULTI_SEQUENCE_CODING, 18, 9, "", 2_230_000L, 920_000L, 1_560_000L)
    )
}
