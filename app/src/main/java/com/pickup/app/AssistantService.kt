package com.pickup.app

import android.app.Service
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import java.io.File
import java.util.Locale

/** Announces the caller. Call decisions are made with notification buttons; this service never opens the microphone. */
class AssistantService : Service(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var mp: MediaPlayer? = null
    private val h = Handler(Looper.getMainLooper())
    private var number = ""
    private var who = ""
    private var known = true
    private var vip = false
    private var test = false
    private var preview = false
    private var eff = ""
    private var destroyed = false
    private var finished = false
    private var startAt = 0L
    private var sawRinging = false
    private var tcb: Any? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        test = i?.getBooleanExtra("test", false) ?: false
        preview = i?.getBooleanExtra("preview", false) ?: false
        val demo = test || preview
        number = i?.getStringExtra("number") ?: ""
        who = if (preview) "Dad" else if (test) "Test caller" else Notifier.name(this, number)
        known = demo || Notifier.lookup(this, number) != null
        vip = !demo && Store.isVip(this, number)
        Notifier.channel(this)
        val n = NotificationCompat.Builder(this, Notifier.CH)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Pickup is announcing")
            .setContentText("Use the call notification buttons to respond.")
            .setOngoing(true).build()
        try {
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(7, n)
        } catch (e: Exception) {
            Store.log(this, "Announcement foreground mode unavailable: ${e.javaClass.simpleName}")
        }
        startAt = android.os.SystemClock.elapsedRealtime()
        if (!demo) watchCall()
        tts = TextToSpeech(this, this)
        h.postDelayed({ stopSelf() }, 60_000)
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS || destroyed) { stopSelf(); return }
        val sp = Store.sp(this)
        tts?.setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        val lang = sp.getString("lang", "") ?: ""
        eff = lang
        if (lang.isNotEmpty()) {
            val r = tts?.setLanguage(Locale.forLanguageTag(lang))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US); eff = ""
            }
        }
        val want = if (lang.isEmpty()) Locale.getDefault().language else Locale.forLanguageTag(lang).language
        val vn = sp.getString("voice", "") ?: ""
        if (vn.isNotEmpty()) {
            val v = try { tts?.voices?.firstOrNull { it.name == vn && it.locale.language == want } } catch (e: Exception) { null }
            if (v != null) tts?.voice = v
        }
        tts?.setSpeechRate(sp.getInt("rate", 100) / 100f)
        tts?.setPitch(sp.getInt("pitch", 100) / 100f)
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(u: String?) {}
            override fun onError(u: String?) { h.post { stopSelf() } }
            override fun onDone(u: String?) { h.post { if (u == "announcement") stopSelf() } }
        })
        val message = if (test)
            "Pickup announcement is working. Use the notification buttons to manage calls."
        else Strings.notificationPrompt(sl(), vip, spoken())
        say(message)
    }

    private fun sl(): String {
        val sp = Store.sp(this)
        return if ((sp.getString("tts_provider", "builtin") ?: "builtin") == "builtin")
            eff else (sp.getString("lang", "") ?: "")
    }

    private fun spoken() = if (known) who else Strings.unknown(sl())

    /** Use the configured cloud voice when selected; fall back to Android text-to-speech. */
    private fun say(text: String) {
        val sp = Store.sp(this)
        val provider = sp.getString("tts_provider", "builtin") ?: "builtin"
        if (provider == "builtin" || Net.offline(this)) { speakTts(text); return }
        val lang = sp.getString("lang", "") ?: ""
        Thread {
            val f = try { Cloud.fetch(this, provider, text, lang) } catch (e: Exception) { null }
            h.post {
                if (destroyed) { f?.delete(); return@post }
                if (f == null) speakTts(text) else play(f, text)
            }
        }.start()
    }

    private fun play(f: File, text: String) {
        try {
            mp?.release()
            val m = MediaPlayer()
            mp = m
            m.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            m.setDataSource(f.absolutePath)
            m.setOnCompletionListener { f.delete(); stopSelf() }
            m.setOnErrorListener { _, _, _ -> f.delete(); speakTts(text); true }
            m.setOnPreparedListener { it.start() }
            m.prepareAsync()
        } catch (e: Exception) { f.delete(); speakTts(text) }
    }

    private fun speakTts(text: String) {
        val t = tts ?: return
        val base = 100 + Store.sp(this).getInt("pause", 50) * 8
        val parts = text.split(Regex("(?<=[.!?।,;:])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) { stopSelf(); return }
        parts.forEachIndexed { i, p ->
            val last = i == parts.lastIndex
            t.speak(p, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null, if (last) "announcement" else "part$i")
            if (!last) {
                val strong = p.last() in ".!?।"
                t.playSilentUtterance(if (strong) base.toLong() else (base / 2).toLong(),
                    TextToSpeech.QUEUE_ADD, "pause$i")
            }
        }
    }

    private fun watchCall() {
        try {
            val tm = getSystemService(TelephonyManager::class.java)
            if (Build.VERSION.SDK_INT >= 31) {
                val c = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) { h.post { callState(state) } }
                }
                tm.registerTelephonyCallback(mainExecutor, c); tcb = c
            } else {
                @Suppress("DEPRECATION")
                val l = object : PhoneStateListener() {
                    override fun onCallStateChanged(state: Int, number: String?) { h.post { callState(state) } }
                }
                @Suppress("DEPRECATION")
                tm.listen(l, PhoneStateListener.LISTEN_CALL_STATE); tcb = l
            }
        } catch (e: Throwable) { Store.log(this, "Call watching unavailable: ${e.javaClass.simpleName}") }
    }

    private fun callState(state: Int) {
        if (finished || destroyed) return
        if (state == TelephonyManager.CALL_STATE_RINGING) { sawRinging = true; return }
        if (!sawRinging && android.os.SystemClock.elapsedRealtime() - startAt < 2500) return
        finished = true
        h.removeCallbacksAndMessages(null)
        try { tts?.stop(); mp?.stop() } catch (e: Exception) { }
        try { getSystemService(NotificationManager::class.java).cancel(Notifier.NID) } catch (e: Exception) { }
        stopSelf()
    }

    override fun onDestroy() {
        destroyed = true
        finished = true
        h.removeCallbacksAndMessages(null)
        try { tts?.stop(); tts?.shutdown(); mp?.release() } catch (e: Exception) { }
        try {
            val c = tcb
            val tm = getSystemService(TelephonyManager::class.java)
            if (c != null && Build.VERSION.SDK_INT >= 31 && c is TelephonyCallback)
                tm.unregisterTelephonyCallback(c)
            else if (c is PhoneStateListener) @Suppress("DEPRECATION") tm.listen(c, PhoneStateListener.LISTEN_NONE)
        } catch (e: Throwable) { }
        super.onDestroy()
    }
}
