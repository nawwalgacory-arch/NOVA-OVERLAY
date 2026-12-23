package com.nova.overlay

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as Pixel
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.IBinder
import android.content.pm.ServiceInfo
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

private val Navy = Color(0xFF081426)
private val Panel = Color(0xFF12243B)
private val Blue = Color(0xFF35A7FF)
private const val PREFS = "nova_overlay_settings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaApp(this) }
    }
}

@Composable
private fun NovaApp(activity: Activity) {
    val prefs = remember { activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }
    var game by remember { mutableStateOf(prefs.getString("game", "") ?: "") }
    var ekdMode by remember { mutableStateOf("ORGI") }
    var ekdStrength by remember { mutableFloatStateOf(.4f) }
    var ekdQuality by remember { mutableFloatStateOf(.5f) }
    var uri by remember { mutableStateOf(prefs.getString("image_uri", null)?.let(Uri::parse)) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(prefs.getFloat("scale", 1f)) }
    var alpha by remember { mutableFloatStateOf(prefs.getFloat("alpha", 1f)) }
    var touchThrough by remember { mutableStateOf(prefs.getBoolean("touch_through", true)) }
    var preset by remember { mutableStateOf(prefs.getString("preset", "Belum ada preset") ?: "Belum ada preset") }
    var posX by remember { mutableFloatStateOf(prefs.getFloat("pos_x", 0.05f)) }
    var posY by remember { mutableFloatStateOf(prefs.getFloat("pos_y", 0.12f)) }
    var tolerance by remember { mutableFloatStateOf(prefs.getFloat("chroma_tolerance", 65f)) }
    var softness by remember { mutableFloatStateOf(prefs.getFloat("chroma_softness", 25f)) }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen ->
        if (chosen != null) {
            val decoded = decodeOverlayBitmap(activity, chosen)
            if (decoded == null) {
                status = "Gambar tidak dapat dibuka. Pilih file gambar lain."
            } else {
                try { activity.contentResolver.takePersistableUriPermission(chosen, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
                uri = chosen
                bitmap = decoded
                prefs.edit().putString("image_uri", chosen.toString()).apply()
                status = "Gambar siap dipratinjau."
            }
        }
    }
    LaunchedEffect(uri) {
        if (uri != null && bitmap == null) {
            val restored = decodeOverlayBitmap(activity, uri!!)
            bitmap = restored
            if (restored == null) {
                status = "Gambar tersimpan tidak dapat diakses. Pilih ulang gambar atau hapus pilihan lama."
            }
        }
    }
    LaunchedEffect(game) {
        val key = normalizeGameProfileKey(game)
        ekdMode = availableEkdMode(normalizeEkdMode(prefs.getString("ekd_${key}_mode", "ORGI")), BuildConfig.DEV_BUILD)
        ekdStrength = normalizeEkdControl(prefs.getFloat("ekd_${key}_strength", .4f), .4f)
        ekdQuality = normalizeEkdControl(prefs.getFloat("ekd_${key}_quality", .5f), .5f)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel)) {
        Scaffold(containerColor = Navy, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.Layers, null) }, label = { Text("Overlay") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Nova EKD") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Collections, null) }, label = { Text("Preset") })
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(18.dp)) {
                Text("NOVA OVERLAY", fontSize = 25.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Custom overlay workspace", color = Color.LightGray, fontSize = 12.sp)
                if (status.isNotBlank()) Text(status, color = Blue, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(14.dp))
                when (tab) {
                    0 -> OverlayPage(bitmap, uri != null, ekdMode, ekdStrength, ekdQuality, scale, { scale = it; prefs.edit().putFloat("scale", it).apply() },
                        alpha, { alpha = it; prefs.edit().putFloat("alpha", it).apply() },
                        tolerance, { tolerance = it; prefs.edit().putFloat("chroma_tolerance", it).apply() }, softness, { softness = it; prefs.edit().putFloat("chroma_softness", it).apply() },
                        touchThrough = touchThrough,
                        onTouchThrough = { enabled ->
                            touchThrough = enabled
                            prefs.edit().putBoolean("touch_through", enabled).apply()
                            status = if (enabled) "Mode sentuhan tembus aktif. Overlay tidak bisa digeser saat mode ini aktif." else "Mode geser aktif. Overlay dapat dipindahkan dengan menyeret gambar."
                        },
                        onPick = { picker.launch(arrayOf("image/*")) },
                        onClear = {
                            activity.stopService(Intent(activity, NovaOverlayService::class.java))
                            uri?.let { deleteOwnedChromaFile(activity, it) }
                            uri = null
                            bitmap = null
                            prefs.edit().remove("image_uri").apply()
                            status = "Gambar overlay dihapus."
                        },
                        onKey = {
                            val src = bitmap
                            if (src == null) status = "Pilih gambar dahulu."
                            else try {
                                val result = keyGreen(src, tolerance, softness)
                                val file = File(activity.filesDir, "nova-key-" + System.currentTimeMillis() + ".png")
                                FileOutputStream(file).use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                uri?.let { deleteOwnedChromaFile(activity, it) }
                                uri = Uri.fromFile(file); bitmap = result
                                prefs.edit().putString("image_uri", uri.toString()).apply()
                                status = "Chroma key diterapkan."
                            } catch (e: Exception) { status = "Gagal memproses gambar: " + e.message }
                        },
                        onShow = {
                            if (uri == null) status = "Pilih gambar overlay dahulu."
                            else if (!android.provider.Settings.canDrawOverlays(activity)) {
                                activity.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + activity.packageName)))
                                status = "Aktifkan izin tampil di atas aplikasi lain, lalu kembali."
                            } else {
                                val intent = Intent(activity, NovaOverlayService::class.java)
                                intent.putExtra("uri", uri.toString()); intent.putExtra("scale", scale); intent.putExtra("alpha", alpha)
                                intent.putExtra("posX", posX); intent.putExtra("posY", posY)
                                intent.putExtra("ekdMode", ekdMode); intent.putExtra("ekdStrength", ekdStrength); intent.putExtra("ekdQuality", ekdQuality)
                                intent.putExtra("touchThrough", touchThrough)
                                try {
                                    activity.startForegroundService(intent)
                                    status = "Perintah menampilkan overlay dikirim. Periksa notifikasi NOVA OVERLAY."
                                } catch (e: Exception) {
                                    status = when (e) {
                                        is SecurityException -> "Android menolak izin layanan overlay. Periksa izin tampil di atas aplikasi lain dan izin notifikasi."
                                        else -> "Overlay gagal dimulai: " + (e.message ?: "kesalahan sistem")
                                    }
                                }
                            }
                        },
                        onHide = { activity.stopService(Intent(activity, NovaOverlayService::class.java)); status = "Overlay dihentikan." }
                    )
                    1 -> EkdPage(game, { game = it; prefs.edit().putString("game", it).apply() }, { ekdMode = it }, { ekdStrength = it }, { ekdQuality = it })
                    else -> PresetPage(preset, posX, posY, { name ->
                        preset = name
                        when (name) {
                            "Kiri atas" -> { posX = .03f; posY = .06f; scale = .8f; alpha = 1f }
                            "Kanan atas" -> { posX = .72f; posY = .06f; scale = .8f; alpha = 1f }
                            "Kiri bawah" -> { posX = .03f; posY = .72f; scale = 1f; alpha = 1f }
                            "Kanan bawah" -> { posX = .65f; posY = .72f; scale = 1f; alpha = 1f }
                            "Tengah" -> { posX = .38f; posY = .38f; scale = 1.2f; alpha = .9f }
                        }
                        prefs.edit().putString("preset", name).putFloat("pos_x", posX).putFloat("pos_y", posY).putFloat("scale", scale).putFloat("alpha", alpha).apply()
                    }, { x, y ->
                        posX = x; posY = y
                        prefs.edit().putFloat("pos_x", x).putFloat("pos_y", y).apply()
                    }, {
                        preset = "Custom tersimpan"
                        prefs.edit().putString("preset", preset).putFloat("pos_x", posX).putFloat("pos_y", posY).putFloat("scale", scale).putFloat("alpha", alpha).apply()
                        status = "Preset custom tersimpan. Posisi akan dipakai saat overlay ditampilkan."
                    })
                }
            }
        }
    }
}

