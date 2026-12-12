package com.pickup.app

import android.content.Context

/** Spoken prompts and default SMS texts: English, Hindi, Telugu, Kannada, Tamil. */
object Strings {
    private fun cur(c: Context) = Store.sp(c).getString("lang", "") ?: ""
    private fun vipTag(vip: Boolean) = if (vip) "VIP " else ""

    private fun pick(lang: String, en: String, hi: String, te: String, kn: String, ta: String) = when (lang) {
        "hi-IN" -> hi
        "te-IN" -> te
        "kn-IN" -> kn
        "ta-IN" -> ta
        else -> en
    }

    private fun span(lang: String, m: Int): String {
        val hours = m >= 60 && m % 60 == 0
        val n = if (hours) m / 60 else m
        return when (lang) {
            "hi-IN" -> if (hours) "$n घंटे" else "$n मिनट"
            "te-IN" -> if (hours) "$n గంటలు" else "$n నిమిషాలు"
            "kn-IN" -> if (hours) "$n ಗಂಟೆ" else "$n ನಿಮಿಷ"
            "ta-IN" -> if (hours) "$n மணி நேரம்" else "$n நிமிடங்கள்"
            else -> Actions.human(m)
        }
    }

    // Spoken (lang = language the voice will speak)
    fun prompt(lang: String, vip: Boolean, who: String) = pick(lang,
        "${vipTag(vip)}$who is calling. Should I answer?",
        "${vipTag(vip)}$who का कॉल आ रहा है। उठाऊँ?",
        "${vipTag(vip)}$who నుండి కాల్ వస్తోంది. ఎత్తాలా?",
        "${vipTag(vip)}$who ಕರೆ ಮಾಡುತ್ತಿದ್ದಾರೆ. ಎತ್ತಬೇಕೇ?",
        "${vipTag(vip)}$who அழைக்கிறார். எடுக்கவா?")
    fun notificationPrompt(lang: String, vip: Boolean, who: String) = pick(lang,
        "${vipTag(vip)}$who is calling. Use the call notification buttons to answer or choose a reply.",
        "${vipTag(vip)}$who का कॉल आ रहा है। जवाब देने या संदेश चुनने के लिए कॉल नोटिफ़िकेशन के बटन दबाएँ।",
        "${vipTag(vip)}$who నుండి కాల్ వస్తోంది. సమాధానం ఇవ్వడానికి లేదా ప్రత్యుత్తరం ఎంచుకోవడానికి కాల్ నోటిఫికేషన్ బటన్లను ఉపయోగించండి.",
        "${vipTag(vip)}$who ಕರೆ ಮಾಡುತ್ತಿದ್ದಾರೆ. ಉತ್ತರಿಸಲು ಅಥವಾ ಪ್ರತ್ಯುತ್ತರ ಆಯ್ಕೆ ಮಾಡಲು ಕರೆ ಅಧಿಸೂಚನೆಯ ಬಟನ್‌ಗಳನ್ನು ಬಳಸಿ.",
        "${vipTag(vip)}$who அழைக்கிறார். பதிலளிக்க அல்லது பதில் தேர்வு செய்ய அழைப்பு அறிவிப்பு பொத்தான்களைப் பயன்படுத்தவும்.")
    fun unknown(lang: String) = pick(lang, "Unknown number", "अज्ञात नंबर", "తెలియని నంబర్", "ಅಪರಿಚಿತ ಸಂಖ್ಯೆ", "தெரியாத எண்")
    fun retry(lang: String) = pick(lang,
        "Sorry, I didn't catch that. Answer, call later, decline, or ask who it is?",
        "माफ़ कीजिए, समझ नहीं आया। उठाएँ, बाद में कॉल करें, काटें, या पूछें कौन है?",
        "క్షమించండి, అర్థం కాలేదు. ఎత్తాలా, తర్వాత కాల్ చేయాలా, కట్ చేయాలా, లేదా ఎవరని అడగాలా?",
        "ಕ್ಷಮಿಸಿ, ಅರ್ಥವಾಗಲಿಲ್ಲ. ಎತ್ತಬೇಕೇ, ನಂತರ ಕರೆ ಮಾಡಬೇಕೇ, ಕಟ್ ಮಾಡಬೇಕೇ, ಅಥವಾ ಯಾರೆಂದು ಕೇಳಬೇಕೇ?",
        "மன்னிக்கவும், புரியவில்லை. எடுக்கவா, பிறகு அழைக்கவா, கட் செய்யவா, அல்லது யார் என்று கேட்கவா?")
    fun declined(lang: String) = pick(lang,
        "Okay, declined.", "ठीक है, कॉल काट दी।", "సరే, కాల్ కట్ చేశాను.", "ಸರಿ, ಕರೆ ಕಟ್ ಮಾಡಿದೆ.", "சரி, அழைப்பைத் துண்டித்தேன்.")
    fun texted(lang: String, who: String) = pick(lang,
        "Okay, I texted $who.", "ठीक है, $who को मैसेज भेज दिया।", "సరే, $who కి మెసేజ్ పంపాను.",
        "ಸರಿ, $who ಅವರಿಗೆ ಸಂದೇಶ ಕಳುಹಿಸಿದೆ.", "சரி, $who க்கு செய்தி அனுப்பினேன்.")

