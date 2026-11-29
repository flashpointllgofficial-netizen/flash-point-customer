package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.flashpoint.customer.AppState
import com.flashpoint.customer.ui.GoogleButton
import com.flashpoint.customer.ui.OrDivider
import com.flashpoint.customer.ui.theme.Logo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    register: Boolean, s: AppState, onBack: () -> Unit, onSwitch: () -> Unit,
    onLogin: (String, String) -> Unit, onRegister: (String, String, String, String) -> Unit,
    onGoogle: (android.content.Context) -> Unit,
) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(title = { Text(if (register) "Create account" else "Sign in") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (register) "Welcome to FLASH POINT" else "Welcome back", style = MaterialTheme.typography.titleLarge)

            // 1st option: Google
            GoogleButton({ onGoogle(ctx) }, enabled = !s.authLoading)
            OrDivider()

            // 2nd option: email and password
            if (register) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Phone") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
            }
            OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton({ show = !show }) {
                        Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, if (show) "Hide password" else "Show password")
                    }
                })
            s.authError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button({ if (register) onRegister(name, email, phone, password) else onLogin(email, password) },
                Modifier.fillMaxWidth().height(52.dp), enabled = !s.authLoading) {
                if (s.authLoading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text(if (register) "Continue with email" else "Sign in with email")
            }
            TextButton(onSwitch) {
                Text(if (register) "Already have an account? Sign in" else "New to FLASH POINT? Sign up")
            }
        }
    }
}