@Composable
private fun CardSection(title: String, body: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 14.dp), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp)); body()
        }
    }
}

@Composable
private fun OverlayPage(
    bitmap: Bitmap?, hasSavedUri: Boolean, ekdMode: String, ekdStrength: Float, ekdQuality: Float, scale: Float, setScale: (Float) -> Unit, alpha: Float, setAlpha: (Float) -> Unit,
    tolerance: Float, setTolerance: (Float) -> Unit, softness: Float, setSoftness: (Float) -> Unit,
    touchThrough: Boolean, onTouchThrough: (Boolean) -> Unit,
    onPick: () -> Unit, onClear: () -> Unit, onKey: () -> Unit, onShow: () -> Unit, onHide: () -> Unit
) {
    val previewBitmap = remember(bitmap, ekdMode, ekdStrength, ekdQuality) {
        bitmap?.let { source -> sharpenForEkd(source, ekdSharpnessAmount(ekdMode, ekdStrength, ekdQuality)) }
    }
    CardSection("Overlay & Pratinjau") {
        Button(onClick = onPick, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("Pilih gambar dari perangkat") }
        OutlinedButton(onClick = onClear, enabled = hasSavedUri, modifier = Modifier.fillMaxWidth()) { Text("Hapus gambar yang dipilih") }
        Box(Modifier.fillMaxWidth().height(190.dp).background(Color(0xFF1C3551), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            if (previewBitmap != null) Image(previewBitmap.asImageBitmap(), contentDescription = "Pratinjau gambar overlay NOVA", modifier = Modifier.fillMaxWidth(.85f).height(165.dp),
                colorFilter = ColorFilter.colorMatrix(ComposeColorMatrix(ekdComposeMatrix(ekdMode, ekdStrength, ekdQuality))))
            else Text("Pratinjau gambar muncul di sini", color = Color.LightGray)
        }
        Text("Ukuran: " + (scale * 100).toInt() + "%", color = Color.White)
        Slider(scale, setScale, valueRange = .25f..2.5f)
        Text("Transparansi: " + (alpha * 100).toInt() + "%", color = Color.White)
        Slider(alpha, setAlpha)
        OutlinedButton(onClick = { onTouchThrough(!touchThrough) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (touchThrough) "Mode sentuhan: TEMBUS ke game" else "Mode sentuhan: GESER overlay")
        }
        Text(if (touchThrough) "Mode ini membuat seluruh jendela overlay tidak menerima sentuhan. Ini belum berupa area tembus per-piksel mengikuti bentuk gambar; dukungan sentuhan juga dapat dibatasi Android 12+ atau aplikasi tertentu." else "Mode geser membuat jendela overlay menerima sentuhan agar gambar dapat dipindahkan; area transparan belum dijamin tembus ke game.", color = Color.LightGray, fontSize = 11.sp)
        Button(onClick = onShow, enabled = bitmap != null, modifier = Modifier.fillMaxWidth()) { Text("Tampilkan overlay di layar") }
        OutlinedButton(onClick = onHide, modifier = Modifier.fillMaxWidth()) { Text("Hentikan overlay") }
    }
    CardSection("Chroma Key · Gambar") {
        Text("Tolerance " + tolerance.toInt(), color = Color.White); Slider(tolerance, setTolerance, valueRange = 0f..180f)
        Text("Edge softness " + softness.toInt(), color = Color.White); Slider(softness, setSoftness, valueRange = 0f..100f)
        Button(onClick = onKey, enabled = bitmap != null, modifier = Modifier.fillMaxWidth()) { Text("Hapus latar hijau") }
        Text("Versi ini memproses gambar diam dengan key hijau; chroma key video belum tersedia.", color = Color.LightGray, fontSize = 12.sp)
    }
}

// Decode large gallery images at a practical size to reduce memory pressure on phones.
private fun openOverlayInputStream(context: Context, uri: Uri) =
    if (uri.scheme == "file") {
        uri.path?.let { path -> File(path).takeIf { it.isFile }?.inputStream() }
    } else {
        context.contentResolver.openInputStream(uri)
    }

// Only remove temporary chroma-key files created by this app; never delete gallery content.
private fun deleteOwnedChromaFile(context: Context, uri: Uri) {
    if (uri.scheme != "file") return
    try {
        val file = uri.path?.let(::File) ?: return
        val appFiles = context.filesDir.canonicalFile
        val candidate = file.canonicalFile
        if (candidate.parentFile == appFiles && candidate.name.startsWith("nova-key-")) {
            candidate.delete()
        }
    } catch (_: Exception) {
        // Cleanup is best-effort and must not interrupt overlay controls.
    }
}

// Supports both gallery content:// URIs and NOVA's own file:// chroma-key output.
private fun decodeOverlayBitmap(context: Context, uri: Uri, maxDimension: Int = 1600): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openOverlayInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        openOverlayInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    } catch (_: Exception) {
        null
    }
}

