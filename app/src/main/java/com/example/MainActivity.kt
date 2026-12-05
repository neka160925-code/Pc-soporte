package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.AccessPreferences
import com.example.data.GitHubReleaseChecker
import com.example.data.GitHubReleaseInfo
import com.example.data.TechSupportRepository
import com.example.ui.AuthScreen
import com.example.ui.PortalRoute
import com.example.ui.RoleAccessScreen
import com.example.ui.SupportChatScreen
import com.example.ui.TechSupportViewModel
import com.example.ui.TechnicianDashboardScreen
import com.example.ui.UpdateAvailableDialog
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.TechSoporteTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        enableEdgeToEdge()
        setContent {
            TechSoporteTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val accessPreferences = remember(context) { AccessPreferences(context) }
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var availableRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        }
    }

    LaunchedEffect(Unit) {
        val acknowledgedTag = accessPreferences.acknowledgedReleaseTag.firstOrNull()
        availableRelease = GitHubReleaseChecker.checkForUpdate(
            context = context,
            lastAcknowledgedTag = acknowledgedTag
        )
    }

    val user = currentUser
    if (!autoSignInChecked && user == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CyberCyan)
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = { autoSignInChecked = true })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedPortal(
                currentUserId = uid,
                currentUserEmail = user.email,
                currentUserName = user.displayName ?: user.email?.substringBefore("@") ?: "Usuario",
                credentialManager = credentialManager
            )
        }
    }

    availableRelease?.let { release ->
        UpdateAvailableDialog(
            release = release,
            onUpdateNow = {
                availableRelease = null
                scope.launch {
                    accessPreferences.saveAcknowledgedReleaseTag(release.tagName)
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))
                context.startActivity(intent)
            },
            onDismiss = { availableRelease = null }
        )
    }
}

@Composable
private fun AuthenticatedPortal(
    currentUserId: String,
    currentUserEmail: String?,
    currentUserName: String,
    credentialManager: CredentialManager
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: TechSupportViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TechSupportViewModel(
                    repository = TechSupportRepository(db),
                    accessPreferences = AccessPreferences(app),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserName = currentUserName
                )
            }
        }
    )

    val route by viewModel.route.collectAsStateWithLifecycle()
    val accessError by viewModel.accessError.collectAsStateWithLifecycle()
    val isVerifyingAccess by viewModel.isVerifyingAccess.collectAsStateWithLifecycle()
    val isBusyAction by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val newlyCreatedOrder by viewModel.newlyCreatedOrder.collectAsStateWithLifecycle()
    val activeOrder by viewModel.activeOrder.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val performSignOut: () -> Unit = {
        signOut(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeFirebaseSignOut = { viewModel.clearSavedAccessBeforeSignOut() }
        )
    }

    Scaffold(
        containerColor = CyberBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            )
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            when (val currentRoute = route) {
                is PortalRoute.LoadingPrefs -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CyberCyan)
                    }
                }

                is PortalRoute.RoleAccess -> {
                    RoleAccessScreen(
                        userDisplayName = currentUserName,
                        isVerifying = isVerifyingAccess,
                        errorMessage = accessError,
                        onClearError = viewModel::clearAccessError,
                        onSubmitCode = viewModel::submitAccessCode,
                        onSignOutClick = performSignOut
                    )
                }

                is PortalRoute.TechnicianPanel -> {
                    TechnicianDashboardScreen(
                        ordersState = ordersState,
                        catalogState = catalogState,
                        selectedFilter = statusFilter,
                        isCreatingOrder = isBusyAction,
                        newlyCreatedOrder = newlyCreatedOrder,
                        onSelectFilter = viewModel::setStatusFilter,
                        onOpenOrderChat = viewModel::openOrderFromTechPanel,
                        onRequestSuggestedCode = { viewModel.suggestNextOrderCode() },
                        onCreateOrder = { clientName, deviceModel, issue, preferredCode, finalPrice, checklist, onDone ->
                            viewModel.createNewOrder(
                                clientName = clientName,
                                deviceModel = deviceModel,
                                issueDescription = issue,
                                preferredCode = preferredCode,
                                finalPrice = finalPrice,
                                receptionChecklist = checklist,
                                onCreated = { onDone() }
                            )
                        },
                        onUpdateOrder = { order, clientName, deviceModel, issue, finalPrice, checklist, onDone ->
                            viewModel.updateOrderDetails(
                                order = order,
                                clientName = clientName,
                                deviceModel = deviceModel,
                                issueDescription = issue,
                                finalPrice = finalPrice,
                                receptionChecklist = checklist,
                                onUpdated = onDone
                            )
                        },
                        onSaveCatalogService = viewModel::saveCatalogService,
                        onDeleteCatalogService = viewModel::deleteCatalogService,
                        onDismissCreatedOrder = viewModel::dismissNewlyCreatedOrder,
                        onSwitchCodeClick = viewModel::switchRoleOrCode,
                        onSignOutClick = performSignOut
                    )
                }

                is PortalRoute.SupportChat -> {
                    SupportChatScreen(
                        orderCode = currentRoute.orderCode,
                        order = activeOrder,
                        messagesState = chatMessagesState,
                        catalogState = catalogState,
                        isTechSession = currentRoute.isTechSession,
                        isBusyAction = isBusyAction,
                        onBackToTechPanel = viewModel::backToTechnicianPanel,
                        onSwitchCode = viewModel::switchRoleOrCode,
                        onUpdateStatus = viewModel::updateServiceStatus,
                        onUpdateOrderDetails = viewModel::updateOrderDetails,
                        onSendText = { order, text ->
                            viewModel.sendTextMessage(order, currentRoute.isTechSession, text)
                        },
                        onSendQuote = { order, desc, amount, items, onDone ->
                            viewModel.sendQuoteMessage(order, desc, amount, items, onDone)
                        },
                        onSendImage = { order, caption, b64 ->
                            viewModel.sendImageMessage(order, currentRoute.isTechSession, caption, b64)
                        },
                        onRespondToQuote = viewModel::respondToQuote,
                        onRequestCatalogService = { order, service ->
                            viewModel.requestCatalogServiceInChat(order, currentRoute.isTechSession, service)
                        },
                        onSaveCatalogService = viewModel::saveCatalogService,
                        onDeleteCatalogService = viewModel::deleteCatalogService,
                        onNotifyError = viewModel::emitNotice
                    )
                }
            }
        }
    }
}
