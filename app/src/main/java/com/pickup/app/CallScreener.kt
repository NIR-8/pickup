package com.pickup.app

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.PhoneAccountHandle
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/** On every incoming call: VIP / repeat callers ring through, schedules auto-reply, others are announced with notification actions. */
class CallScreener : CallScreeningService() {
    private var responded = false

    private fun respond(d: Call.Details, r: CallResponse) {
        if (responded) return
        responded = true
        respondToCall(d, r)
    }

    private fun ringOut() = Store.flag(this, "ringout", true)

    /** Handled calls either ring out silently (no busy tone; carrier voicemail can pick up) or are rejected (busy tone). */
    private fun declineResponse(skipNotification: Boolean = false): CallResponse {
        val b = CallResponse.Builder()
        if (ringOut()) b.setSilenceCall(true) else b.setDisallowCall(true).setRejectCall(true)
        if (skipNotification) b.setSkipNotification(true)
        return b.build()
    }
    private fun subId(h: PhoneAccountHandle?): Int? = try {
        if (h == null || Build.VERSION.SDK_INT < 30) null
        else getSystemService(TelephonyManager::class.java).createForPhoneAccountHandle(h)?.subscriptionId
            ?.takeIf { it != SubscriptionManager.INVALID_SUBSCRIPTION_ID }
    } catch (e: Exception) { null }

    override fun onScreenCall(details: Call.Details) {
        responded = false
        try {
            screen(details)
        } catch (e: Exception) {
            Store.log(this, "Screening error: ${e.javaClass.simpleName} ${e.message ?: ""}")
            try { respond(details, CallResponse.Builder().build()) } catch (e2: Exception) { }
        }
    }

    private fun screen(details: Call.Details) {
        val allow = CallResponse.Builder().build()
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) { respond(details, allow); return }
        if (!Store.flag(this, "enabled", true)) {
            Store.log(this, "Incoming call ignored: Pickup is switched OFF")
            respond(details, allow); return
        }
        val number = details.handle?.schemeSpecificPart ?: "Unknown"
        Store.log(this, "Incoming call from ${Notifier.name(this, number)}")
        val k = Store.key(number)
        val seen = Store.seenRecently(this, k, 180_000L)
        val sub = subId(details.accountHandle)
        if (sub != null) Store.rememberSub(this, k, sub)

        if (Store.flag(this, "vipring", true) && Store.isVip(this, number)) {
            Store.log(this, "  -> VIP, rang normally")
            if (Store.flag(this, "viptext", true)) {
                val vSch = Store.activeSchedule(this)
                if (vSch != null && vSch != 1 && Store.shouldTextVip(this, k)) {
                    Actions.sms(this, number, Store.text(this, "s${vSch}_msg", Strings.working(this)), true)
                    Store.log(this, "  -> VIP also texted: I'm at work")
                }
            }
            respond(details, allow); return
        }
        if (Store.flag(this, "repeat", true) && seen) {
            Store.log(this, "  -> called again within 3 min, rang normally")
            respond(details, allow); return
        }
        // A call arriving while another call is already active is a separate busy-line case.
        // Let Android/carrier call-waiting behavior proceed; only send the configured courtesy SMS.
        val phoneState = try { getSystemService(TelephonyManager::class.java).callState } catch (e: Exception) { TelephonyManager.CALL_STATE_IDLE }
        if (phoneState == TelephonyManager.CALL_STATE_OFFHOOK && Store.flag(this, "reply_busyline", true)) {
            val msg = if (Store.isCoworker(this, number)) Store.coworkerReply(this, "busy")
                else Store.text(this, "busyline_msg", "I'm already on another call. I'll call you back as soon as I'm free.")
            Actions.sms(this, number, msg)
            Store.addHandled(this, number, "Busy line: reply sent")
            Store.log(this, "  -> already on another call: busy-line reply sent")
            respond(details, allow)
            return
        }

        if (Store.busyUntil(this) > System.currentTimeMillis()) {
            val vm = Store.sp(this).getInt("busy_voice_mins", 0)
            Store.noteBusyCaller(this, number)
            if (Store.shouldTextBusy(this, k)) {
                val custom = Store.sp(this).getString("busy_custom", "") ?: ""
                val reply = if (Store.isCoworker(this, number)) Store.coworkerReply(this, "busy")
                    else if (custom.isNotBlank()) custom else if (vm > 0) Strings.callAfter(this, Store.busyLeftMinutes(this)) else Store.text(this, "busy_msg", Strings.working(this))
                Actions.sms(this, number, reply)
            }
            Store.addHandled(this, number, "Busy mode: texted")
            Store.log(this, if (ringOut()) "  -> busy mode: texted, rang out silently" else "  -> busy mode: declined and texted")
            respond(details, declineResponse())
            return
        }
        val sch = Store.activeSchedule(this)
        if (sch != null) {
            if (Store.flag(this, "s${sch}_text", true)) {
                Actions.sms(this, number, Store.text(this, "s${sch}_msg", if (sch == 1) Strings.sleeping(this) else Strings.working(this)))
            }
            val sn = Store.sp(this).getString("s${sch}_name", "")?.takeIf { it.isNotBlank() } ?: "schedule $sch"
            Store.addHandled(this, number, "Auto: $sn")
            Store.log(this, "  -> auto-handled by $sn" + if (ringOut()) " (rang out silently)" else "")
            respond(details, declineResponse())
            return
        }
        if (Store.flag(this, "blockunknown", false) && Notifier.hasContactAccess(this) && Notifier.lookup(this, number) == null) {
            Store.addHandled(this, number, "Not in contacts")
            Store.log(this, "  -> auto-declined (not in contacts)" + if (ringOut()) " (rang out silently)" else "")
            respond(details, declineResponse(true))
            return
        }

        // Start the caller announcement FIRST. If Android refuses, ring normally instead of leaving the call silent.
        try {
            val svc = Intent(this, AssistantService::class.java).putExtra("number", number)
            try { ContextCompat.startForegroundService(this, svc) }
            catch (e0: Exception) { Store.log(this, "  ! Foreground start refused (${e0.javaClass.simpleName}), trying plain start"); startService(svc) }
        } catch (e: Exception) {
            Store.sp(this).edit().putString("voice_last", "blocked: ${e.javaClass.simpleName}").apply()
            Store.log(this, "  ! Caller announcement could not start (${e.javaClass.simpleName}); ringing normally")
            respond(details, allow); return
        }
        respond(details, CallResponse.Builder().setSilenceCall(true).build())
        Store.log(this, "  -> silenced, notification actions ready")
        try {
            Notifier.ask(this, number)
            if (!getSystemService(NotificationManager::class.java).areNotificationsEnabled()) {
                Store.log(this, "  ! Notifications are OFF for Pickup (allow them in app settings)")
            }
        } catch (e: Exception) {
            Store.log(this, "  ! Notification failed: ${e.javaClass.simpleName}")
        }
    }
}
