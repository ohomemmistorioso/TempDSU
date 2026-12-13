package dev.tempdsu.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Surface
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
    val uri: Uri
)

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun TempDsuApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var image by remember { mutableStateOf<ImageInfo?>(null) }
    var status by remember { mutableStateOf("No GSI image selected.") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some document providers do not grant persistable permissions.
            }
            scope.launch {
                busy = true
                status = "Inspecting image and calculating SHA-256…"
                val result = withContext(Dispatchers.IO) {
                    inspectImage(uri)
                }
                image = result
                status = if (result != null) {
                    "Inspection complete. This is not a compatibility or bootability test."
                } else {
                    "Could not read this file. Try selecting it again."
                }
                busy = false
            }
        }
    }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("TempDSU") })
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "GSI Manager",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Import and inspect system images without modifying your device.",
                    style = MaterialTheme.typography.bodyLarge
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Prototype 0.1-dev", fontWeight = FontWeight.SemiBold)
                        Text("Image inspection only — no installation, mounting, or boot operations.")
                    }
                }

                Button(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "Inspecting…" else "Choose GSI image")
                }

                Text(status, style = MaterialTheme.typography.bodyMedium)

                image?.let { info ->
                    Card {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Selected file", fontWeight = FontWeight.Bold)
                            InfoRow("Name", info.name)
                            InfoRow("Size", formatSize(info.sizeBytes))
                            InfoRow("SHA-256", info.sha256)
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "TempDSU image: ${info.name}\nSize: ${formatSize(info.sizeBytes)}\nSHA-256: ${info.sha256}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share image report"))
                                }
                            ) {
                                Text("Share inspection report")
                            }
                        }
                    }
                }

                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Important safety note", fontWeight = FontWeight.Bold)
                        Text(
                            "A successful file read and checksum do not prove that a GSI matches " +
                                "your device. TempDSU does not bypass bootloader locks, Verified Boot, " +
                                "or device security checks. Future boot integration will use supported Android APIs only."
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

private fun inspectImage(uri: Uri): ImageInfo? {
    return try {
        val resolver = TempDsuAppContextHolder.context?.contentResolver ?: return null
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
        resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        } ?: return null
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        ImageInfo(name, size, hex, uri)
    } catch (_: Exception) {
        null
    }
}

private object TempDsuAppContextHolder {
    var context: android.content.Context? = null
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
