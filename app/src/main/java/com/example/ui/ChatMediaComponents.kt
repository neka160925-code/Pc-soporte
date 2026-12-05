package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.VideoView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ChatMessage
import com.example.data.SenderRole
import com.example.data.VideoMediaHelper
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import java.io.File

class CaptureShortVideoContract : ActivityResultContracts.CaptureVideo() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return super.createIntent(context, input).apply {
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, VideoMediaHelper.MAX_DURATION_SECONDS)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
        }
    }
}

@Composable
fun VideoChatBubble(
    message: ChatMessage,
    isMine: Boolean
) {
    val context = LocalContext.current
    var cachedVideoFile by remember(message.id, message.videoBase64) { mutableStateOf<File?>(null) }
    var isDecoding by remember(message.id, message.videoBase64) { mutableStateOf(false) }
    var isPlaying by remember(message.id) { mutableStateOf(false) }
    var isCompleted by remember(message.id) { mutableStateOf(false) }
    var hasPlaybackError by remember(message.id) { mutableStateOf(false) }
    var videoViewRef by remember(message.id) { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(message.id, message.videoBase64) {
        val raw = message.videoBase64
        if (raw.isNullOrBlank()) {
            cachedVideoFile = null
            isDecoding = false
            return@LaunchedEffect
        }
        isDecoding = true
        cachedVideoFile = VideoMediaHelper.ensureVideoCacheFile(
            context = context,
            messageId = message.id.ifBlank { raw.hashCode().toString() },
            base64 = raw
        )
        isDecoding = false
    }

    DisposableEffect(message.id) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isMine) CyberCyanContainer else CyberSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isMine) CyberCyan.copy(alpha = 0.55f) else CyberBorder
            ),
            modifier = Modifier
                .widthIn(max = 290.dp)
                .testTag("video_bubble_${message.id}")
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.roleEnum == SenderRole.TECH) CyberNeonGreen else CyberCyan
                    )
                    Surface(
                        color = CyberSurfaceElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "CLIP ≤6s",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val file = cachedVideoFile
                if (isDecoding) {
                    Surface(
                        color = CyberSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(28.dp))
                        }
                    }
                } else if (file != null && file.exists() && !hasPlaybackError) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(205.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyberBackground)
                            .clickable {
                                val vv = videoViewRef ?: return@clickable
                                if (isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    if (isCompleted) {
                                        vv.seekTo(0)
                                        isCompleted = false
                                    }
                                    vv.start()
                                    isPlaying = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.fromFile(file))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        try {
                                            seekTo(1)
                                        } catch (_: Exception) {
                                        }
                                    }
                                    setOnCompletionListener {
                                        isPlaying = false
                                        isCompleted = true
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isPlaying = false
                                        hasPlaybackError = true
                                        true
                                    }
                                    videoViewRef = this
                                }
                            },
                            update = { vv ->
                                videoViewRef = vv
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (!isPlaying) {
                            Surface(
                                color = CyberBackground.copy(alpha = 0.78f),
                                shape = CircleShape,
                                border = BorderStroke(1.5.dp, CyberNeonGreen),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isCompleted) Icons.Filled.Replay else Icons.Filled.PlayArrow,
                                        contentDescription = if (isCompleted) "Repetir clip" else "Reproducir clip",
                                        tint = CyberNeonGreen,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = CyberBackground.copy(alpha = 0.65f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = "Pausar clip",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = CyberSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Clip de video no disponible",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatShortTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun VideoCallHighlightCard(
    message: ChatMessage,
    onJoinCall: (String) -> Unit
) {
    val roomUrl = message.videoCallUrl?.takeIf { it.isNotBlank() } ?: "https://jit.si/${message.orderId}"

    Surface(
        color = CyberSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, CyberCyan.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_call_card_${message.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = CyberCyanContainer,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoCall,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "DIAGNÓSTICO EN VIVO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberCyan
                        )
                        Text(
                            text = "Iniciada por ${message.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = formatShortTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = CyberSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = message.text.ifBlank { "Sala privada de diagnóstico en vivo" },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = roomUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberNeonGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = { onJoinCall(roomUrl) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("join_video_call_${message.id}")
            ) {
                Text(
                    text = "📹 Unirse a Videollamada en Vivo",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PendingVideoPreviewDialog(
    sizeBytes: Long,
    caption: String,
    onCaptionChange: (String) -> Unit,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onConfirmSend: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        containerColor = CyberSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = CyberCyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enviar Clip de Video", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = CyberGreenContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Clip MP4 listo (≤ 6 seg)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CyberNeonGreen
                        )
                        Text(
                            text = "${VideoMediaHelper.formatSizeKb(sizeBytes)} / 750 KB",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberCyan
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { onCaptionChange(it.take(300)) },
                    label = { Text("Descripción de la falla (opcional)") },
                    placeholder = { Text("Ej. Parpadeo al encender o ruido en ventilador") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CyberBorder,
                        focusedContainerColor = CyberSurfaceElevated,
                        unfocusedContainerColor = CyberSurfaceElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSend,
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground
                ),
                modifier = Modifier.testTag("confirm_send_video_button")
            ) {
                Text("Enviar Video", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSending) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