    // Announcements and voice-command replies
    fun notif(lang: String, app: String) = pick(lang,
        "Notification from $app",
        "$app से नोटिफिकेशन",
        "$app నుండి నోటిఫికేషన్",
        "$app ಇಂದ ಅಧಿಸೂಚನೆ",
        "$app இலிருந்து அறிவிப்பு")
    fun busyOn(lang: String, m: Int) = pick(lang,
        "Okay, I'll handle your calls for ${span(lang, m)}.",
        "ठीक है, मैं ${span(lang, m)} तक आपकी कॉल संभालूँगा।",
        "సరే, ${span(lang, m)} పాటు మీ కాల్స్ నేను చూసుకుంటాను.",
        "ಸರಿ, ${span(lang, m)} ಕಾಲ ನಿಮ್ಮ ಕರೆಗಳನ್ನು ನಾನು ನೋಡಿಕೊಳ್ಳುತ್ತೇನೆ.",
        "சரி, ${span(lang, m)} உங்கள் அழைப்புகளை நான் பார்த்துக்கொள்கிறேன்.")
    fun busyOff(lang: String) = pick(lang,
        "Okay, back to normal.", "ठीक है, सब सामान्य।", "సరే, మళ్లీ మామూలుగా.", "ಸರಿ, ಮತ್ತೆ ಸಾಮಾನ್ಯ.", "சரி, மீண்டும் இயல்பு நிலை.")
    fun voiceMiss(lang: String) = pick(lang,
        "Sorry, I didn't catch that.", "माफ़ कीजिए, समझ नहीं आया।", "క్షమించండి, అర్థం కాలేదు.", "ಕ್ಷಮಿಸಿ, ಅರ್ಥವಾಗಲಿಲ್ಲ.", "மன்னிக்கவும், புரியவில்லை.")

