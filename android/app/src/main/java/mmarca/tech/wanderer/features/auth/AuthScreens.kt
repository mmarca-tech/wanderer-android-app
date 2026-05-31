package mmarca.tech.wanderer.features.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mmarca.tech.wanderer.core.design.ErrorState
import mmarca.tech.wanderer.core.design.LabeledTextField
import mmarca.tech.wanderer.core.network.WandererRepository

@Composable
fun ConnectScreen(
    initialServerUrl: String,
    repository: WandererRepository,
    onConnected: () -> Unit,
    onLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var server by remember { mutableStateOf(initialServerUrl.ifBlank { "http://10.0.2.2:3000" }) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Connect to wanderer", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Use your self-hosted Wanderer web URL. For the Android emulator, localhost on your machine is usually http://10.0.2.2:3000.")
        Spacer(Modifier.height(20.dp))
        LabeledTextField(server, { server = it }, "Server URL")
        Spacer(Modifier.height(12.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    runCatching {
                        repository.saveServerUrl(server)
                        repository.home()
                    }.onSuccess {
                        onConnected()
                    }.onFailure {
                        error = it.message ?: "Could not connect"
                    }
                }
            },
        ) {
            Text("Save and continue")
        }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onLogin) {
            Text("Log in")
        }
        error?.let { ErrorState(it) }
    }
}

@Composable
fun LoginScreen(
    repository: WandererRepository,
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var identity by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var resetEmail by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Login", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        LabeledTextField(identity, { identity = it }, "Username or email")
        androidx.compose.material3.OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    runCatching { repository.login(identity, password) }
                        .onSuccess { onLoggedIn() }
                        .onFailure { error = it.message ?: "Login failed" }
                }
            },
        ) { Text("Login") }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onRegister) { Text("Create account") }
        Spacer(Modifier.height(24.dp))
        Text("Password reset", fontWeight = FontWeight.SemiBold)
        LabeledTextField(resetEmail, { resetEmail = it }, "Email")
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    runCatching { repository.requestPasswordReset(resetEmail) }
                        .onFailure { error = it.message ?: "Password reset failed" }
                }
            },
        ) { Text("Send reset email") }
        error?.let { ErrorState(it) }
    }
}

@Composable
fun RegisterScreen(
    repository: WandererRepository,
    onRegistered: () -> Unit,
    onLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Register", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        LabeledTextField(username, { username = it }, "Username")
        LabeledTextField(email, { email = it }, "Email")
        androidx.compose.material3.OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    runCatching { repository.register(username, email, password) }
                        .onSuccess { onRegistered() }
                        .onFailure { error = it.message ?: "Registration failed" }
                }
            },
        ) { Text("Register") }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onLogin) { Text("Back to login") }
        error?.let { ErrorState(it) }
    }
}
