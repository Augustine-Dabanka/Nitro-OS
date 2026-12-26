package dev.nitroos

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.os.SystemClock

data class NitroCallInfo(
    val id: String,
    val displayName: String,
    val handle: String,
    val state: Int,
    val muted: Boolean,
    val speaker: Boolean,
    val connectedAtElapsed: Long?
)

/**
 * In-process bridge between the platform [InCallService] and the NITRO call screen.
 * Incoming/outgoing calls only reach this service when NITRO holds the Android
 * default-dialer role; nothing here simulates call state.
 */
object NitroCallCenter {
    private val calls = LinkedHashMap<Call, String>()
    private val muted = HashMap<Call, Boolean>()
    private val connectedAt = HashMap<Call, Long>()
    private var sequence = 0
    private var service: NitroInCallService? = null

    fun attach(service: NitroInCallService) {
        this.service = service
    }

    fun detach(service: NitroInCallService) {
        if (this.service === service) this.service = null
    }

    fun add(call: Call) {
        if (!calls.containsKey(call)) {
            sequence++
            calls[call] = "call-$sequence"
            muted[call] = false
        }
        trackConnection(call)
    }

    fun remove(call: Call) {
        calls.remove(call)
        muted.remove(call)
        connectedAt.remove(call)
    }

    fun snapshot(): List<NitroCallInfo> {
        val speaker = service?.callAudioState?.route == CallAudioState.ROUTE_SPEAKER
        val list = ArrayList<NitroCallInfo>()
        val ended = ArrayList<Call>()
        for ((call, id) in calls) {
            trackConnection(call)
            val details = runCatching { call.details }.getOrNull()
            val state = details?.state ?: Call.STATE_NEW
            if (state == Call.STATE_DISCONNECTED) {
                ended += call
                continue
            }
            val callerName = details?.callerDisplayName?.toString()?.trim().orEmpty()
            val handle = details?.handle?.schemeSpecificPart?.trim().orEmpty()
                .ifEmpty { details?.handle?.toString().orEmpty() }
            list += NitroCallInfo(
                id = id,
                displayName = CallFormat.displayName(callerName, handle),
                handle = handle,
                state = state,
                muted = muted[call] == true,
                speaker = speaker,
                connectedAtElapsed = connectedAt[call]
            )
        }
        ended.forEach { remove(it) }
        return list
    }

    fun answer(id: String) {
        find(id)?.let { call -> runCatching { call.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) } }
    }

    fun reject(id: String) {
        find(id)?.let { call -> runCatching { call.reject(false, null) } }
    }

    fun disconnect(id: String) {
        find(id)?.let { call -> runCatching { call.disconnect() } }
    }

    fun setMuted(id: String, value: Boolean) {
        val call = find(id) ?: return
        muted[call] = value
        service?.let { svc -> runCatching { svc.setMuted(value) } }
    }

    fun setSpeaker(id: String, value: Boolean) {
        find(id) ?: return
        service?.let { svc ->
            val route = if (value) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
            runCatching { svc.setAudioRoute(route) }
        }
    }

    fun hasService(): Boolean = service != null

    private fun find(id: String): Call? = calls.entries.firstOrNull { it.value == id }?.key

    private fun trackConnection(call: Call) {
        val state = runCatching { call.details?.state }.getOrNull()
        if (state == Call.STATE_ACTIVE) {
            if (!connectedAt.containsKey(call)) connectedAt[call] = SystemClock.elapsedRealtime()
        } else if (state == Call.STATE_DISCONNECTED) {
            connectedAt.remove(call)
        }
    }
}

/** Bound by Android Telecom while NITRO is the default dialer. */
class NitroInCallService : InCallService() {
    override fun onCreate() {
        super.onCreate()
        NitroCallCenter.attach(this)
    }

    override fun onDestroy() {
        NitroCallCenter.detach(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        NitroCallCenter.add(call)
        if (NitroHostControls.isDefaultDialer(this)) {
            runCatching {
                startActivity(
                    Intent(this, NitroCallActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                )
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        NitroCallCenter.remove(call)
        super.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
    }
}