    /** Polite text for callers while busy mode is on. m = minutes left, so it stays true if they call late. */
    fun callAfter(c: Context, m: Int): String {
        val l = cur(c)
        val t = if (l in setOf("hi-IN", "te-IN", "kn-IN", "ta-IN")) span(l, m)
            else when (m) { 30 -> "half an hour"; 60 -> "an hour"; else -> Actions.human(m) }
        return pick(l,
            "Sorry, I can't take your call right now. Please call me after $t.",
            "माफ़ कीजिए, मैं अभी आपकी कॉल नहीं ले सकता। कृपया $t बाद कॉल करें।",
            "క్షమించండి, ఇప్పుడు మీ కాల్ తీసుకోలేను. దయచేసి $t తర్వాత కాల్ చేయండి.",
            "ಕ್ಷಮಿಸಿ, ಈಗ ನಿಮ್ಮ ಕರೆ ಸ್ವೀಕರಿಸಲು ಆಗುವುದಿಲ್ಲ. ದಯವಿಟ್ಟು $t ನಂತರ ಕರೆ ಮಾಡಿ.",
            "மன்னிக்கவும், இப்போது உங்கள் அழைப்பை எடுக்க முடியாது. தயவுசெய்து $t கழித்து அழைக்கவும்.")
    }
    // Default SMS texts (language chosen in settings)
    fun later(c: Context) = pick(cur(c),
        "Hey, I can't talk right now. I'll call you later.",
        "अभी बात नहीं कर सकता। मैं आपको बाद में कॉल करूँगा।",
        "ఇప్పుడు మాట్లాడలేను. తర్వాత మీకు కాల్ చేస్తాను.",
        "ಈಗ ಮಾತನಾಡಲು ಆಗುವುದಿಲ್ಲ. ನಂತರ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
        "இப்போது பேச முடியாது. பிறகு உங்களை அழைக்கிறேன்.")
    fun meeting(c: Context) = pick(cur(c),
        "I'm in a meeting right now. I'll call you back soon.",
        "मैं अभी मीटिंग में हूँ। जल्दी ही आपको कॉल करूँगा।",
        "నేను ఇప్పుడు మీటింగ్‌లో ఉన్నాను. త్వరలో మీకు కాల్ చేస్తాను.",
        "ನಾನು ಈಗ ಮೀಟಿಂಗ್‌ನಲ್ಲಿ ಇದ್ದೇನೆ. ಸ್ವಲ್ಪ ಸಮಯದಲ್ಲಿ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
        "நான் இப்போது மீட்டிங்கில் இருக்கிறேன். சீக்கிரம் உங்களை அழைக்கிறேன்.")
    fun driving(c: Context) = pick(cur(c),
        "I'm driving at the moment. I'll call you when I park.",
        "मैं अभी गाड़ी चला रहा हूँ। रुकते ही आपको कॉल करूँगा।",
        "నేను ఇప్పుడు డ్రైవింగ్ చేస్తున్నాను. ఆగిన వెంటనే మీకు కాల్ చేస్తాను.",
        "ನಾನು ಈಗ ಡ್ರೈವ್ ಮಾಡುತ್ತಿದ್ದೇನೆ. ನಿಲ್ಲಿಸಿದ ತಕ್ಷಣ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
        "நான் இப்போது வாகனம் ஓட்டுகிறேன். நிறுத்தியவுடன் உங்களை அழைக்கிறேன்.")
    fun ask(c: Context) = pick(cur(c),
        "Hi, I can't pick up right now. Who is this and what's it about?",
        "नमस्ते, मैं अभी फ़ोन नहीं उठा सकता। आप कौन हैं और क्या काम है?",
        "నమస్తే, నేను ఇప్పుడు ఫోన్ ఎత్తలేను. మీరు ఎవరు, ఏ విషయం?",
        "ನಮಸ್ಕಾರ, ನಾನು ಈಗ ಕರೆ ಎತ್ತಲು ಆಗುತ್ತಿಲ್ಲ. ನೀವು ಯಾರು, ಏನು ವಿಷಯ?",
        "வணக்கம், நான் இப்போது அழைப்பை எடுக்க முடியாது. நீங்கள் யார், என்ன விஷயம்?")
    fun sleeping(c: Context) = pick(cur(c),
        "I'm asleep right now. I'll call you back in the morning.",
        "मैं अभी सो रहा हूँ। सुबह आपको कॉल करूँगा।",
        "నేను ఇప్పుడు నిద్రపోతున్నాను. ఉదయం మీకు కాల్ చేస్తాను.",
        "ನಾನು ಈಗ ಮಲಗಿದ್ದೇನೆ. ಬೆಳಿಗ್ಗೆ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
        "நான் இப்போது தூங்குகிறேன். காலையில் உங்களை அழைக்கிறேன்.")
    fun working(c: Context) = pick(cur(c),
        "I'm at work right now. I'll call you back soon.",
        "मैं अभी काम में हूँ। जल्दी ही आपको कॉल करूँगा।",
        "నేను ఇప్పుడు పనిలో ఉన్నాను. త్వరలో మీకు కాల్ చేస్తాను.",
        "ನಾನು ಈಗ ಕೆಲಸದಲ್ಲಿ ಇದ್ದೇನೆ. ಸ್ವಲ್ಪ ಸಮಯದಲ್ಲಿ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
        "நான் இப்போது வேலையில் இருக்கிறேன். சீக்கிரம் உங்களை அழைக்கிறேன்.")
    fun callback(c: Context, m: Int): String {
        val l = cur(c)
        val t = span(l, m)
        return pick(l,
            "Hey, I can't talk right now. I'll call you back in $t.",
            "अभी बात नहीं कर सकता। मैं आपको $t में कॉल करूँगा।",
            "ఇప్పుడు మాట్లాడలేను. $t తర్వాత మీకు కాల్ చేస్తాను.",
            "ಈಗ ಮಾತನಾಡಲು ಆಗುವುದಿಲ್ಲ. $t ನಂತರ ನಿಮಗೆ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
            "இப்போது பேச முடியாது. $t கழித்து உங்களை அழைக்கிறேன்.")
    }
}
