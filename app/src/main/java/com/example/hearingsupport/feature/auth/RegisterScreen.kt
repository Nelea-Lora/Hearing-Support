package com.example.hearingsupport.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.Email
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun RegisterScreen(
    vm: AuthViewModel,
    onBack: () -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    val state by vm.state.collectAsState()

    val canSubmit = state.username.isNotBlank() && state.password.isNotBlank()
    val email = state.email.trim()
    val emailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    if (state.error != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::clearError,
            confirmButton = {
                TextButton(onClick = vm::clearError) {
                    Text("OK")
                }
            },
            title = { Text("Ошибка") },
            text = { Text(state.error ?: "") }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primaryContainer)
                )
            )
            .padding(horizontal = 20.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 18.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(42.dp),
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Регистрация",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TextField(
                        value = state.username,
                        onValueChange = vm::setUsername,
                        modifier = Modifier.widthIn(min = 280.dp),
                        singleLine = true,
                        placeholder = { Text("Имя пользователя") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            unfocusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            disabledIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        )
                    )

                    TextField(
                        value = state.email,
                        onValueChange = vm::setEmail,
                        modifier = Modifier.widthIn(min = 280.dp),
                        singleLine = true,
                        placeholder = { Text("Email") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        shape = RoundedCornerShape(28.dp),
                        isError = email.isNotEmpty() && !emailValid,
                        supportingText = {
                            if (email.isNotEmpty() && !emailValid) Text("Введите корректный email (например: name@example.com)")
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            unfocusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            disabledIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )

                    TextField(
                        value = state.password,
                        onValueChange = vm::setPassword,
                        modifier = Modifier.widthIn(min = 280.dp),
                        singleLine = true,
                        placeholder = { Text("Пароль") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            unfocusedIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                            disabledIndicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        ),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = vm::register,
                    enabled = canSubmit,
                    modifier = Modifier
                        .height(56.dp)
                        .widthIn(min = 280.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                    )
                ) {
                    Text(text = "Зарегистрироваться", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onForgotPasswordClick) {
                    Text(
                        text = "Забыли пароль?",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}
