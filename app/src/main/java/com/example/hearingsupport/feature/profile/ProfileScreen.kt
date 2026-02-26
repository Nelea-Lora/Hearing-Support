package com.example.hearingsupport.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hearingsupport.feature.auth.AuthViewModel

@Composable
fun ProfileScreen(
    vm: AuthViewModel,
    onOpenDrawer: () -> Unit
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf("Иван Петров") }
    var email by rememberSaveable { mutableStateOf("ivan.petrov@example.com") }
    var phone by rememberSaveable { mutableStateOf("+7 (999) 123-45-67") }
    var password by rememberSaveable { mutableStateOf("password") }

    var editName by rememberSaveable { mutableStateOf(name) }
    var editEmail by rememberSaveable { mutableStateOf(email) }
    var editPhone by rememberSaveable { mutableStateOf(phone) }
    var editPassword by rememberSaveable { mutableStateOf(password) }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2B2B2B), Color(0xFF8A8A8A))
                )
            )
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 22.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF111111), Color(0xFFBEBEBE))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        tint = Color.White
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = "Профиль пользователя",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.96f),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = Color(0xFF111111).copy(alpha = 0.75f),
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "Личная\nинформация",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF111111)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!isEditing) {
                                    editName = name
                                    editEmail = email
                                    editPhone = phone
                                    editPassword = password
                                }
                                isEditing = !isEditing
                            },
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(text = if (isEditing) "Готово" else "Редактировать")
                        }
                    }

                    ProfileField(
                        title = "Имя пользователя",
                        icon = Icons.Outlined.Person,
                        value = if (isEditing) editName else name,
                        editable = isEditing,
                        onChange = { editName = it }
                    )

                    ProfileField(
                        title = "Email",
                        icon = Icons.Outlined.Email,
                        value = if (isEditing) editEmail else email,
                        editable = isEditing,
                        onChange = { editEmail = it }
                    )

                    ProfileField(
                        title = "Телефон",
                        icon = Icons.Outlined.Phone,
                        value = if (isEditing) editPhone else phone,
                        editable = isEditing,
                        onChange = { editPhone = it }
                    )

                    ProfilePasswordField(
                        title = "Пароль",
                        icon = Icons.Outlined.Lock,
                        value = if (isEditing) editPassword else password,
                        editable = isEditing,
                        onChange = { editPassword = it }
                    )

                    if (isEditing) {
                        Button(
                            onClick = {
                                name = editName.trim().ifEmpty { name }
                                email = editEmail.trim().ifEmpty { email }
                                phone = editPhone.trim().ifEmpty { phone }
                                password = editPassword.ifEmpty { password }
                                isEditing = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF111111),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Сохранить")
                        }
                    }

                    OutlinedButton(
                        onClick = vm::logout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.size(10.dp))
                        Text("Выйти")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ProfileField(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    editable: Boolean,
    onChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF111111)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111111).copy(alpha = 0.04f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF111111).copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )

                if (editable) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onChange,
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfilePasswordField(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    editable: Boolean,
    onChange: (String) -> Unit
) {
    val masked = remember(value) { "•".repeat(value.length.coerceAtLeast(6)) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF111111)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111111).copy(alpha = 0.04f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF111111).copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )

                if (editable) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Text(
                        text = masked,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }
}