private fun ekdComposeMatrix(mode: String, strength: Float = .4f, quality: Float = .5f): FloatArray {
    // This matrix is applied to NOVA's overlay image only, not to the game renderer.
    val amount = strength.coerceIn(0f, 1f)
    val qualityFactor = .75f + quality.coerceIn(0f, 1f) * .5f
    val saturation = when (mode) {
        "VIVID" -> 1f + (.55f * qualityFactor)
        "SUPER" -> 1f + (.18f * amount)
        // SUPER EKD keeps original colour character with a restrained VIVID lift.
        "SUPER EKD" -> 1f + (.18f * qualityFactor)
        "COSTUM" -> 1f + (.35f * amount * qualityFactor)
        else -> 1f
    }
    val contrast = when (mode) {
        "VIVID" -> 1f + (.12f * qualityFactor)
        "SUPER" -> 1f + (.14f * amount)
        "SUPER EKD" -> 1f + (.16f * qualityFactor)
        "COSTUM" -> 1f + (.25f * amount * qualityFactor)
        else -> 1f
    }
    val m = ColorMatrix()
    m.setSaturation(saturation)
    m.postConcat(ColorMatrix(floatArrayOf(
        contrast,0f,0f,0f,0f, 0f,contrast,0f,0f,0f, 0f,0f,contrast,0f,0f, 0f,0f,0f,1f,0f
    )))
    return m.array
}

