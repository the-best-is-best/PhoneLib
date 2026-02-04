package com.tbib.phonelib


import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.firebase.messaging.RemoteMessage
import org.openvoipalliance.androidphoneintegration.PIL
import org.openvoipalliance.androidphoneintegration.audio.AudioRoute
import org.openvoipalliance.androidphoneintegration.audio.AudioState
import org.openvoipalliance.androidphoneintegration.audio.BluetoothAudioRoute
import org.openvoipalliance.androidphoneintegration.call.Call
import org.openvoipalliance.androidphoneintegration.configuration.ApplicationSetup
import org.openvoipalliance.androidphoneintegration.configuration.Auth
import org.openvoipalliance.androidphoneintegration.configuration.Preferences
import org.openvoipalliance.androidphoneintegration.events.Event
import org.openvoipalliance.androidphoneintegration.events.PILEventListener
import org.openvoipalliance.androidphoneintegration.logging.LogLevel.DEBUG
import org.openvoipalliance.androidphoneintegration.logging.LogLevel.ERROR
import org.openvoipalliance.androidphoneintegration.logging.LogLevel.INFO
import org.openvoipalliance.androidphoneintegration.logging.LogLevel.WARNING
import org.openvoipalliance.androidphoneintegration.push.Middleware
import org.openvoipalliance.androidphoneintegration.push.UnavailableReason
import org.openvoipalliance.androidphoneintegration.startAndroidPIL

object PhoneLibNative {


    private lateinit var pil: PIL

    private var onCallEnded: ((NativeCall) -> Unit)? = null
    private var onLogReceived: ((String, PhoneLibLogLevel) -> Unit)? = null
    private var onIncomingCall: ((NativeCall) -> Unit)? = null

    fun initialize(
        context: Context,
        preferences: Preferences,
        userAgent: String,
        activityClass: Class<out Activity>,
        incomingCallActivityClass: Class<out Activity>? = null,
        nativeMiddleware: NativeMiddleware? = null,
        onIncomingCall: ((NativeCall) -> Unit)? = null,
        onCallEnded: ((NativeCall) -> Unit)? = null,
        onLogReceived: ((String, PhoneLibLogLevel) -> Unit)? = null,
    ) {
        this.onIncomingCall = onIncomingCall
        this.onCallEnded = onCallEnded
        this.onLogReceived = onLogReceived


        pil = startAndroidPIL {
            this.preferences = preferences
            ApplicationSetup(
                application = context as Application,
                activities = ApplicationSetup.Activities(
                    activityClass,
                    incomingCall = incomingCallActivityClass ?: activityClass
                ),
                middleware = nativeMiddleware?.toMiddleware(),
                logger = { message, level ->
                    onLogReceived?.invoke(
                        message, when (level) {
                            DEBUG -> PhoneLibLogLevel.DEBUG
                            INFO -> PhoneLibLogLevel.INFO
                            WARNING -> PhoneLibLogLevel.WARNING
                            ERROR -> PhoneLibLogLevel.ERROR
                        }
                    )
                },
                onMissedCallNotificationPressed = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, activityClass).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                ),
                userAgent = userAgent
            )
        }

        pil.events.listen(object : PILEventListener {
            override fun onEvent(event: Event) {
                when (event) {
                    is Event.CallSessionEvent.CallEnded -> {
                        onCallEnded?.invoke(event.state.activeCall.toNativeCall())
                    }

                    is Event.CallSessionEvent.IncomingCallReceived -> {
                        onIncomingCall?.invoke(event.state.activeCall.toNativeCall())

                    }

                    else -> {}
                }
            }
        })
    }

    suspend fun register(auth: Auth): Boolean {
        if (!this::pil.isInitialized) {
            throw IllegalStateException("PhoneLibNative is not initialized")
        }
        pil.auth = auth
        val register = pil.performRegistrationCheck()
        if (register) {
            pil.start()
        }
        return register
    }

    // بدء/إيقاف PIL
    fun start() = pil.start()
    fun stop() = pil.stop()

    // المكالمات
    fun call(number: String) = pil.call(number)
    fun getActiveCall(): NativeCall? = pil.calls.active?.toNativeCall()

    // إجراءات المكالمة
    fun hold() = pil.actions.hold()
    fun unhold() = pil.actions.unhold()
    fun toggleHold() = pil.actions.toggleHold()
    fun sendDtmf(dtmf: Char, playToneLocally: Boolean = false) =
        pil.actions.sendDtmf(dtmf, playToneLocally)

    fun beginAttendedTransfer(targetNumber: String) =
        pil.actions.beginAttendedTransfer(targetNumber)

    fun completeAttendedTransfer() = pil.actions.completeAttendedTransfer()
    fun answer() = pil.actions.answer()
    fun decline() = pil.actions.decline()
    fun end() = pil.actions.end()

    // تحكم بالصوت
    fun isMicrophoneMuted(): Boolean = pil.audio.isMicrophoneMuted
    fun mute() = pil.audio.mute()
    fun unmute() = pil.audio.unmute()
    fun toggleMute() = pil.audio.toggleMute()
    fun getAudioRoute(): AudioState = pil.audio.state
    fun routeAudio(route: AudioRoute) = pil.audio.routeAudio(route)
    fun routeBluetoothAudio(displayName: String, identifier: String) =
        pil.audio.routeAudio(BluetoothAudioRoute(displayName, identifier))

    // وظائف إضافية
    fun performEchoCancellationCalibration() = pil.performEchoCancellationCalibration()
}

// بيانات المكالمة
data class NativeCall(
    val mos: String,
    val reason: String,
    val duration: String,
    val direction: String,
)

fun Call?.toNativeCall(): NativeCall = if (this != null) {
    NativeCall(
        mos = mos.toString(),
        reason = reason,
        duration = duration.toString(),
        direction = direction.name.lowercase()
    )
} else {
    NativeCall("", "", "", "")
}

// تعريفات اللوج
enum class PhoneLibLogLevel {
    DEBUG, INFO, WARNING, ERROR
}

// Middleware Push Notification
interface NativeMiddleware {
    fun respond(
        remoteMessage: RemoteMessage,
        available: Boolean,
        reason: NativeMiddlewareUnavailableReason?
    )

    fun tokenReceived(token: String)
    fun inspect(remoteMessage: RemoteMessage): Boolean = true
}

fun NativeMiddleware.toMiddleware(): Middleware {
    val nativeMiddleware = this

    return object : Middleware {
        override fun respond(
            remoteMessage: RemoteMessage,
            available: Boolean,
            reason: UnavailableReason?
        ) =
            nativeMiddleware.respond(remoteMessage, available, reason.toNative())

        override fun tokenReceived(token: String) = nativeMiddleware.tokenReceived(token)

        override fun inspect(remoteMessage: RemoteMessage) = nativeMiddleware.inspect(remoteMessage)
    }
}

fun UnavailableReason?.toNative() = when (this) {
    UnavailableReason.IN_CALL -> NativeMiddlewareUnavailableReason.IN_CALL
    UnavailableReason.REJECTED_BY_ANDROID_TELECOM_FRAMEWORK -> NativeMiddlewareUnavailableReason.REJECTED_BY_ANDROID_TELECOM_FRAMEWORK
    UnavailableReason.UNABLE_TO_REGISTER -> NativeMiddlewareUnavailableReason.UNABLE_TO_REGISTER
    else -> null
}

enum class NativeMiddlewareUnavailableReason {
    IN_CALL,
    REJECTED_BY_ANDROID_TELECOM_FRAMEWORK,
    UNABLE_TO_REGISTER,
}
