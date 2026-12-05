package com.statushd.app

import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101D35)
private val Green = Color(0xFF16A879)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StatusHDApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusHDApp() {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var mediaType by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Pilih gambar atau video untuk bermula.") }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            mediaType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            status = "Fail asal dipilih. StatusHD tidak akan mengekod semula media ini."
        }
    }

    fun saveOriginal(uri: Uri, mime: String): Uri? {
        val isVideo = mime.startsWith("video/")
        val resolver = context.contentResolver
        val originalName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        val safeName = originalName?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        val extension = when {
            !safeName.isNullOrBlank() && safeName.contains('.') -> safeName.substringAfterLast('.')
            mime == "image/jpeg" -> "jpg"
            mime == "image/png" -> "png"
            mime == "image/webp" -> "webp"
            mime == "image/heic" -> "heic"
            mime == "video/mp4" -> "mp4"
            mime == "video/quicktime" -> "mov"
            else -> if (isVideo) "video" else "image"
        }
        val baseName = safeName?.substringBeforeLast('.', safeName) ?: "media"
        val outputName = "StatusHD_${System.currentTimeMillis()}_${baseName.take(40)}.$extension"
        val collection = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, outputName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, if (isVideo) "Movies/StatusHD" else "Pictures/StatusHD")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val output = resolver.insert(collection, values) ?: return null
        try {
            val inputStream = resolver.openInputStream(uri) ?: throw IllegalStateException("Fail asal tidak dapat dibaca")
            val outputStream = resolver.openOutputStream(output) ?: throw IllegalStateException("Fail destinasi tidak dapat dibuka")
            inputStream.use { input -> outputStream.use { out -> input.copyTo(out) } }
            val completed = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(output, completed, null, null)
            return output
        } catch (error: Exception) {
            resolver.delete(output, null, null)
            throw error
        }
    }

    fun share(uri: Uri, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Kongsi media asal"))
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Green, background = Navy, surface = Color(0xFF192943))) {
        Scaffold(containerColor = Navy) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).background(Green, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Column {
                        Text("StatusHD", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Samsung A55 Edition", color = Color(0xFFB8C8DD), fontSize = 12.sp)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1D3C54), Color(0xFF183047))), RoundedCornerShape(24.dp)).padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kekalkan fail asal anda", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Pilih, simpan salinan tanpa pengekodan semula, kemudian kongsi ke WhatsApp.", color = Color(0xFFD0DCE9), fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF63D6A5), modifier = Modifier.size(17.dp))
                            Text("Tiada pemampatan oleh StatusHD", color = Color(0xFF8BE0B8), fontSize = 12.sp)
                        }
                    }
                }
                Text("PILIH MEDIA", color = Color(0xFF9FB2CA), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Green), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.width(7.dp)); Text("Gambar")
                    }
                    Button(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF31516C)), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null)
                        Spacer(Modifier.width(7.dp)); Text("Video")
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF192943)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Status media", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(status, color = Color(0xFFB8C8DD), fontSize = 13.sp)
                        if (selectedUri != null) {
                            Text(if (mediaType.startsWith("video/")) "Jenis: Video" else "Jenis: Gambar", color = Color(0xFF8BE0B8), fontSize = 12.sp)
                            Button(onClick = {
                                try {
                                    val result = saveOriginal(selectedUri!!, mediaType)
                                    if (result != null) {
                                        status = "Salinan asal disimpan dalam folder StatusHD."
                                        Toast.makeText(context, "Media disimpan", Toast.LENGTH_SHORT).show()
                                    } else status = "Tidak berjaya menyimpan. Cuba pilih fail lain."
                                } catch (e: Exception) {
                                    status = "Ralat semasa menyimpan: ${e.localizedMessage ?: "Tidak diketahui"}"
                                }
                            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF31516C))) { Text("Simpan salinan asal") }
                            Button(onClick = { share(selectedUri!!, mediaType) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                                Icon(Icons.Default.Share, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Kongsi media asal")
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Nota: WhatsApp masih boleh memampatkan media selepas dimuat naik. Pilih pilihan HD dalam skrin Status WhatsApp jika tersedia.", color = Color(0xFF91A4BC), fontSize = 11.sp)
                Text("StatusHD 1.0.1 • Pemprosesan setempat", color = Color(0xFF6F849F), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
