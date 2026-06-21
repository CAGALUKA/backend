package com.example.parkingandroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkingandroid.data.model.User
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(
    user: User?,
    onLogout: () -> Unit,
    reservationCount: Int = 0,
    activeReservationSpot: String? = null
) {
    val dateFmt = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF4F6FA)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 28.dp)
        ) {
            Text("Profil", color = Color(0xFF081B3A), fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold)

            Spacer(modifier = Modifier.height(22.dp))

            // ── Kullanıcı Kartı ────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(7.dp, RoundedCornerShape(22.dp))
                    .background(Color.White, RoundedCornerShape(22.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color(0xFFE8F1FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(86.dp),
                        tint = Color(0xFF1F5EFF)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    user?.fullName ?: "Kullanıcı",
                    color = Color(0xFF081B3A),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProfileInfoRow(Icons.Default.Email, user?.email ?: "—")
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInfoRow(
                    Icons.Default.DateRange,
                    "Üyelik: ${user?.let { dateFmt.format(Date(it.createdAt)) } ?: "—"}"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── İstatistik Kartları ────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileStatCard(
                    title = "Toplam\nRezervasyonum",
                    value = reservationCount.toString(),
                    color = Color(0xFF1F5EFF),
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    title = "Aktif\nSpot",
                    value = activeReservationSpot ?: "—",
                    color = if (activeReservationSpot != null) Color(0xFFFF8C00) else Color(0xFF9DA8B5),
                    modifier = Modifier.weight(1f)
                )
            }

            // ── Aktif rezervasyon banner'ı ─────────────────────────────────────
            if (activeReservationSpot != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF8E1), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⏳", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Aktif rezervasyonunuz: Spot $activeReservationSpot",
                            color = Color(0xFF7A5000),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // ── Çıkış ─────────────────────────────────────────────────────────
            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFECEC))
            ) {
                Text("Çıkış Yap", color = Color(0xFFD32F2F),
                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF8F9FB), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null,
            tint = Color(0xFF1F5EFF), modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, color = Color(0xFF344054), fontSize = 14.sp)
    }
}

@Composable
private fun ProfileStatCard(title: String, value: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = Color(0xFF667085), fontSize = 11.sp,
                textAlign = TextAlign.Center, lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}