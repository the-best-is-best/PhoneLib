package com.example.phonelib

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.phonelib.ui.theme.PhoneLibTheme
import com.google.firebase.FirebaseApp
import com.tbib.phonelib.NativeCall
import com.tbib.phonelib.PhoneLibLogLevel
import com.tbib.phonelib.PhoneLibNative
import org.openvoipalliance.androidphoneintegration.configuration.Preferences


fun handleCallEnded(call: NativeCall) {
    // تعاملك مع انتهاء المكالمة
    println("Call ended with reason: ${call.reason}")
}

fun onLogReceived(message: String, level: PhoneLibLogLevel) {
    // تعاملك مع اللوج
    println("Log [$level]: $message")
}

fun onIncomingCall(call: NativeCall) {
    println("Incoming call: from direction=${call.direction}, reason=${call.reason}, duration=${call.duration}, mos=${call.mos}")
    // هنا ممكن تعرض إشعار أو تفتح شاشة المكالمة الواردة في التطبيق

}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FirebaseApp.initializeApp(this)

        val preferences = Preferences(
            useApplicationProvidedRingtone = true,
            supplementaryContacts = setOf(),
            enableAdvancedLogging = true
        )
        val userAgent = "PhoneLib/1.0"

        PhoneLibNative.initialize(
            context = this.applicationContext,
            preferences = preferences,
            userAgent = userAgent,
            activityClass = this::class.java,
            nativeMiddleware = null,
            onCallEnded = ::handleCallEnded,
            onLogReceived = ::onLogReceived,
            onIncomingCall = ::onIncomingCall
        )

        setContent {
            PhoneLibTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        PhoneLibUI()
                    }
                }
            }
        }
    }
}
