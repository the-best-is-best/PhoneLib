package com.example.phonelib

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tbib.phonelib.NativeCall
import com.tbib.phonelib.PhoneLibNative
import kotlinx.coroutines.launch
import org.openvoipalliance.androidphoneintegration.configuration.Auth

@Composable
fun PhoneLibUI() {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("5269") }
    var secure by remember { mutableStateOf(true) }
    var isRegistered by remember { mutableStateOf<Boolean?>(null) }
    var currentCall by remember { mutableStateOf<NativeCall?>(null) }
    var callNumber by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Register PhoneLib", style = MaterialTheme.typography.titleLarge)
        }
        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username (SIP User)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation()
            )
        }
        item {
            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                label = { Text("Domain") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter { char -> char.isDigit() } },
                label = { Text("Port") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = secure,
                    onCheckedChange = { secure = it }
                )
                Text("Use Secure (TLS)")
            }
        }
        item {
            Button(
                onClick = {
                    val port = portText.toIntOrNull() ?: 5269
                    val auth = Auth(
                        username = username,
                        password = password,
                        domain = domain,
                        port = port,
                        secure = secure
                    )
                    scope.launch {
                        val register = PhoneLibNative.register(auth)
                        PhoneLibNative.start()
                        isRegistered = register
                    }
                },
                enabled = username.isNotBlank() && password.isNotBlank() && domain.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when (isRegistered) {
                        null -> "Please init"
                        true -> "Registered"
                        false -> "Unregistered"
                    }
                )
            }
        }

        if (isRegistered == true) {
            item {
                OutlinedTextField(
                    value = callNumber,
                    onValueChange = { callNumber = it },
                    label = { Text("Number to call") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = {
                        if (callNumber.isNotBlank()) {
                            PhoneLibNative.call(callNumber)
                            // يمكن هنا تحاول تحديث حالة المكالمة لاحقًا لو عندك طريقة
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Call")
                }
            }
            item {
                Text(
                    text = "Current Call: ${
                        currentCall?.let {
                            "Direction: ${it.direction}, Duration: ${it.duration}, Reason: ${it.reason}"
                        } ?: "No active call"
                    }",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            PhoneLibNative.stop()
        }
    }
}
