
package com.choralestudio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File

private val StudioBackground = Color(0xFF10131B)
private val Panel = Color(0xFF1C2230)
private val Accent = Color(0xFFB99AFF)
private val Muted = Color(0xFF9AA4B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    background = StudioBackground,
                    surface = Panel
                )
            ) {
                StudioHome()
            }
        }
    }
}

@Composable
fun StudioHome() {
    val context = LocalContext.current
    val recorder = remember { PcmWavRecorder() }

    var projectName by remember {
        mutableStateOf("My First Choir Project")
    }

    var recording by remember {
        mutableStateOf(false)
    }

    var studioStatus by remember {
        mutableStateOf("Studio ready")
    }

    var recordingFile by remember {
        mutableStateOf<File?>(null)
    }

    fun startRecording() {
        try {
            val folder = File(
                context.filesDir,
                "ChoraleStudio/Recordings"
            )
            folder.mkdirs()

            val file = File(
                folder,
                "Recording_${System.currentTimeMillis()}.wav"
            )

            recorder.startRecording(file)
            recordingFile = file
            recording = true
            studioStatus = "Recording in progress..."
        } catch (e: Exception) {
            studioStatus = "Could not start recording"
            Toast.makeText(
                context,
                e.message ?: "Recording error",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun stopRecording() {
        try {
            val file = recordingFile ?: return
            recorder.stopRecording(file)

            recording = false
            studioStatus = "Saved: ${file.name}"

            Toast.makeText(
                context,
                "Recording saved successfully",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            recording = false
            studioStatus = "Recording could not be saved"
            Toast.makeText(
                context,
                e.message ?: "Saving error",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startRecording()
            } else {
                studioStatus = "Microphone permission denied"
            }
        }

    val choirParts = listOf(
        "SOPRANO", "ALTO", "TENOR", "BASS"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "CHORALE STUDIO",
            color = Accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Your music.\nYour studio.",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 38.sp
        )

        Spacer(Modifier.height(22.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Panel
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "CURRENT PROJECT",
                    color = Muted,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    studioStatus,
                    color = Accent,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(14.dp))

                if (!recording) {
                    Button(
                        onClick = {
                            val granted =
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED

                            if (granted) {
                                startRecording()
                            } else {
                                permissionLauncher.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("●  START RECORDING")
                    }
                } else {
                    Button(
                        onClick = { stopRecording() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFB64255)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("■  STOP RECORDING")
                    }
                }
            }
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "CHOIR MIXER",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        choirParts.forEach { part ->
            TrackCard(part)
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(15.dp))

        Text(
            "STUDIO TOOLS",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolCard("♫", "Effects", Modifier.weight(1f))
            ToolCard("▤", "Projects", Modifier.weight(1f))
        }

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolCard("◉", "Export", Modifier.weight(1f))
            ToolCard("⚙", "Settings", Modifier.weight(1f))
        }

        Spacer(Modifier.height(30.dp))

        Text(
            "CHORALE STUDIO • VERSION 1.0",
            color = Muted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
fun TrackCard(part: String) {
    var volume by remember { mutableFloatStateOf(0.8f) }
    var muted by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Panel
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    part,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                TextButton(onClick = { muted = !muted }) {
                    Text(if (muted) "MUTED" else "MUTE")
                }
            }

            Slider(
                value = volume,
                onValueChange = { volume = it },
                enabled = !muted
            )

            Text(
                if (muted) "Track muted"
                else "Volume: ${(volume * 100).toInt()}%",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun ToolCard(
    symbol: String,
    name: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(95.dp),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(symbol, color = Accent, fontSize = 25.sp)
            Text(name, color = Color.White, fontSize = 13.sp)
        }
    }
}
