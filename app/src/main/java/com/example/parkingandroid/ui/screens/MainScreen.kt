package com.example.parkingandroid.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkingandroid.data.model.ParkingSpot
import com.example.parkingandroid.data.model.SpotStatus

@Composable
fun MainScreen(
    spots: List<ParkingSpot>,
    onSpotClick: (Int) -> Unit,
    hasActiveReservation: Boolean = false,
    currentReservationSpotId: Int? = null,
    backendConnected: Boolean = false,
    lastUpdated: String = "",
    onRefresh: () -> Unit = {}
) {
    val occupiedCount  = spots.count { it.status == SpotStatus.OCCUPIED }
    val availableCount = spots.count { it.status == SpotStatus.AVAILABLE }
    val reservedCount  = spots.count { it.status == SpotStatus.RESERVED }
    val totalCount     = spots.size.takeIf { it > 0 } ?: 11
    val occupancyRate  = ((occupiedCount + reservedCount) * 100) / totalCount

    // Sol: B8, B9, B10, B11 | Sağ: B1, B2, B3, B4, B5, B6, B7
    val leftSpots  = spots.filter { it.id in 8..11 }.sortedBy { it.id }
    val rightSpots = spots.filter { it.id in 1..7  }.sortedBy { it.id }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF4F6FA)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            // ── Başlık ────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Otopark", color = Color(0xFF081B3A),
                        fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    if (lastUpdated.isNotEmpty()) {
                        Text("Son güncelleme: $lastUpdated",
                            color = Color(0xFF9DA8B5), fontSize = 11.sp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile",
                            tint = Color(0xFF1F5EFF), modifier = Modifier.size(20.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                if (backendConnected) Color(0xFFE8F5E9) else Color(0xFFFBE9E7),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).background(
                            if (backendConnected) Color(0xFF2E7D32) else Color(0xFFBF360C),
                            CircleShape
                        ))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            if (backendConnected) "Canlı" else "Bağlanıyor",
                            color = if (backendConnected) Color(0xFF2E7D32) else Color(0xFFBF360C),
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── İstatistik Kartları ───────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Dolu",    occupiedCount.toString(),  Color(0xFFE53935), Modifier.weight(1f))
                StatCard("Boş",     availableCount.toString(), Color(0xFF03A94D), Modifier.weight(1f))
                StatCard("Rezerve", reservedCount.toString(),  Color(0xFFFFB300), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Doluluk ───────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Doluluk Oranı", color = Color(0xFF344054),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("$occupancyRate%", color = Color(0xFFFF4B00),
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (hasActiveReservation) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFFFF3E0), RoundedCornerShape(12.dp)).padding(10.dp)) {
                    Text("⚠ Zaten aktif rezervasyonunuz var.",
                        color = Color(0xFF7A5000), fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── Park Grid: Sol(4) | Yol | Sağ(7) ────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth().height(520.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A3A)),
                elevation = CardDefaults.cardElevation(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // ── Sol Şerit (B8-B11, 4 spot) ──────────────────────
                    Column(
                        modifier = Modifier.weight(2.2f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("◀ Sol Şerit", color = Color.White.copy(.5f),
                            fontSize = 9.sp, modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center)
                        leftSpots.forEach { spot ->
                            ParkingCarItem(
                                spot = spot,
                                onSpotClick = onSpotClick,
                                hasActiveReservation = hasActiveReservation,
                                isCurrentReservation = currentReservationSpotId == spot.id,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                        // Sağ tarafı doldurmak için boşluk
                        repeat(7 - leftSpots.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    // ── Orta Yol ─────────────────────────────────────────
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .background(Color(0xFF0D1520))
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            repeat(8) {
                                Box(modifier = Modifier.width(3.dp).height(22.dp)
                                    .background(Color.White.copy(.4f), RoundedCornerShape(2.dp)))
                            }
                        }
                    }

                    // ── Sağ Şerit (B1-B7, 7 spot) ───────────────────────
                    Column(
                        modifier = Modifier.weight(2.2f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Sağ Şerit ▶", color = Color.White.copy(.5f),
                            fontSize = 9.sp, modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center)
                        rightSpots.forEach { spot ->
                            ParkingCarItem(
                                spot = spot,
                                onSpotClick = onSpotClick,
                                hasActiveReservation = hasActiveReservation,
                                isCurrentReservation = currentReservationSpotId == spot.id,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── Renk Açıklamaları ─────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(Color(0xFF03A94D), "Boş")
                LegendItem(Color(0xFFFFC107), "Rezerve")
                LegendItem(Color(0xFFE53935), "Dolu")
            }
        }
    }
}

@Composable
private fun ParkingCarItem(
    spot: ParkingSpot,
    onSpotClick: (Int) -> Unit,
    hasActiveReservation: Boolean,
    isCurrentReservation: Boolean,
    modifier: Modifier = Modifier
) {
    val targetColor = when (spot.status) {
        SpotStatus.AVAILABLE -> Color(0xFF03A94D)
        SpotStatus.RESERVED  -> Color(0xFFFFC107)
        SpotStatus.OCCUPIED  -> Color(0xFFE53935)
    }
    // Animasyonlu renk geçişi
    val carColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 600),
        label = "spotColor"
    )

    val clickable = (spot.status == SpotStatus.AVAILABLE && !hasActiveReservation) || isCurrentReservation

    Column(
        modifier = modifier
            .alpha(if (clickable) 1f else 0.75f)
            .clickable(enabled = clickable) { onSpotClick(spot.id) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(Color(0xFF111827), RoundedCornerShape(8.dp))
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            CarShape(color = carColor)
            if (isCurrentReservation) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).size(13.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = Color(0xFF03A94D), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("B${spot.id}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(
            when (spot.status) {
                SpotStatus.AVAILABLE -> "BOŞ"
                SpotStatus.RESERVED  -> "REZ"
                SpotStatus.OCCUPIED  -> "DOLU"
            },
            color = Color.White.copy(.6f), fontSize = 7.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CarShape(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRoundRect(color, Offset(w * .18f, h * .14f), Size(w * .64f, h * .56f), CornerRadius(12f))
        drawRoundRect(Color.White.copy(.28f), Offset(w * .29f, h * .23f), Size(w * .42f, h * .17f), CornerRadius(7f))
        listOf(w * .29f to h * .74f, w * .71f to h * .74f).forEach { (cx, cy) ->
            drawCircle(Color(0xFF111827), w * .07f, Offset(cx, cy))
            drawCircle(Color.White, w * .022f, Offset(cx, cy))
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, color: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Color(0xFF667085), fontSize = 11.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(3.dp))
            Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, color = Color(0xFF344054), fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}