internal fun ekdSharpnessAmount(mode: String, strength: Float, quality: Float): Float = when (mode) {
    "SUPER" -> .48f * (.75f + quality.coerceIn(0f, 1f) * .5f)
    // Strongest profile: prioritise detail while retaining a user-controlled intensity.
    "SUPER EKD" -> (.8f * (.65f + strength.coerceIn(0f, 1f) * .35f) *
        (.85f + quality.coerceIn(0f, 1f) * .3f)).coerceAtMost(.8f)
    else -> 0f
}

// Lightweight 3x3 unsharp-style convolution for the selected still overlay image.
private fun sharpenForEkd(source: Bitmap, amount: Float): Bitmap {
    if (amount <= 0.001f || source.width < 3 || source.height < 3) return source
    val width = source.width
    val height = source.height
    val input = IntArray(width * height)
    val output = IntArray(width * height)
    source.getPixels(input, 0, width, 0, 0, width, height)
    val a = amount.coerceIn(0f, 0.8f)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val index = y * width + x
            if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                output[index] = input[index]
                continue
            }
            val center = input[index]
            val left = input[index - 1]
            val right = input[index + 1]
            val up = input[index - width]
            val down = input[index + width]
            fun channel(shift: Int): Int {
                val base = (center ushr shift) and 0xff
                val neighbors = ((left ushr shift) and 0xff) + ((right ushr shift) and 0xff) +
                    ((up ushr shift) and 0xff) + ((down ushr shift) and 0xff)
                return (base * (1f + 4f * a) - neighbors * a).toInt().coerceIn(0, 255)
            }
            output[index] = Pixel.argb(
                Pixel.alpha(center), channel(16), channel(8), channel(0)
            )
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
        it.setPixels(output, 0, width, 0, 0, width, height)
    }
}

