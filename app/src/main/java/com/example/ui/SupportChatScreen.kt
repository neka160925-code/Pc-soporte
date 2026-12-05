package com.example.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ImageCompression
import com.example.data.MessageType
import com.example.data.PaymentInfo
import com.example.data.QuoteStatus
import com.example.data.ReceptionChecklist
import com.example.data.SenderRole
import com.example.data.ServiceCatalogItem
import com.example.data.ServiceOrder
import com.example.data.ServiceStatus
import com.example.data.UiState
import com.example.data.VideoMediaHelper
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberErrorContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportChatScreen(
    orderCode: String,
    order: ServiceOrder?,
    messagesState: UiState<List<ChatMessage>>,
    catalogState: UiState<List<ServiceCatalogItem>>,
    paymentInfo: PaymentInfo?,
    isTechSession: Boolean,
    isBusyAction: Boolean,
    onBackToTechPanel: () -> Unit,
    onBackToHome: () -> Unit,
    onSwitchCode: () -> Unit,
    onRequestSuggestedCode: suspend () -> String,
    onUpdateStatus: (ServiceOrder, ServiceStatus) -> Unit,
    onUpdateOrderDetails: (ServiceOrder, String, String, String, Double?, ReceptionChecklist, () -> Unit) -> Unit,
    onConvertInquiry: (ServiceOrder, String, String, String, Double, ReceptionChecklist, String, () -> Unit) -> Unit,
    onDeleteOrder: (ServiceOrder) -> Unit,
    onSendText: (ServiceOrder, String) -> Unit,
    onSendQuote: (ServiceOrder, String, Double, String, () -> Unit) -> Unit,
    onSendPaymentInfo: (ServiceOrder) -> Unit,
    onSendImage: (ServiceOrder, String, String) -> Unit,
    onSendVideo: (ServiceOrder, String, String) -> Unit,
    onStartVideoCall: (ServiceOrder, (String) -> Unit) -> Unit,
    onOpenVideoCallRoom: (ServiceOrder, String) -> Unit,
    onRespondToQuote: (ServiceOrder, String, QuoteStatus) -> Unit,
    onConfirmClientSignature: (ServiceOrder, String) -> Unit,
    onRequestCatalogService: (ServiceOrder, ServiceCatalogItem) -> Unit,
    onSaveCatalogService: (ServiceCatalogItem, () -> Unit) -> Unit,
    onDeleteCatalogService: (String) -> Unit,
    onNotifyError: (String) -> Unit
) {
    BackHandler {
        if (isTechSession) onBackToTechPanel() else onBackToHome()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var messageInput by remember { mutableStateOf("") }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showEditOrderDialog by remember { mutableStateOf(false) }
    var showConvertInquiryDialog by remember { mutableStateOf(false) }
    var suggestedFormalCode by remember { mutableStateOf("ORD-101") }
    var showDeleteOrderDialog by remember { mutableStateOf(false) }
    var showClientSignatureDialog by remember { mutableStateOf(false) }
    var showClientPaymentDialog by remember { mutableStateOf(false) }
    var showClientSummaryDialog by remember { mutableStateOf(false) }
    var shareOptionsMode by remember { mutableStateOf<ShareMode?>(null) }
    var pendingImageBase64 by remember { mutableStateOf<String?>(null) }
    var pendingImageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var pendingImageCaption by remember { mutableStateOf("") }
    var isProcessingImage by remember { mutableStateOf(false) }
    var expandedImageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraCaptureMode by rememberSaveable { mutableStateOf("PHOTO") }
    var pendingVideoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVideoBase64 by remember { mutableStateOf<String?>(null) }
    var pendingVideoSizeBytes by remember { mutableStateOf(0L) }
    var pendingVideoCaption by remember { mutableStateOf("") }
    var isProcessingVideo by remember { mutableStateOf(false) }

    fun handleSelectedImageUri(uri: Uri) {
        scope.launch {
            isProcessingImage = true
            val result = ImageCompression.compressUriToBase64(context, uri)
            isProcessingImage = false
            result.fold(
                onSuccess = { encoded ->
                    pendingImageBase64 = encoded
                    pendingImageBitmap = ImageCompression.decodeBase64ToImageBitmap(encoded)
                    pendingImageCaption = ""
                },
                onFailure = { err ->
                    onNotifyError(err.localizedMessage ?: "No se pudo procesar la foto.")
                }
            )
        }
    }

    fun handleCapturedCameraPhoto(cameraFilePath: String?, uriString: String?) {
        val file = cameraFilePath?.let { java.io.File(it) }
        if (file != null && file.exists() && file.length() > 0L) {
            scope.launch {
                isProcessingImage = true
                val result = ImageCompression.compressCameraFileToBase64(file)
                isProcessingImage = false
                result.fold(
                    onSuccess = { encoded ->
                        pendingImageBase64 = encoded
                        pendingImageBitmap = ImageCompression.decodeBase64ToImageBitmap(encoded)
                        pendingImageCaption = ""
                    },
                    onFailure = { err ->
                        onNotifyError(err.localizedMessage ?: "No se pudo procesar la foto de la cámara.")
                    }
                )
            }
        } else {
            uriString?.let { Uri.parse(it) }?.let { handleSelectedImageUri(it) }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleSelectedImageUri(uri) }
    )

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri -> if (uri != null) handleSelectedImageUri(uri) }
    )

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val capturedPath = pendingCameraPath
            val capturedUri = pendingCameraUriString
            val fileExists = capturedPath?.let { java.io.File(it).length() > 0L } == true
            if (success || fileExists) {
                handleCapturedCameraPhoto(capturedPath, capturedUri)
            } else {
                capturedPath?.let { java.io.File(it).delete() }
            }
            pendingCameraPath = null
            pendingCameraUriString = null
        }
    )

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = CaptureShortVideoContract(),
        onResult = { success ->
            val videoPath = pendingVideoPath
            pendingVideoPath = null
            val file = videoPath?.let { java.io.File(it) }
            val hasFile = file != null && file.exists() && file.length() > 0L
            if (file != null && (success || hasFile)) {
                scope.launch {
                    isProcessingVideo = true
                    val encodedResult = VideoMediaHelper.encodeVideoFileToBase64(file)
                    isProcessingVideo = false
                    encodedResult.fold(
                        onSuccess = { encoded ->
                            pendingVideoBase64 = encoded.base64
                            pendingVideoSizeBytes = encoded.sizeBytes
                            pendingVideoCaption = ""
                        },
                        onFailure = { err ->
                            onNotifyError(
                                err.localizedMessage
                                    ?: "El clip supera 750 KB. Graba un video más corto."
                            )
                        }
                    )
                }
            } else {
                file?.delete()
            }
        }
    )

    fun launchGalleryPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            try {
                fallbackGalleryLauncher.launch("image/*")
            } catch (_: Exception) {
                onNotifyError("No se encontró una aplicación de galería en este dispositivo.")
            }
        } catch (_: Exception) {
            try {
                fallbackGalleryLauncher.launch("image/*")
            } catch (_: Exception) {
                onNotifyError("No se pudo abrir el selector de galería.")
            }
        }
    }

    fun launchCameraCapture() {
        try {
            val file = ImageCompression.createTempCameraFile(context)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingCameraPath = file.absolutePath
            pendingCameraUriString = uri.toString()
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            onNotifyError("No se pudo abrir la cámara en este dispositivo.")
        }
    }

    fun launchVideoCapture() {
        try {
            val file = VideoMediaHelper.createTempVideoFile(context)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingVideoPath = file.absolutePath
            captureVideoLauncher.launch(uri)
        } catch (_: Exception) {
            onNotifyError("No se pudo abrir la cámara para grabar video.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                if (pendingCameraCaptureMode == "VIDEO") {
                    launchVideoCapture()
                } else {
                    launchCameraCapture()
                }
            } else {
                onNotifyError("Permiso de cámara denegado. Puedes adjuntar fotos desde la galería.")
            }
        }
    )

    var pendingVideoCallCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    val videoCallPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { results ->
            val camGranted = results[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            val action = pendingVideoCallCallback
            pendingVideoCallCallback = null
            if (camGranted && micGranted) {
                action?.invoke()
            } else {
                onNotifyError("Se requieren permisos de cámara y micrófono para entrar a la videollamada.")
            }
        }
    )

    fun runWithVideoCallPermissions(onGranted: () -> Unit) {
        val camGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (camGranted && micGranted) {
            onGranted()
        } else {
            pendingVideoCallCallback = onGranted
            videoCallPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
                )
            )
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(order?.hasClientSignature) {
        if (order?.hasClientSignature == true) {
            showClientSignatureDialog = false
        }
    }

    LaunchedEffect(messages.size, selectedTab, isTechSession, order != null) {
        if (selectedTab == 0 && messages.isNotEmpty()) {
            val hasPinnedHeader = isTechSession && order != null
            val targetIndex = if (hasPinnedHeader) messages.size else messages.lastIndex
            listState.animateScrollToItem(targetIndex)
        }
    }

    Scaffold(
        containerColor = CyberBackground,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isTechSession) onBackToTechPanel() else onBackToHome()
                        },
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isTechSession) "Volver al panel" else "Volver al inicio",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    val displayCode = order?.orderCode ?: orderCode
                    val isInquiryOrder = order?.isInquiry == true ||
                        displayCode.startsWith("CONS-", ignoreCase = true)
                    val codeAccent = if (isInquiryOrder) CyberAmber else CyberCyan
                    val codeContainer = if (isInquiryOrder) CyberAmberContainer else CyberCyanContainer
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = codeContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, codeAccent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = displayCode,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = codeAccent,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                        .testTag("chat_topbar_order_code")
                                )
                            }
                            Text(
                                text = if (isTechSession) {
                                    order?.clientName ?: ""
                                } else {
                                    "Soporte"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (order != null) {
                            Text(
                                text = order.deviceModel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (isTechSession && order != null && order.isInquiry) {
                        Surface(
                            onClick = {
                                scope.launch {
                                    suggestedFormalCode = onRequestSuggestedCode()
                                    showConvertInquiryDialog = true
                                }
                            },
                            color = CyberNeonGreen,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .testTag("top_bar_convert_inquiry_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AssignmentTurnedIn,
                                    contentDescription = "Convertir a Orden",
                                    tint = CyberBackground,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Convertir a Orden",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = CyberBackground,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (!isTechSession && order != null && paymentInfo?.hasCompleteBankDetails() == true) {
                        Surface(
                            onClick = { showClientPaymentDialog = true },
                            color = CyberCyanContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .testTag("top_bar_view_payment_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalance,
                                    contentDescription = "Ver Datos de Pago",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ver Datos de Pago",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = CyberCyan,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (order != null) {
                        IconButton(
                            onClick = {
                                runWithVideoCallPermissions {
                                    onStartVideoCall(order) { url ->
                                        onOpenVideoCallRoom(order, url)
                                    }
                                }
                            },
                            enabled = !isBusyAction,
                            modifier = Modifier.testTag("chat_topbar_videocall_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoCall,
                                contentDescription = "Videollamada de diagnóstico",
                                tint = CyberNeonGreen
                            )
                        }
                    }
                    if (order != null && !(isTechSession && order.isInquiry)) {
                        IconButton(
                            onClick = {
                                if (paymentInfo?.hasCompleteBankDetails() == true) {
                                    shareOptionsMode = ShareMode.TEXT_SUMMARY
                                } else {
                                    shareFullOrderSummary(
                                        context = context,
                                        order = order
                                    )
                                }
                            },
                            modifier = Modifier.testTag("chat_share_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Compartir Orden",
                                tint = CyberCyan
                            )
                        }
                    }
                    if (isTechSession && order != null) {
                        IconButton(
                            onClick = { showDeleteOrderDialog = true },
                            modifier = Modifier.testTag("chat_delete_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar orden",
                                tint = CyberError.copy(alpha = 0.85f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onSwitchCode,
                        modifier = Modifier.testTag("chat_switch_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = stringResource(R.string.change_code),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBackground)
            )
        },
        bottomBar = {
            if (selectedTab == 0) {
                Surface(
                    color = CyberSurface,
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    pendingCameraCaptureMode = "PHOTO"
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCameraCapture()
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                enabled = order != null && !isProcessingImage && !isProcessingVideo,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Tomar foto con cámara",
                                    tint = CyberCyan
                                )
                            }

                            Surface(
                                onClick = {
                                    pendingCameraCaptureMode = "VIDEO"
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchVideoCapture()
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                enabled = order != null && !isProcessingImage && !isProcessingVideo,
                                color = CyberCyanContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_video_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "Grabar clip corto de video",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Video ≤6s",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = CyberCyan,
                                        maxLines = 1
                                    )
                                }
                            }

                            IconButton(
                                onClick = { launchGalleryPicker() },
                                enabled = order != null && !isProcessingImage && !isProcessingVideo,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_gallery_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "Adjuntar foto de galería",
                                    tint = CyberCyan
                                )
                            }

                            if (isTechSession) {
                                IconButton(
                                    onClick = { showQuoteDialog = true },
                                    enabled = order != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_quote_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RequestQuote,
                                        contentDescription = "Enviar cotización destacada",
                                        tint = CyberNeonGreen
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = messageInput,
                                onValueChange = { messageInput = it.take(1000) },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.chat_input_placeholder),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val currentOrder = order
                                        if (currentOrder != null && messageInput.isNotBlank()) {
                                            onSendText(currentOrder, messageInput)
                                            messageInput = ""
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = CyberBorder,
                                    focusedContainerColor = CyberSurfaceElevated,
                                    unfocusedContainerColor = CyberSurfaceElevated
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Surface(
                                onClick = {
                                    val currentOrder = order ?: return@Surface
                                    if (messageInput.isNotBlank()) {
                                        onSendText(currentOrder, messageInput)
                                        messageInput = ""
                                    }
                                },
                                enabled = order != null && messageInput.isNotBlank(),
                                color = if (messageInput.isNotBlank()) CyberNeonGreen else CyberSurfaceElevated,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Enviar mensaje",
                                        tint = if (messageInput.isNotBlank()) CyberBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
        }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CyberSurface,
                contentColor = CyberCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = CyberNeonGreen
                    )
                },
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Chat en Vivo",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    selectedContentColor = CyberNeonGreen,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("chat_tab_messages")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "Catálogo de Servicios",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    selectedContentColor = CyberCyan,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("chat_tab_catalog")
                )
            }

            if (selectedTab == 1) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    ServiceCatalogPane(
                        catalogState = catalogState,
                        isTechnician = isTechSession,
                        isBusyAction = isBusyAction,
                        canRequestInChat = order != null,
                        onRequestService = { service ->
                            order?.let { currentOrder ->
                                onRequestCatalogService(currentOrder, service)
                                selectedTab = 0
                            }
                        },
                        onSaveService = onSaveCatalogService,
                        onDeleteService = onDeleteCatalogService
                    )
                }
            } else {
                if (order != null) {
                    if (isTechSession) {
                        LiveServiceStatusBar(
                            currentStatus = order.statusEnum,
                            isTechnician = true,
                            onStatusSelected = { newStatus -> onUpdateStatus(order, newStatus) }
                        )
                    } else {
                        ClientReadOnlyStatusStrip(
                            order = order,
                            onOpenOrderSummary = { showClientSummaryDialog = true },
                            onOpenSignatureModal = { showClientSignatureDialog = true }
                        )
                    }
                }

            if (isProcessingImage || isProcessingVideo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberCyanContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = CyberCyan,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isProcessingVideo) {
                            "Procesando clip de video (máx. 750 KB)..."
                        } else {
                            "Optimizando imagen..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberCyan
                    )
                }
            }

            when (messagesState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CyberCyan)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = messagesState.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                            if (isTechSession && order != null) {
                                item(key = "order_summary_pin") {
                                    OrderPinnedSummaryCard(
                                        order = order,
                                        paymentInfo = paymentInfo,
                                        isTechSession = true,
                                        isBusyAction = isBusyAction,
                                        onShareOrderClick = {
                                            if (paymentInfo?.hasCompleteBankDetails() == true) {
                                                shareOptionsMode = ShareMode.TEXT_SUMMARY
                                            } else {
                                                shareFullOrderSummary(context = context, order = order)
                                            }
                                        },
                                        onShareReceiptClick = {
                                            if (paymentInfo?.hasCompleteBankDetails() == true) {
                                                shareOptionsMode = ShareMode.VISUAL_RECEIPT
                                            } else {
                                                shareVisualOrderReceipt(context = context, order = order)
                                            }
                                        },
                                        onSendPaymentInfoClick = { onSendPaymentInfo(order) },
                                        onStartVideoCallClick = {
                                            runWithVideoCallPermissions {
                                                onStartVideoCall(order) { url ->
                                                    onOpenVideoCallRoom(order, url)
                                                }
                                            }
                                        },
                                        onClabeCopied = onNotifyError,
                                        onEditOrderClick = { showEditOrderDialog = true }
                                    )
                                }
                            } else if (messages.isEmpty()) {
                                item(key = "client_empty_chat_hint") {
                                    Box(
                                        modifier = Modifier
                                            .fillParentMaxWidth()
                                            .padding(vertical = 36.dp, horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            color = CyberSurface,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, CyberBorder)
                                        ) {
                                            Text(
                                                text = "Chat en vivo listo. Escribe aquí o adjunta una foto para hablar con tu técnico.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = messages,
                                key = { it.id }
                            ) { msg ->
                                val isMine = if (isTechSession) {
                                    msg.roleEnum == SenderRole.TECH
                                } else {
                                    msg.roleEnum == SenderRole.CLIENT
                                }

                                when (msg.messageType) {
                                    MessageType.QUOTE -> {
                                        QuoteHighlightCard(
                                            message = msg,
                                            canRespond = !isTechSession && msg.quoteStatusEnum == QuoteStatus.PENDIENTE,
                                            onApprove = {
                                                order?.let { onRespondToQuote(it, msg.id, QuoteStatus.APROBADA) }
                                            },
                                            onReject = {
                                                order?.let { onRespondToQuote(it, msg.id, QuoteStatus.RECHAZADA) }
                                            }
                                        )
                                    }

                                    MessageType.PAYMENT -> {
                                        PaymentTransferCard(
                                            bankName = msg.paymentBank ?: paymentInfo?.bankName.orEmpty(),
                                            beneficiaryName = msg.paymentBeneficiary ?: paymentInfo?.beneficiaryName.orEmpty(),
                                            clabe = msg.paymentClabe ?: paymentInfo?.clabe,
                                            cardNumber = msg.paymentCard ?: paymentInfo?.cardNumber,
                                            senderLabel = msg.senderName,
                                            timestampLabel = formatShortTime(msg.createdAt),
                                            onClabeCopied = onNotifyError,
                                            modifier = Modifier.testTag("payment_card_${msg.id}")
                                        )
                                    }

                                    MessageType.IMAGE -> {
                                        ImageChatBubble(
                                            message = msg,
                                            isMine = isMine,
                                            onImageClick = { bmp -> expandedImageBitmap = bmp }
                                        )
                                    }

                                    MessageType.VIDEO -> {
                                        VideoChatBubble(
                                            message = msg,
                                            isMine = isMine
                                        )
                                    }

                                    MessageType.VIDEO_CALL -> {
                                        VideoCallHighlightCard(
                                            message = msg,
                                            onJoinCall = { url ->
                                                order?.let { currentOrder ->
                                                    runWithVideoCallPermissions {
                                                        onOpenVideoCallRoom(currentOrder, url)
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    MessageType.TEXT -> {
                                        TextChatBubble(
                                            message = msg,
                                            isMine = isMine
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeShareMode = shareOptionsMode
    if (activeShareMode != null && order != null && paymentInfo != null) {
        ShareOrderOptionsDialog(
            order = order,
            paymentInfo = paymentInfo,
            initialMode = activeShareMode,
            onDismiss = { shareOptionsMode = null },
            onShareText = { includePay ->
                shareFullOrderSummary(
                    context = context,
                    order = order,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            },
            onShareVisualReceipt = { includePay ->
                shareVisualOrderReceipt(
                    context = context,
                    order = order,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            }
        )
    }

    if (showEditOrderDialog && order != null) {
        CreateOrderDialog(
            initialSuggestedCode = order.orderCode,
            isSubmitting = isBusyAction,
            existingOrder = order,
            onDismiss = { showEditOrderDialog = false },
            onConfirm = { clientName, deviceModel, issue, _, finalPrice, checklist ->
                onUpdateOrderDetails(order, clientName, deviceModel, issue, finalPrice, checklist) {
                    showEditOrderDialog = false
                }
            }
        )
    }

    if (showQuoteDialog && order != null) {
        SendQuoteDialog(
            isSending = isBusyAction,
            onDismiss = { showQuoteDialog = false },
            onSendQuote = { desc, amount, items ->
                onSendQuote(order, desc, amount, items) {
                    showQuoteDialog = false
                }
            }
        )
    }

    if (pendingImageBase64 != null && order != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isBusyAction) {
                    pendingImageBase64 = null
                    pendingImageBitmap = null
                }
            },
            containerColor = CyberSurface,
            title = { Text("Enviar Foto", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    pendingImageBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = "Vista previa de foto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    OutlinedTextField(
                        value = pendingImageCaption,
                        onValueChange = { pendingImageCaption = it.take(300) },
                        label = { Text("Comentario o detalle (opcional)") },
                        placeholder = { Text("Ej. Conector dañado en tarjeta madre") },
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
                    onClick = {
                        val b64 = pendingImageBase64 ?: return@Button
                        onSendImage(order, pendingImageCaption, b64)
                        pendingImageBase64 = null
                        pendingImageBitmap = null
                    },
                    enabled = !isBusyAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberNeonGreen,
                        contentColor = CyberBackground
                    ),
                    modifier = Modifier.testTag("confirm_send_image_button")
                ) {
                    Text("Enviar Foto", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingImageBase64 = null
                        pendingImageBitmap = null
                    }
                ) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (pendingVideoBase64 != null && order != null) {
        PendingVideoPreviewDialog(
            sizeBytes = pendingVideoSizeBytes,
            caption = pendingVideoCaption,
            onCaptionChange = { pendingVideoCaption = it },
            isSending = isBusyAction,
            onDismiss = {
                pendingVideoBase64 = null
                pendingVideoSizeBytes = 0L
            },
            onConfirmSend = {
                val b64 = pendingVideoBase64 ?: return@PendingVideoPreviewDialog
                onSendVideo(order, pendingVideoCaption, b64)
                pendingVideoBase64 = null
                pendingVideoSizeBytes = 0L
            }
        )
    }

    if (expandedImageBitmap != null) {
        Dialog(onDismissRequest = { expandedImageBitmap = null }) {
            Surface(
                color = CyberBackground,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Box(modifier = Modifier.padding(8.dp)) {
                    Image(
                        bitmap = expandedImageBitmap!!,
                        contentDescription = "Foto ampliada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    IconButton(
                        onClick = { expandedImageBitmap = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(CyberBackground.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar vista previa",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showClientSignatureDialog && !isTechSession && order != null && !order.hasClientSignature) {
        RemoteSignatureDialog(
            order = order,
            isSubmitting = isBusyAction,
            onDismiss = { showClientSignatureDialog = false },
            onConfirmSignature = { encoded ->
                onConfirmClientSignature(order, encoded)
            }
        )
    }

    if (showClientPaymentDialog && paymentInfo != null && paymentInfo.hasCompleteBankDetails()) {
        AlertDialog(
            onDismissRequest = { showClientPaymentDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            containerColor = CyberSurface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp),
            title = null,
            text = {
                PaymentTransferCard(
                    bankName = paymentInfo.bankName,
                    beneficiaryName = paymentInfo.beneficiaryName,
                    clabe = paymentInfo.clabe,
                    cardNumber = paymentInfo.cardNumber,
                    onClabeCopied = onNotifyError,
                    modifier = Modifier.testTag("client_payment_dialog_card")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showClientPaymentDialog = false },
                    modifier = Modifier.testTag("client_payment_dialog_close")
                ) {
                    Text("Cerrar", color = CyberCyan)
                }
            }
        )
    }

    if (showClientSummaryDialog && !isTechSession && order != null) {
        ClientOrderSummaryDialog(
            order = order,
            onShareOrder = {
                if (paymentInfo?.hasCompleteBankDetails() == true) {
                    shareOptionsMode = ShareMode.TEXT_SUMMARY
                } else {
                    shareFullOrderSummary(context = context, order = order)
                }
            },
            onShareReceipt = {
                if (paymentInfo?.hasCompleteBankDetails() == true) {
                    shareOptionsMode = ShareMode.VISUAL_RECEIPT
                } else {
                    shareVisualOrderReceipt(context = context, order = order)
                }
            },
            onDismiss = { showClientSummaryDialog = false }
        )
    }

    if (showConvertInquiryDialog && isTechSession && order != null && order.isInquiry) {
        ConvertInquiryToOrderDialog(
            inquiryOrder = order,
            suggestedFormalCode = suggestedFormalCode,
            isSubmitting = isBusyAction,
            onDismiss = { showConvertInquiryDialog = false },
            onConfirm = { clientName, deviceModel, issueDesc, finalPrice, checklist, formalOrderCode ->
                onConvertInquiry(
                    order,
                    clientName,
                    deviceModel,
                    issueDesc,
                    finalPrice,
                    checklist,
                    formalOrderCode
                ) {
                    showConvertInquiryDialog = false
                }
            }
        )
    }

    if (showDeleteOrderDialog && isTechSession && order != null) {
        DeleteOrderConfirmationDialog(
            order = order,
            isDeleting = isBusyAction,
            onDismiss = { showDeleteOrderDialog = false },
            onConfirmDelete = {
                showDeleteOrderDialog = false
                onDeleteOrder(order)
            }
        )
    }
}

@Composable
private fun ClientReadOnlyStatusStrip(
    order: ServiceOrder,
    onOpenOrderSummary: () -> Unit,
    onOpenSignatureModal: () -> Unit
) {
    Surface(
        color = CyberSurface,
        border = BorderStroke(1.dp, CyberBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = CyberNeonGreen,
                        shape = CircleShape,
                        modifier = Modifier.size(8.dp)
                    ) {}
                    ServiceStatusBadge(
                        status = order.statusEnum,
                        modifier = Modifier.testTag("client_readonly_status_badge")
                    )
                    if (order.isInquiry) {
                        Surface(
                            color = CyberAmberContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("client_inquiry_badge")
                        ) {
                            Text(
                                text = "CONSULTA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (order.finalPrice != null) {
                        Text(
                            text = formatMxnPrice(order.finalPrice),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = CyberNeonGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onOpenOrderSummary,
                    modifier = Modifier.testTag("client_open_summary_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Ver resumen de la orden",
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!order.isInquiry && !order.hasClientSignature) {
                Button(
                    onClick = onOpenSignatureModal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyanContainer,
                        contentColor = CyberCyan
                    ),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_client_signature_dialog_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "✍️ Firmar Orden de Conformidad",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (order.hasClientSignature) {
                Surface(
                    onClick = onOpenOrderSummary,
                    color = CyberGreenContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_signed_stamp_chip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = CyberNeonGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✅ Orden Firmada · ${formatSignedDateTime(order.signedAt ?: order.updatedAt ?: order.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CyberNeonGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Ver ficha",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onOpenOrderSummary,
                    color = CyberAmberContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_inquiry_pending_conversion_chip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Consulta previa · Sin orden formal asignada",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = CyberAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ver ficha",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderPinnedSummaryCard(
    order: ServiceOrder,
    paymentInfo: PaymentInfo?,
    isTechSession: Boolean,
    isBusyAction: Boolean,
    onShareOrderClick: () -> Unit,
    onShareReceiptClick: () -> Unit,
    onSendPaymentInfoClick: () -> Unit,
    onStartVideoCallClick: () -> Unit,
    onClabeCopied: (String) -> Unit,
    onEditOrderClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = CyberSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CyberBorderGlow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Computer,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = order.deviceModel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (order.finalPrice != null) {
                        Surface(
                            color = CyberGreenContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Precio Final: ${formatMxnPrice(order.finalPrice)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberNeonGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (isTechSession) {
                        Text(
                            text = if (order.clientUid != null) "Cliente conectado" else "Sin vincular",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (order.clientUid != null) CyberNeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!order.issueDescription.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Servicio / notas: ${order.issueDescription}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                ReceptionReceiptBlock(order = order)

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isTechSession) {
                        OutlinedButton(
                            onClick = onEditOrderClick,
                            border = BorderStroke(1.dp, CyberBorder),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("chat_edit_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar orden",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = onShareReceiptClick,
                        border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .testTag("chat_pin_share_receipt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = "Recibo visual",
                            tint = CyberNeonGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Recibo", style = MaterialTheme.typography.labelMedium, color = CyberNeonGreen, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onShareOrderClick,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .testTag("chat_pin_share_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartir Orden",
                            tint = CyberCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Compartir", style = MaterialTheme.typography.labelMedium, color = CyberCyan, maxLines = 1)
                    }
                }

                if (isTechSession) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSendPaymentInfoClick,
                        enabled = !isBusyAction,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_send_payment_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enviar Datos de Pago",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = CyberCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onStartVideoCallClick,
                        enabled = !isBusyAction,
                        border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_start_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoCall,
                            contentDescription = null,
                            tint = CyberNeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Iniciar Videollamada",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CyberNeonGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextChatBubble(
    message: ChatMessage,
    isMine: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isMine) CyberCyanContainer else CyberSurface,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isMine) CyberCyan.copy(alpha = 0.45f) else CyberBorder
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.roleEnum == SenderRole.TECH) CyberNeonGreen else CyberCyan
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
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
private fun ImageChatBubble(
    message: ChatMessage,
    isMine: Boolean,
    onImageClick: (ImageBitmap) -> Unit
) {
    val bitmap = remember(message.id, message.imageData) {
        message.imageData?.let { ImageCompression.decodeBase64ToImageBitmap(it) }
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
                color = if (isMine) CyberCyan.copy(alpha = 0.45f) else CyberBorder
            ),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.roleEnum == SenderRole.TECH) CyberNeonGreen else CyberCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = message.text,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onImageClick(bitmap) }
                    )
                } else {
                    Surface(
                        color = CyberSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Imagen no disponible", style = MaterialTheme.typography.bodySmall)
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
private fun QuoteHighlightCard(
    message: ChatMessage,
    canRespond: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val currency = remember { NumberFormat.getCurrencyInstance(Locale("es", "MX")) }
    val amountText = currency.format(message.quoteAmount ?: 0.0)
    val quoteStatus = message.quoteStatusEnum

    val statusColor = when (quoteStatus) {
        QuoteStatus.APROBADA -> CyberNeonGreen
        QuoteStatus.RECHAZADA -> CyberError
        QuoteStatus.PENDIENTE -> CyberCyan
    }
    val statusContainer = when (quoteStatus) {
        QuoteStatus.APROBADA -> CyberGreenContainer
        QuoteStatus.RECHAZADA -> CyberErrorContainer
        QuoteStatus.PENDIENTE -> CyberCyanContainer
    }

    Surface(
        color = CyberSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, CyberNeonGreen.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quote_card_${message.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.RequestQuote,
                        contentDescription = null,
                        tint = CyberNeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "COTIZACIÓN DESTACADA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberNeonGreen
                    )
                }

                Surface(
                    color = statusContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = quoteStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = amountText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = CyberNeonGreen
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message.text,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!message.quoteItems.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message.quoteItems,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (canRespond) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, CyberError.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quote_reject_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = CyberError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rechazar", color = CyberError)
                    }

                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberNeonGreen,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quote_approve_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aprobar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
