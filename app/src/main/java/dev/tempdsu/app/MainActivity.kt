package dev.tempdsu.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TempDsuApp() }
    }
}

private data class ImageInfo(
    val name: String,
    val sizeBytes: Long?,
    val sha256: String,
    val detectedFormat: String,
    val uri: Uri
)

private data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdk: String,
    val abi: String,
    val kernel: String,
    val dsuFeature: String
)

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun TempDsuApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val device = remember {
        DeviceInfo(
            model = Build.MODEL ?: "Unknown",
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdk = Build.VERSION.SDK_INT.toString(),
            abi = Build.SUPPORTED_ABIS?.joinToString() ?: "Unknown",
            kernel = System.getProperty("os.version") ?: "Unknown",
            dsuFeature = if (context.packageManager.hasSystemFeature("android.software.dynamic_system")) {
                "Feature advertised by system"
            } else {
                "Feature not advertised (does not prove DSU is impossible)"
            }
        )
    }
    var image by remember { mutableStateOf<ImageInfo?>(null) }
    var status by remember { mutableStateOf("No GSI image selected.") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // The selected provider may not support persistable permissions.
            }
            scope.launch {
                busy = true
                status = "Reading image metadata and calculating SHA-256…"
                val result = withContext(Dispatchers.IO) {
                    inspectImage(context.applicationContext, uri)
                }
                image = result
                status = if (result != null) {
                    "Inspection complete. Format detection is preliminary, not a bootability test."
                } else {
                    "Could not read this file. Try selecting it again."
                }
                busy = false
            }
        }
    }

    MaterialTheme {
        Scaffold(topBar = { TopAppBar(title = { Text("TempDSU") }) }) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("GSI Manager", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Inspect a system image and review basic device diagnostics.", style = MaterialTheme.typography.bodyLarge)

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TempDSU 0.2-dev", fontWeight = FontWeight.SemiBold)
                        Text("Read-only inspection. No installation, mounting, or boot operations are performed.")
                    }
                }

                Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (busy) "Inspecting…" else "Choose GSI image")
                }
                Text(status, style = MaterialTheme.typography.bodyMedium)

                image?.let { info ->
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Your GSI — file information", fontWeight = FontWeight.Bold)
                            InfoRow("File name", info.name)
                            InfoRow("File size", formatSize(info.sizeBytes))
                            InfoRow("Detected container / format", info.detectedFormat)
                            InfoRow("SHA-256", info.sha256)
                            Text(
                                "The app reads the selected file only. It does not yet unpack archives or inspect Android build properties inside a system image.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(onClick = {
                                val report = "TempDSU GSI report\nName: ${info.name}\nSize: ${formatSize(info.sizeBytes)}\nFormat: ${info.detectedFormat}\nSHA-256: ${info.sha256}"
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(share, "Share GSI report"))
                            }) { Text("Share GSI report") }
                        }
                    }
                }

                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Device diagnostics", fontWeight = FontWeight.Bold)
                        InfoRow("Manufacturer / model", "${device.manufacturer} ${device.model}")
                        InfoRow("Android version", device.androidVersion)
                        InfoRow("SDK level", device.sdk)
                        InfoRow("Supported ABI", device.abi)
                        InfoRow("Kernel release", device.kernel)
                        InfoRow("DSU feature", device.dsuFeature)
                        Text(
                            "These are informational checks. A missing advertised DSU feature is not a definitive compatibility verdict, and a listed feature does not guarantee that DSU installation is permitted.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Safety", fontWeight = FontWeight.Bold)
                        Text(
                            "A readable image and checksum do not prove GSI compatibility. TempDSU does not bypass bootloader locks or Verified Boot, and does not write boot, system, or vendor partitions."
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun inspectImage(context: android.content.Context, uri: Uri): ImageInfo? {
    return try {
        val resolver = context.contentResolver
        var name = "selected-image"
        var size: Long? = null
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        val digest = MessageDigest.getInstance("SHA-256")
        val header = ByteArray(2048)
        var headerCount = 0
        resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (headerCount < header.size) {
                    val copyCount = minOf(count, header.size - headerCount)
                    System.arraycopy(buffer, 0, header, headerCount, copyCount)
                    headerCount += copyCount
                }
                digest.update(buffer, 0, count)
            }
        } ?: return null
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        ImageInfo(name, size, hex, detectFormat(header, headerCount, name), uri)
    } catch (_: Exception) {
        null
    }
}

private fun detectFormat(bytes: ByteArray, count: Int, name: String): String {
    val lower = name.lowercase(Locale.ROOT)
    if (count >= 4 && bytes[0] == 0x3a.toByte() && bytes[1] == 0xff.toByte() &&
        bytes[2] == 0x26.toByte() && bytes[3] == 0xed.toByte()) return "Android sparse image (magic detected)"
    if (count > 1081 && bytes[1080] == 0x53.toByte() && bytes[1081] == 0xef.toByte()) {
        return "Possible ext filesystem image (superblock magic detected)"
    }
    if (count >= 6 && bytes.copyOfRange(0, 6).contentEquals(byteArrayOf(0xFD.toByte(), 0x37, 0x7A, 0x58, 0x5A, 0x00))) return "XZ archive"
    if (count >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) return "GZIP archive"
    if (count >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte()) return "ZIP archive"
    if (lower.endsWith(".img")) return "Raw image candidate (not fully validated)"
    if (lower.endsWith(".xz")) return "XZ file (extension only; signature not detected)"
    if (lower.endsWith(".gz")) return "GZIP file (extension only; signature not detected)"
    if (lower.endsWith(".zip")) return "ZIP file (extension only; signature not detected)"
    return "Unknown / unsupported signature"
}

private fun formatSize(bytes: Long?): String {
    if (bytes == null || bytes < 0) return "Unknown"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return String.format(Locale.US, "%.2f %s", value, units[unit])
}