private fun keyGreen(src: Bitmap, tolerance: Float, softness: Float): Bitmap {
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val w = out.width; val h = out.height
    val px = IntArray(w * h); out.getPixels(px, 0, w, 0, 0, w, h)
    for (i in px.indices) {
        val c = px[i]; val r = Pixel.red(c).toFloat(); val g = Pixel.green(c).toFloat(); val b = Pixel.blue(c).toFloat()
        val greenExcess = g - max(r, b)
        if (greenExcess > tolerance) {
            val remainingAlpha = chromaKeyAlpha(Pixel.alpha(c), greenExcess, tolerance, softness)
            val cleanedGreen = chromaDespillGreen(r.toInt(), g.toInt(), b.toInt(), Pixel.alpha(c), remainingAlpha)
            px[i] = Pixel.argb(remainingAlpha, r.toInt(), cleanedGreen, b.toInt())
        }
    }
    out.setPixels(px, 0, w, 0, 0, w, h); return out
}

@Composable
private fun EkdPage(game: String, onGame: (String) -> Unit, onModeChanged: (String) -> Unit, onStrengthChanged: (Float) -> Unit, onQualityChanged: (Float) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val profileKey = remember(game) { normalizeGameProfileKey(game) }
    var mode by remember { mutableStateOf("ORGI") }
    var quality by remember { mutableFloatStateOf(.5f) }
    var strength by remember { mutableFloatStateOf(.4f) }
    LaunchedEffect(profileKey) {
        mode = availableEkdMode(normalizeEkdMode(prefs.getString("ekd_${profileKey}_mode", "ORGI")), BuildConfig.DEV_BUILD)
        quality = normalizeEkdControl(prefs.getFloat("ekd_${profileKey}_quality", .5f), .5f)
        strength = normalizeEkdControl(prefs.getFloat("ekd_${profileKey}_strength", .4f), .4f)
        onModeChanged(mode)
        onStrengthChanged(strength)
        onQualityChanged(quality)
    }
    val descriptions = mapOf(
        "ORGI" to "Original bawaan EKD · tanpa penyesuaian tambahan.",
        "SUPER" to "Profil ketajaman dan detail lebih tinggi.",
        "VIVID" to "Profil warna lebih hidup dan kontras lebih kuat.",
        "COSTUM" to "Atur kualitas dan intensitas visual secara manual.",
        "SUPER EKD" to "Mode tertinggi · detail tajam, warna sedikit lebih hidup, karakter warna asli tetap dijaga. Sasaran HD/4K+ mengikuti resolusi sumber dan kemampuan perangkat."
    )
    CardSection("Nova EKD · Grafis per game") {
        var expanded by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (game.isBlank()) "Pilih game dahulu" else game)
        }
        DropdownMenu(expanded, { expanded = false }) {
            listOf("Mobile Legends", "PUBG MOBILE", "Free Fire", "Genshin Impact", "Game lain").forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = { onGame(it); expanded = false })
            }
        }
        var customGameName by remember { mutableStateOf("") }
        if (game == "Game lain") {
            OutlinedTextField(
                value = customGameName,
                onValueChange = { customGameName = it },
                label = { Text("Nama game") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Blue,
                    unfocusedBorderColor = Color.Gray,
                    focusedLabelColor = Blue,
                    unfocusedLabelColor = Color.LightGray
                )
            )
            Button(
                onClick = { if (customGameName.isNotBlank()) onGame(customGameName.trim()) },
                enabled = customGameName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Gunakan game ini") }
        }
        if (game.isNotBlank() && game != "Game lain") {
            Text("VARIAN GRAFIS", color = Blue, fontWeight = FontWeight.Bold)
            listOf("ORGI", "SUPER", "VIVID", "COSTUM", "SUPER EKD").forEach { option ->
                val selected = mode == option
                val locked = option == "SUPER EKD" && !BuildConfig.DEV_BUILD
                val chooseMode = {
                    if (!locked) {
                        mode = option
                        prefs.edit().putString("ekd_${profileKey}_mode", option).apply()
                        onModeChanged(option)
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF1B4770) else Color(0xFF0B1B2D)),
                    onClick = chooseMode
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected, { chooseMode() }, enabled = !locked)
                        Column(Modifier.weight(1f)) {
                            Text(option, color = if (locked) Color.LightGray else Color.White, fontWeight = FontWeight.Bold)
                            Text(descriptions[option] ?: "", color = Color.LightGray, fontSize = 11.sp)
                            if (locked) Text("TERKUNCI · KHUSUS DEV / PEMILIK", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        if (locked) Icon(Icons.Default.Lock, contentDescription = "Khusus developer", tint = Blue)
                    }
                }
            }
            if (mode == "COSTUM" || mode == "SUPER EKD") {
                Text("Kualitas " + (quality * 100).toInt() + "%", color = Color.White)
                Slider(quality, {
                    quality = it
                    prefs.edit().putFloat("ekd_${profileKey}_quality", it).apply()
                    onQualityChanged(it)
                })
                Text("Intensitas " + (strength * 100).toInt() + "%", color = Color.White)
                Slider(strength, {
                    strength = it
                    prefs.edit().putFloat("ekd_${profileKey}_strength", it).apply()
                    onStrengthChanged(it)
                })
            }
            Text("Profil tersimpan khusus untuk $game: $mode", color = Blue, fontSize = 12.sp)
        } else {
            Text("Pilih game untuk membuka varian grafis dan menyimpan profil khusus game tersebut.", color = Color.LightGray)
        }
        Text("Catatan: profil per game tersimpan di perangkat. Efek belum mengubah render game secara langsung; itu memerlukan integrasi grafis yang didukung game/GPU.", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun PresetPage(current: String, x: Float, y: Float, select: (String) -> Unit, setPosition: (Float, Float) -> Unit, save: () -> Unit) {
    CardSection("Preset posisi overlay") {
        listOf("Kiri atas", "Kanan atas", "Kiri bawah", "Kanan bawah", "Tengah").forEach { name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(current == name, { select(name) }); Text(name, color = Color.White)
            }
        }
        Text("Posisi horizontal: " + (x * 100).toInt() + "%", color = Color.White)
        Slider(x, { setPosition(it, y) }, valueRange = 0f..0.9f)
        Text("Posisi vertikal: " + (y * 100).toInt() + "%", color = Color.White)
        Slider(y, { setPosition(x, it) }, valueRange = 0f..0.9f)
        OutlinedButton(onClick = save, modifier = Modifier.fillMaxWidth()) { Text("Simpan posisi custom") }
        Text("Posisi custom disimpan sebagai persentase layar dan diterapkan saat overlay dimulai. Ukuran overlay tetap mengikuti pengaturan ukuran di tab Overlay.", color = Color.LightGray, fontSize = 12.sp)
    }
}

