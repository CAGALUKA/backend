package com.example.parkingandroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ReservationStatusScreen(
    spotId: Int,
    remainingSeconds: Int,
    showVerificationInput: Boolean,
    verificationCode: String?,         // ← Test modu; prodüksiyonda buraya null geçin
    verificationError: String?,
    onVerifyCode: (String) -> Boolean,
    onBackToMap: () -> Unit,
    onCancelReservation: () -> Unit
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timerText = "%02d:%02d".format(minutes, seconds)
    val timerLow  = remainingSeconds < 120

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6FA))
    ) {
        // ── Turuncu başlık ────────────────────────────────────────────────────
        Box(
            modifier = Modifier.fillMaxWidth().height(56.dp).background(Color(0xFFFF4B00)),
            contentAlignment = Alignment.Center
        ) {
            Text("Rezervasyon Durumu", color = Color.White,
                fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Onay kartı ────────────────────────────────────────────────────
            Column(
                modifier = Modifier.fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(18.dp))
                    .background(Color.White, RoundedCornerShape(18.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(66.dp).background(Color(0xFFD9FBE4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = Color(0xFF03A94D), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Rezervasyon Onaylandı!", color = Color(0xFF081B3A),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Park yeri başarıyla rezerve edildi.", color = Color(0xFF667085), fontSize = 14.sp)

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFFF0F4FF), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("Park Yeri: ", color = Color(0xFF667085), fontSize = 15.sp)
                    Text("B$spotId", color = Color(0xFF081B3A),
                        fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                // ── Geri sayım (doğrulama başlayana kadar göster) ─────────────
                if (!showVerificationInput) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Park için kalan süre", color = Color(0xFF667085), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        timerText,
                        color = if (timerLow) Color(0xFFE53935) else Color(0xFFFF4B00),
                        fontSize = 42.sp, fontWeight = FontWeight.ExtraBold
                    )
                    if (timerLow) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Süre dolmak üzere!", color = Color(0xFFE53935),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // ── Doğrulama Kartı (araç tespit edilince görünür) ─────────────────
            if (showVerificationInput) {
                Spacer(modifier = Modifier.height(16.dp))
                VerificationCard(
                    spotId = spotId,
                    testCode = verificationCode,
                    error = verificationError,
                    onVerify = { code ->
                        val success = onVerifyCode(code)
                        if (success) onBackToMap()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── İptal butonu (doğrulama yokken göster) ───────────────────────
            if (!showVerificationInput) {
                OutlinedButton(
                    onClick = { onCancelReservation(); onBackToMap() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD32F2F))
                ) {
                    Text("Rezervasyonu İptal Et", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ── Doğrulama Kartı ───────────────────────────────────────────────────────────
@Composable
private fun VerificationCard(
    spotId: Int,
    testCode: String?,
    error: String?,
    onVerify: (String) -> Unit
) {
    var inputCode by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .background(Color.White, RoundedCornerShape(18.dp))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(56.dp).background(Color(0xFFFFF8E1), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("📧", fontSize = 24.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("Araç Tespit Edildi!", color = Color(0xFF081B3A),
            fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "B$spotId nolu alanda araç tespit edildi.\n" +
                    "E-posta adresinize gönderilen 6 haneli kodu girin.",
            color = Color(0xFF667085), fontSize = 13.sp,
            textAlign = TextAlign.Center, lineHeight = 20.sp
        )

        // ── 🔴 Test Modu (prodüksiyonda bu bloğu sil) ────────────────────────
        if (testCode != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFFFE0E0), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(
                    "🔴  Test Modu — Kodunuz: $testCode",
                    color = Color(0xFFB71C1C),
                    fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        // ─────────────────────────────────────────────────────────────────────

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = inputCode,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) inputCode = it },
            label = { Text("6 haneli doğrulama kodu") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = Color(0xFF1F5EFF),
                unfocusedBorderColor = Color(0xFFE0E0E0),
                errorBorderColor     = Color(0xFFE53935)
            ),
            isError = error != null
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(error, color = Color(0xFFE53935), fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onVerify(inputCode) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03A94D)),
            enabled = inputCode.length == 6
        ) {
            Text("Doğrula  →  Spot Kilitle", color = Color.White,
                fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}