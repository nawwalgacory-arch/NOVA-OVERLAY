package com.nova.overlay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF081426)
private val Panel = Color(0xFF12243B)
private val Blue = Color(0xFF35A7FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaApp() }
    }
}

@Composable
private fun NovaApp() {
    var tab by remember { mutableIntStateOf(0) }
    var selectedGame by remember { mutableStateOf("Pilih game") }
    var selectedPreset by remember { mutableStateOf("Belum ada preset") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel)) {
        Scaffold(containerColor = Navy, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.Layers, null) }, label = { Text("Overlay") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Nova EKD") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Collections, null) }, label = { Text("Preset") })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp)) {
                Text("NOVA OVERLAY", fontSize = 25.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Custom overlay workspace", color = Color.LightGray, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                when (tab) {
                    0 -> OverlayPage(selectedPreset) 
                    1 -> EkdPage(selectedGame) { selectedGame = it }
                    else -> PresetPage(selectedPreset) { selectedPreset = it }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun OverlayPage(selectedPreset: String) {
    var scale by remember { mutableFloatStateOf(1f) }
    var alpha by remember { mutableFloatStateOf(1f) }
    var chroma by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(true) }
    SectionCard("Overlay & Pratinjau") {
        Text("Pilih gambar overlay. PNG transparan akan mempertahankan bentuk/sketsanya.", color = Color.LightGray)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF1C3551), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            if (showPreview) Box(Modifier.size(width = (150 * scale).dp, height = (72 * scale).dp).background(Blue.copy(alpha = alpha), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Text("PREVIEW", color = Color.White, fontWeight = FontWeight.Bold)
            } else Text("Pratinjau disembunyikan", color = Color.LightGray)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tampilkan pratinjau", Modifier.weight(1f), color = Color.White)
            Switch(showPreview, { showPreview = it })
        }
        Text("Ukuran: ${(scale * 100).toInt()}%", color = Color.White)
        Slider(scale, { scale = it }, valueRange = 0.5f..2f)
        Text("Transparansi: ${(alpha * 100).toInt()}%", color = Color.White)
        Slider(alpha, { alpha = it })
    }
    SectionCard("Chroma Key") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Aktifkan chroma key", Modifier.weight(1f), color = Color.White)
            Switch(chroma, { chroma = it })
        }
        Text(if (chroma) "Kontrol warna, tolerance, dan edge softness menyusul pada editor media." else "Menghapus warna latar tertentu dari media overlay.", color = Color.LightGray)
    }
    SectionCard("Preset aktif") {
        Text(selectedPreset, color = Color.White)
        Text("Pilih preset tersimpan dari tab Preset untuk menerapkan posisi/ukuran.", color = Color.LightGray)
    }
}

@Composable
private fun EkdPage(selectedGame: String, onGame: (String) -> Unit) {
    var quality by remember { mutableFloatStateOf(0.5f) }
    var enhancement by remember { mutableFloatStateOf(0.4f) }
    SectionCard("Nova EKD · Grafis per game") {
        Text("Pilih game terlebih dahulu", color = Color.White)
        var expanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { expanded = true }) { Text(selectedGame) }
            DropdownMenu(expanded, { expanded = false }) {
                listOf("Mobile Legends", "PUBG MOBILE", "Free Fire", "Genshin Impact", "Game lain").forEach {
                    DropdownMenuItem(text = { Text(it) }, onClick = { onGame(it); expanded = false })
                }
            }
        }
        Text("Profil kualitas: ${(quality * 100).toInt()}%", color = Color.White)
        Slider(quality, { quality = it })
        Text("Intensitas peningkatan visual: ${(enhancement * 100).toInt()}%", color = Color.White)
        Slider(enhancement, { enhancement = it })
        Text("UI rancangan awal. Efek grafis nyata memerlukan integrasi yang didukung game, GPU, dan perangkat.", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun PresetPage(selectedPreset: String, onSelect: (String) -> Unit) {
    SectionCard("Preset posisi overlay") {
        Text("Pilih preset agar tidak perlu mengatur posisi dari awal setiap kali.", color = Color.LightGray)
        listOf("Kiri atas", "Kanan atas", "Kiri bawah", "Kanan bawah", "Tengah", "Custom tersimpan").forEach { preset ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selectedPreset == preset, onClick = { onSelect(preset) })
                Text(preset, color = Color.White)
            }
        }
        Text("Preset menyimpan tata letak. Gambar overlay perlu diimpor sekali lalu disimpan di aplikasi.", color = Color.LightGray, fontSize = 12.sp)
    }
}