class NovaOverlayService : Service() {
    private var manager: WindowManager? = null
    private var overlay: AlphaImageView? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val rawUri = intent?.getStringExtra("uri")
        if (rawUri.isNullOrBlank()) {
            removeOverlay()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val uri = try { Uri.parse(rawUri) } catch (_: Exception) {
            removeOverlay()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        try {
            startOverlayForeground()
        } catch (_: Exception) {
            removeOverlay()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val decoded = try {
            decodeOverlayBitmap(this, uri)
        } catch (_: Exception) {
            null
        }
        if (decoded == null || decoded.isRecycled) {
            removeOverlay()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        // Public APK must never activate the developer-only profile, even via a crafted service intent.
        val selectedMode = availableEkdMode(intent.getStringExtra("ekdMode") ?: "ORGI", BuildConfig.DEV_BUILD)
        val bmp = try {
            sharpenForEkd(decoded, ekdSharpnessAmount(selectedMode, intent.getFloatExtra("ekdStrength", .4f), intent.getFloatExtra("ekdQuality", .5f)))
        } catch (_: Exception) {
            decoded
        }
        removeOverlay()
        manager = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = AlphaImageView(this, bmp)
        view.alpha = intent.getFloatExtra("alpha", 1f)
        view.colorFilter = ColorMatrixColorFilter(ColorMatrix(ekdComposeMatrix(selectedMode, intent.getFloatExtra("ekdStrength", .4f), intent.getFloatExtra("ekdQuality", .5f))))
        val requestedFactor = intent.getFloatExtra("scale", 1f)
        val factor = boundedOverlayScale(requestedFactor, bmp.width, bmp.height)
        val params = WindowManager.LayoutParams(
            (bmp.width * factor).toInt().coerceAtLeast(1),
            (bmp.height * factor).toInt().coerceAtLeast(1),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                (if (intent.getBooleanExtra("touchThrough", true)) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val metrics = resources.displayMetrics
            x = overlayPositionFromFraction(intent.getFloatExtra("posX", .05f), width, metrics.widthPixels)
            y = overlayPositionFromFraction(intent.getFloatExtra("posY", .12f), height, metrics.heightPixels)
        }
        if (!intent.getBooleanExtra("touchThrough", true)) view.setOnTouchListener(object : View.OnTouchListener {
            var downX = 0f; var downY = 0f; var originX = 0; var originY = 0
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                if (!view.alphaHit(e.x, e.y)) return false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; originX = params.x; originY = params.y; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val metrics = resources.displayMetrics
                        params.x = clampOverlayPosition(originX + (e.rawX - downX).toInt(), params.width, metrics.widthPixels)
                        params.y = clampOverlayPosition(originY + (e.rawY - downY).toInt(), params.height, metrics.heightPixels)
                        manager?.updateViewLayout(view, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val metrics = resources.displayMetrics
                        val maxX = (metrics.widthPixels - params.width).coerceAtLeast(1)
                        val maxY = (metrics.heightPixels - params.height).coerceAtLeast(1)
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putFloat("pos_x", (params.x.toFloat() / maxX).coerceIn(0f, 1f))
                            .putFloat("pos_y", (params.y.toFloat() / maxY).coerceIn(0f, 1f))
                            .putString("preset", "Custom tersimpan")
                            .apply()
                        return true
                    }
                }; return true
            }
        })
        overlay = view
        try { manager?.addView(view, params) } catch (_: Exception) { stopSelf() }
        return START_NOT_STICKY
    }
    private fun startOverlayForeground() {
        val channelId = "nova_overlay_active"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "NOVA OVERLAY aktif",
                NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("NOVA OVERLAY aktif")
            .setContentText("Overlay pilihanmu sedang berjalan.")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                1001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(1001, notification)
        }
    }

    private fun removeOverlay() { try { overlay?.let { manager?.removeView(it) } } catch (_: Exception) {}; overlay = null }
    override fun onDestroy() {
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}

private class AlphaImageView(context: Context, private val bmp: Bitmap) : ImageView(context) {
    init {
        setImageBitmap(bmp)
        contentDescription = "Gambar overlay NOVA"
        scaleType = ImageView.ScaleType.FIT_XY
    }
    fun alphaHit(x: Float, y: Float): Boolean {
        if (width <= 0 || height <= 0) return true
        val px = (x / width * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val py = (y / height * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        return Pixel.alpha(bmp.getPixel(px, py)) > 8
    }
}

