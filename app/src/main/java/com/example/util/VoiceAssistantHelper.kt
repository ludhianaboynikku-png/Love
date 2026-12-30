package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.i18n.AppLanguage
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Provides an app-wide callback so ANY form or input screen can ask the always-visible
 * AI assistant to speak aloud what mistake happened, what to fill, and what not to fill.
 */
val LocalAiVoiceGuide = staticCompositionLocalOf<(String) -> Unit> { {} }

/**
 * Non-blocking, lazy on-device Text-to-Speech helper for multilingual welcome,
 * goodbye ("Good Luck!"), 1-minute idle prompts, and form error guidance.
 * Checks TTS engine availability on a background thread before touching Binder,
 * and disables itself cleanly if unavailable so the UI never stutters or hangs.
 */
class VoiceAssistantHelper(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "VoiceAssistantTTS").apply { isDaemon = true }
    }

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isInitializing = false

    @Volatile
    private var isReady = false

    @Volatile
    private var isUnavailable = false

    @Volatile
    private var isShutDown = false

    @Volatile
    private var pendingUtterance: Pair<String, AppLanguage>? = null

    private fun hasTtsEngine(): Boolean = runCatching {
        val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
        appContext.packageManager.queryIntentServices(intent, 0).isNotEmpty()
    }.getOrDefault(false)

    private fun ensureInitialized() {
        if (isShutDown || isReady || isInitializing || isUnavailable) return
        isInitializing = true
        executor.execute {
            if (isShutDown) {
                isInitializing = false
                return@execute
            }
            if (!hasTtsEngine()) {
                isUnavailable = true
                isInitializing = false
                pendingUtterance = null
                Log.w(TAG, "No TTS engine installed; voice prompts skipped smoothly.")
                return@execute
            }
            mainHandler.post {
                if (isShutDown || isUnavailable) {
                    isInitializing = false
                    return@post
                }
                try {
                    val instance = TextToSpeech(appContext) { status ->
                        isInitializing = false
                        if (isShutDown) return@TextToSpeech
                        if (status == TextToSpeech.SUCCESS) {
                            isReady = true
                            pendingUtterance?.let { (text, lang) ->
                                pendingUtterance = null
                                speakInternal(text, lang)
                            }
                        } else {
                            isUnavailable = true
                            pendingUtterance = null
                            Log.w(TAG, "TTS init status: $status")
                        }
                    }
                    if (isShutDown) {
                        runCatching { instance.shutdown() }
                    } else {
                        tts = instance
                    }
                } catch (err: Throwable) {
                    isUnavailable = true
                    isInitializing = false
                    pendingUtterance = null
                    Log.w(TAG, "TTS unavailable", err)
                }
            }
        }
    }

    fun speak(text: String, language: AppLanguage) {
        if (text.isBlank() || isShutDown || isUnavailable) return
        if (!isReady) {
            pendingUtterance = text to language
            ensureInitialized()
            return
        }
        speakInternal(text, language)
    }

    private fun speakInternal(text: String, language: AppLanguage) {
        if (isShutDown) return
        executor.execute {
            if (isShutDown) return@execute
            val engine = tts ?: return@execute
            try {
                val locale = localeFor(language)
                val langResult = engine.setLanguage(locale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.ENGLISH)
                }
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "deep_emb_ai_${System.currentTimeMillis()}")
            } catch (err: Throwable) {
                Log.w(TAG, "TTS speak failed", err)
            }
        }
    }

    fun stop() {
        if (isShutDown || tts == null) return
        executor.execute {
            try {
                tts?.stop()
            } catch (_: Throwable) {
            }
        }
    }

    fun shutdown() {
        isShutDown = true
        isReady = false
        isInitializing = false
        pendingUtterance = null
        mainHandler.removeCallbacksAndMessages(null)
        val engine = tts
        tts = null
        if (engine != null) {
            executor.execute {
                try {
                    engine.stop()
                    engine.shutdown()
                } catch (_: Throwable) {
                }
            }
        }
        executor.shutdown()
    }

    companion object {
        private const val TAG = "VoiceAssistantHelper"

        fun localeFor(language: AppLanguage): Locale = when (language.code) {
            "hi" -> Locale.forLanguageTag("hi-IN")
            "pa" -> Locale.forLanguageTag("pa-IN")
            "gu" -> Locale.forLanguageTag("gu-IN")
            "ur" -> Locale.forLanguageTag("ur-IN")
            "zh" -> Locale.SIMPLIFIED_CHINESE
            else -> Locale.forLanguageTag("en-IN")
        }

        fun welcomeSpeech(language: AppLanguage): String = when (language.code) {
            "hi" -> "Deep Computer Embroidery में आपका स्वागत है! आपको आरी, मल्टी या सामान के बारे में क्या मदद चाहिए? मैं हमेशा आपकी स्क्रीन पर मौजूद हूँ।"
            "pa" -> "Deep Computer Embroidery ਵਿੱਚ ਤੁਹਾਡਾ ਜੀ ਆਇਆਂ ਨੂੰ! ਤੁਹਾਨੂੰ ਆਰੀ, ਮਲਟੀ ਜਾਂ ਸਾਮਾਨ ਬਾਰੇ ਕੀ ਮਦਦ ਚਾਹੀਦੀ ਹੈ?"
            "gu" -> "Deep Computer Embroidery માં આપનું સ્વાગત છે! તમને આરી, મલ્ટી કે સામાન માટે શું મદદ જોઈએ છે?"
            "ur" -> "Deep Computer Embroidery میں آپ کا خوش آمدید! آپ کو آری، ملٹی یا سامان کے بارے میں کیا مدد چاہیے؟"
            "zh" -> "欢迎来到 Deep Computer Embroidery！请问您需要关于阿丽机、多头机或配件的什么帮助？"
            else -> "Welcome to Deep Computer Embroidery! How can I help you with Aari, Multi, or Spare Parts? I am always right here on your screen."
        }

        fun idlePromptSpeech(language: AppLanguage): String = when (language.code) {
            "hi" -> "आपको क्या चाहिए? अगर कुछ समझ नहीं आ रहा तो मुझ पर टैप करके पूछिए, मैं आपकी पूरी मदद करूँगा।"
            "pa" -> "ਤੁਹਾਨੂੰ ਕੀ ਚਾਹੀਦਾ ਹੈ? ਜੇ ਕੁਝ ਸਮਝ ਨਹੀਂ ਆ ਰਿਹਾ ਤਾਂ ਮੇਰੇ ਤੇ ਟੈਪ ਕਰਕੇ ਪੁੱਛੋ।"
            "gu" -> "તમને શું જોઈએ છે? કંઈ સમજાતું ન હોય તો મારા પર ટેપ કરીને પૂછો."
            "ur" -> "آپ کو کیا چاہیے؟ اگر کچھ سمجھ نہیں آ رہا تو مجھ پر ٹیپ کر کے پوچھیں۔"
            "zh" -> "请问您需要什么？如有疑问，请点击我随时提问。"
            else -> "Need help? Please tell me what you are looking for. Tap me anytime to ask!"
        }

        fun idleBubbleShort(language: AppLanguage): String = when (language.code) {
            "hi" -> "आपको क्या चाहिए? टैप करके पूछें"
            "pa" -> "ਕੀ ਚਾਹੀਦਾ ਹੈ? ਟੈਪ ਕਰਕੇ ਪੁੱਛੋ"
            "gu" -> "શું જોઈએ છે? પૂછવા ટેપ કરો"
            "ur" -> "کیا چاہیے؟ پوچھنے کے لیے ٹیپ کریں"
            "zh" -> "需要帮助吗？点击提问"
            else -> "Need help? Tap to ask AI"
        }

        fun welcomeBubbleShort(language: AppLanguage): String = when (language.code) {
            "hi" -> "स्वागत है! मदद के लिए टैप करें"
            "pa" -> "ਜੀ ਆਇਆਂ ਨੂੰ! ਮਦਦ ਲਈ ਟੈਪ ਕਰੋ"
            "gu" -> "સ્વાગત છે! મદદ માટે ટેપ કરો"
            "ur" -> "خوش آمدید! مدد کے لیے ٹیپ کریں"
            "zh" -> "欢迎！点击获取帮助"
            else -> "Welcome! Tap AI for help"
        }

        fun goodbyeSpeech(language: AppLanguage): String = when (language.code) {
            "hi" -> "Deep Computer Embroidery में आने के लिए धन्यवाद। आपको बहुत-बहुत गुड लक!"
            "pa" -> "Deep Computer Embroidery ਵਿੱਚ ਆਉਣ ਲਈ ਧੰਨਵਾਦ। ਤੁਹਾਨੂੰ ਬਹੁਤ-ਬਹੁਤ ਗੁੱਡ ਲੱਕ!"
            "gu" -> "Deep Computer Embroidery માં આવવા બદલ આભાર. તમને ખૂબ ખૂબ ગુડ લક!"
            "ur" -> "Deep Computer Embroidery میں آنے کا شکریہ۔ آپ کو بہت بہت گڈ لک!"
            "zh" -> "感谢使用 Deep Computer Embroidery，祝您好运！"
            else -> "Thank you for visiting Deep Computer Embroidery. Good luck!"
        }

        fun goodbyeToastShort(language: AppLanguage): String = when (language.code) {
            "hi" -> "गुड लक! Deep Computer Embroidery"
            "pa" -> "ਗੁੱਡ ਲੱਕ! Deep Computer Embroidery"
            "gu" -> "ગુડ લક! Deep Computer Embroidery"
            "ur" -> "گڈ لک! Deep Computer Embroidery"
            "zh" -> "祝您好运！Deep Computer Embroidery"
            else -> "Good Luck! Deep Computer Embroidery"
        }

        fun errorGuidanceSpeech(rawKey: String, language: AppLanguage): String {
            val k = rawKey.lowercase()
            return when {
                k.startsWith("heads") -> {
                    val max = rawKey.substringAfter(":", "24").ifBlank { "24" }
                    when (language.code) {
                        "hi" -> "गलती हुई है: हेड संख्या गलत है। यहाँ सिर्फ 1 से $max के बीच का नंबर भरें, 0 या इससे ज़्यादा नंबर न लिखें।"
                        "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: ਹੈੱਡ ਨੰਬਰ ਗਲਤ ਹੈ। ਇੱਥੇ ਸਿਰਫ਼ 1 ਤੋਂ $max ਤੱਕ ਦਾ ਨੰਬਰ ਭਰੋ, 0 ਜਾਂ ਵੱਧ ਨਾ ਲਿਖੋ।"
                        "gu" -> "ભૂલ થઈ છે: હેડ સંખ્યા ખોટી છે. અહીં ફક્ત 1 થી $max સુધીનો નંબર ભરો, 0 કે વધુ ન લખો."
                        "ur" -> "غلطی ہوئی ہے: ہیڈ نمبر غلط ہے۔ یہاں صرف 1 سے $max تک کا نمبر بھریں، 0 یا زیادہ نہ لکھیں۔"
                        "zh" -> "输入有误：机头数量只能填写 1 到 $max 之间的数字，不能填 0 或更大。"
                        else -> "Mistake in Heads field: please enter only a number from 1 to $max. Do not enter 0 or leave it blank."
                    }
                }
                k.contains("area") || k.contains("length") || k.contains("width") -> when (language.code) {
                    "hi" -> "गलती हुई है: मशीन का एरिया खाली है। यहाँ लंबाई और चौड़ाई दोनों mm नंबर में भरें। खाली या सिर्फ अक्षर न लिखें।"
                    "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: ਮਸ਼ੀਨ ਦਾ ਏਰੀਆ ਖਾਲੀ ਹੈ। ਇੱਥੇ ਲੰਬਾਈ ਅਤੇ ਚੌੜਾਈ ਦੋਵੇਂ mm ਵਿੱਚ ਭਰੋ, ਖਾਲੀ ਨਾ ਛੱਡੋ।"
                    "gu" -> "ભૂલ થઈ છે: મશીનનો એરિયા ખાલી છે. અહીં લંબાઈ અને પહોળાઈ બંને mm માં ભરો, ખાલી ન છોડો."
                    "ur" -> "غلطی ہوئی ہے: مشین کا ایریا خالی ہے۔ یہاں لمبائی اور چوڑائی دونوں mm میں بھریں، خالی نہ چھوڑیں۔"
                    "zh" -> "输入有误：工作面积为空。请填写长度和宽度（mm），不要留空。"
                    else -> "Mistake in Area field: please enter both Length and Width in mm numbers. Do not leave them blank."
                }
                k.contains("email") -> when (language.code) {
                    "hi" -> "गलती हुई है: Gmail ID सही नहीं है। यहाँ अपना पूरा email पता लिखें जिसमें @ हो, जैसे name@gmail.com।"
                    "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: Gmail ID ਸਹੀ ਨਹੀਂ ਹੈ। ਇੱਥੇ @ ਵਾਲਾ ਪੂਰਾ ਈਮੇਲ ਪਤਾ ਭਰੋ।"
                    "gu" -> "ભૂલ થઈ છે: Gmail ID સાચું નથી. અહીં @ વાળું પૂરું ઈમેલ લખો."
                    "ur" -> "غلطی ہوئی ہے: Gmail ID درست نہیں ہے۔ یہاں @ والا مکمل ای میل لکھیں۔"
                    "zh" -> "输入有误：邮箱格式不正确，请输入包含 @ 的完整邮箱。"
                    else -> "Mistake in Email field: please enter a valid Gmail ID containing @, not a blank or partial name."
                }
                k.contains("mobile") -> when (language.code) {
                    "hi" -> "गलती हुई है: मोबाइल नंबर गलत या अधूरा है। यहाँ 10 अंकों का सही मोबाइल नंबर भरें, अक्षर न लिखें।"
                    "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: ਮੋਬਾਈਲ ਨੰਬਰ ਅਧੂਰਾ ਹੈ। ਇੱਥੇ 10 ਅੰਕਾਂ ਦਾ ਸਹੀ ਨੰਬਰ ਭਰੋ।"
                    "gu" -> "ભૂલ થઈ છે: મોબાઇલ નંબર અધૂરો છે. અહીં 10 અંકનો સાચો નંબર ભરો."
                    "ur" -> "غلطی ہوئی ہے: موبائل نمبر نامکمل ہے۔ یہاں 10 ہندسوں کا درست نمبر بھریں۔"
                    "zh" -> "输入有误：手机号不完整，请输入正确的数字号码。"
                    else -> "Mistake in Mobile field: please enter your valid mobile number in digits only. Do not leave it incomplete."
                }
                k.contains("part_kind") || k.contains("electronic") -> when (language.code) {
                    "hi" -> "रुकिए! पहले चुनें कि यह सामान इलेक्ट्रॉनिक है या मैकेनिकल। इलेक्ट्रॉनिक हो तो इलेक्ट्रॉनिक बटन दबाकर सबमिट करें।"
                    "pa" -> "ਰੁਕੋ! ਪਹਿਲਾਂ ਚੁਣੋ ਕਿ ਇਹ ਸਾਮਾਨ ਇਲੈਕਟ੍ਰਾਨਿਕ ਹੈ ਜਾਂ ਮਕੈਨੀਕਲ। ਫਿਰ ਸਬਮਿਟ ਕਰੋ।"
                    "gu" -> "રોકાઓ! પહેલા પસંદ કરો કે આ સામાન ઇલેક્ટ્રોનિક છે કે મિકેનિકલ, પછી સબમિટ કરો."
                    "ur" -> "رکیں! پہلے منتخب کریں کہ یہ سامان الیکٹرانک ہے یا مکینیکل، پھر جمع کریں۔"
                    "zh" -> "请先确认该配件是电子件还是机械件，然后再提交。"
                    else -> "Please choose first whether this item is Electronic or Mechanical before submitting."
                }
                k.contains("model") || k.contains("part name") || k.contains("title") -> when (language.code) {
                    "hi" -> "गलती हुई है: मॉडल या सामान का नाम खाली है। यहाँ सही पार्ट या मॉडल का नाम लिखें, खाली न छोड़ें।"
                    "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: ਮਾਡਲ ਜਾਂ ਸਾਮਾਨ ਦਾ ਨਾਮ ਖਾਲੀ ਹੈ। ਇੱਥੇ ਸਹੀ ਨਾਮ ਲਿਖੋ।"
                    "gu" -> "ભૂલ થઈ છે: મોડેલ કે સામાનનું નામ ખાલી છે. અહીં સાચું નામ લખો."
                    "ur" -> "غلطی ہوئی ہے: ماڈل یا سامان کا نام خالی ہے۔ یہاں درست نام لکھیں۔"
                    "zh" -> "输入有误：型号或配件名称为空，请填写准确名称。"
                    else -> "Mistake in Name field: please enter the model or part name. Do not leave this box blank."
                }
                k.contains("address") || k.contains("location") || k.contains("required") -> when (language.code) {
                    "hi" -> "गलती हुई है: नीचे कुछ ज़रूरी जानकारी खाली है। कृपया अपना पूरा पता, सही Gmail ID, मोबाइल नंबर और लोकेशन भरें। इनमें से कोई भी बॉक्स खाली न छोड़ें।"
                    "pa" -> "ਗਲਤੀ ਹੋਈ ਹੈ: ਕੁਝ ਜ਼ਰੂਰੀ ਜਾਣਕਾਰੀ ਖਾਲੀ ਹੈ। ਕਿਰਪਾ ਕਰਕੇ ਪੂਰਾ ਪਤਾ, Gmail ID, ਮੋਬਾਈਲ ਨੰਬਰ ਅਤੇ ਲੋਕੇਸ਼ਨ ਭਰੋ। ਕੁਝ ਵੀ ਖਾਲੀ ਨਾ ਛੱਡੋ।"
                    "gu" -> "ભૂલ થઈ છે: કેટલીક જરૂરી માહિતી ખાલી છે. કૃપા કરીને પૂરું સરનામું, Gmail ID, મોબાઇલ નંબર અને લોકેશન ભરો."
                    "ur" -> "غلطی ہوئی ہے: کچھ ضروری معلومات خالی ہیں۔ براہ کرم اپنا مکمل پتہ، Gmail ID، موبائل نمبر اور لوکیشن بھریں۔"
                    "zh" -> "输入有误：有必填信息未填写，请完整填写地址、邮箱、手机号和地区。"
                    else -> "Some required boxes are empty. Please fill Address, Gmail ID, Mobile Number, and Location. Do not leave any required field blank."
                }
                else -> when (language.code) {
                    "hi" -> "कृपया इस फ़ॉर्म में सही जानकारी भरें: $rawKey"
                    "pa" -> "ਕਿਰਪਾ ਕਰਕੇ ਸਹੀ ਜਾਣਕਾਰੀ ਭਰੋ: $rawKey"
                    "gu" -> "કૃપા કરીને સાચી માહિતી ભરો: $rawKey"
                    "ur" -> "براہ کرم درست معلومات بھریں: $rawKey"
                    "zh" -> "请检查填写内容：$rawKey"
                    else -> "Please fix this field: $rawKey"
                }
            }
        }

        fun errorGuidanceBubble(rawKey: String, language: AppLanguage): String {
            val k = rawKey.lowercase()
            return when {
                k.startsWith("heads") -> {
                    val max = rawKey.substringAfter(":", "24").ifBlank { "24" }
                    when (language.code) {
                        "hi" -> "हेड में 1 से $max तक भरें"
                        "pa" -> "ਹੈੱਡ 1 ਤੋਂ $max ਭਰੋ"
                        "gu" -> "હેડ 1 થી $max ભરો"
                        "ur" -> "ہیڈ 1 سے $max بھریں"
                        "zh" -> "机头请填 1–$max"
                        else -> "Enter Heads: 1–$max"
                    }
                }
                k.contains("area") || k.contains("length") || k.contains("width") -> when (language.code) {
                    "hi" -> "लंबाई × चौड़ाई (mm) भरें"
                    "pa" -> "ਲੰਬਾਈ × ਚੌੜਾਈ (mm) ਭਰੋ"
                    "gu" -> "લંબાઈ × પહોળાઈ (mm) ભરો"
                    "ur" -> "لمبائی × چوڑائی (mm) بھریں"
                    "zh" -> "请填长度 × 宽度 (mm)"
                    else -> "Enter Length × Width (mm)"
                }
                k.contains("email") -> when (language.code) {
                    "hi" -> "सही Gmail ID (@ सहित) भरें"
                    "pa" -> "ਸਹੀ Gmail ID ਭਰੋ"
                    "gu" -> "સાચું Gmail ID ભરો"
                    "ur" -> "درست Gmail ID بھریں"
                    "zh" -> "请填正确邮箱"
                    else -> "Enter valid Gmail ID"
                }
                k.contains("mobile") -> when (language.code) {
                    "hi" -> "सही मोबाइल नंबर भरें"
                    "pa" -> "ਸਹੀ ਮੋਬਾਈਲ ਨੰਬਰ ਭਰੋ"
                    "gu" -> "સાચો મોબાઇલ નંબર ભરો"
                    "ur" -> "درست موبائل نمبر بھریں"
                    "zh" -> "请填正确手机号"
                    else -> "Enter valid mobile number"
                }
                k.contains("part_kind") || k.contains("electronic") -> when (language.code) {
                    "hi" -> "Electronic या Mechanical चुनें"
                    "pa" -> "Electronic ਜਾਂ Mechanical ਚੁਣੋ"
                    "gu" -> "Electronic કે Mechanical પસંદ કરો"
                    "ur" -> "Electronic یا Mechanical چنیں"
                    "zh" -> "请选择电子件或机械件"
                    else -> "Pick Electronic or Mechanical"
                }
                k.contains("model") || k.contains("part name") || k.contains("title") -> when (language.code) {
                    "hi" -> "मॉडल / सामान का नाम भरें"
                    "pa" -> "ਮਾਡਲ / ਸਾਮਾਨ ਦਾ ਨਾਮ ਭਰੋ"
                    "gu" -> "મોડેલ / સામાનનું નામ ભરો"
                    "ur" -> "ماڈل / سامان کا نام بھریں"
                    "zh" -> "请填型号 / 配件名"
                    else -> "Enter model / part name"
                }
                else -> when (language.code) {
                    "hi" -> "पता, Gmail, मोबाइल, लोकेशन भरें"
                    "pa" -> "ਪਤਾ, Gmail, ਮੋਬਾਈਲ, ਲੋਕੇਸ਼ਨ ਭਰੋ"
                    "gu" -> "સરનામું, Gmail, મોબાઇલ ભરો"
                    "ur" -> "پتہ، Gmail، موبائل، لوکیشن بھریں"
                    "zh" -> "请填完整必填信息"
                    else -> "Fill required details"
                }
            }
        }
    }
}
