package com.example.parkingandroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RegisterScreen(
    onRegister: (email: String, password: String, fullName: String,
                 onResult: (Result<Unit>) -> Unit) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var fullName        by remember { mutableStateOf("") }
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage    by remember { mutableStateOf<String?>(null) }
    var isLoading       by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF4F6FA)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(Color(0xFFE8F1FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("P", color = Color(0xFF1F5EFF), fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Hesap Oluştur", color = Color(0xFF081B3A), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Parkını akıllıca yönet", color = Color(0xFF667085), fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(18.dp))
                    .background(Color.White, RoundedCornerShape(18.dp))
                    .padding(22.dp)
            ) {
                RegisterField("Ad Soyad", fullName, "Adınız Soyadınız") {
                    fullName = it; errorMessage = null
                }
                Spacer(modifier = Modifier.height(14.dp))
                RegisterField("E-posta", email, "ornek@email.com") {
                    email = it; errorMessage = null
                }
                Spacer(modifier = Modifier.height(14.dp))
                RegisterField("Şifre", password, "En az 6 karakter", isPassword = true) {
                    password = it; errorMessage = null
                }
                Spacer(modifier = Modifier.height(14.dp))
                RegisterField("Şifre Tekrar", confirmPassword, "Şifrenizi tekrar girin", isPassword = true) {
                    confirmPassword = it; errorMessage = null
                }

                errorMessage?.let {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(it, color = Color(0xFFE53935), fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = {
                        when {
                            fullName.isBlank() ->
                                errorMessage = "Ad soyad zorunludur."
                            !email.contains("@") || email.isBlank() ->
                                errorMessage = "Geçerli bir e-posta girin."
                            password.length < 6 ->
                                errorMessage = "Şifre en az 6 karakter olmalı."
                            password != confirmPassword ->
                                errorMessage = "Şifreler eşleşmiyor."
                            else -> {
                                isLoading = true
                                onRegister(email, password, fullName) { result ->
                                    isLoading = false
                                    result
                                        .onSuccess { onNavigateToLogin() }
                                        .onFailure { errorMessage = it.message }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F5EFF)),
                    enabled = !isLoading
                ) {
                    if (isLoading)
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    else
                        Text("Kayıt Ol", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            TextButton(onClick = onNavigateToLogin) {
                Text("Zaten hesabın var mı? Giriş Yap", color = Color(0xFF1F5EFF),
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RegisterField(
    label: String, value: String, placeholder: String,
    isPassword: Boolean = false, onValueChange: (String) -> Unit
) {
    Text(label, color = Color(0xFF172B4D), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color(0xFFB0BAC9)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else
            androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = Color(0xFF1F5EFF),
            unfocusedBorderColor = Color(0xFFE0E0E0)
        )
    )
}