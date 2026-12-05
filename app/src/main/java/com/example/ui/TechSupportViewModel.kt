package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessPreferences
import com.example.data.ChatMessage
import com.example.data.PaymentInfo
import com.example.data.QuoteStatus
import com.example.data.ReceptionChecklist
import com.example.data.SavedClientChat
import com.example.data.SenderRole
import com.example.data.ServiceCatalogItem
import com.example.data.ServiceOrder
import com.example.data.ServiceStatus
import com.example.data.TECH_MASTER_CODE
import com.example.data.TechSupportRepository
import com.example.data.UiState
import com.example.data.toSavedClientChat
import com.example.notifications.RealtimeNotificationMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PortalRoute {
    data object LoadingPrefs : PortalRoute
    data object RoleAccess : PortalRoute
    data object TechnicianPanel : PortalRoute
    data class SupportChat(val orderId: String, val isTechSession: Boolean) : PortalRoute
    data class VideoCall(
        val orderId: String,
        val orderCode: String,
        val roomUrl: String,
        val isTechSession: Boolean
    ) : PortalRoute
}

private data class ChatTarget(
    val orderId: String,
    val isTechSession: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class TechSupportViewModel(
    private val repository: TechSupportRepository,
    private val accessPreferences: AccessPreferences,
    private val currentUserId: String,
    private val currentUserEmail: String?,
    private val currentUserName: String
) : ViewModel() {

    private val _route = MutableStateFlow<PortalRoute>(PortalRoute.LoadingPrefs)
    val route: StateFlow<PortalRoute> = _route.asStateFlow()

    private val _accessError = MutableStateFlow<String?>(null)
    val accessError: StateFlow<String?> = _accessError.asStateFlow()

    private val _isVerifyingAccess = MutableStateFlow(false)
    val isVerifyingAccess: StateFlow<Boolean> = _isVerifyingAccess.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages = _uiMessages.asSharedFlow()

    private val _statusFilter = MutableStateFlow<ServiceStatus?>(null)
    val statusFilter: StateFlow<ServiceStatus?> = _statusFilter.asStateFlow()

    private val _newlyCreatedOrder = MutableStateFlow<ServiceOrder?>(null)
    val newlyCreatedOrder: StateFlow<ServiceOrder?> = _newlyCreatedOrder.asStateFlow()

    private val isTechModeEnabled = MutableStateFlow(false)
    private val activeChatTarget = MutableStateFlow<ChatTarget?>(null)
    private var lastSyncedClientUidForOrder: String? = null
    @Volatile
    private var hasHandledNotificationNavigation = false

    val ordersState: StateFlow<UiState<List<ServiceOrder>>> = isTechModeEnabled
        .flatMapLatest { enabled ->
            if (!enabled) {
                flowOf<UiState<List<ServiceOrder>>>(UiState.Loading)
            } else {
                repository.observeTechnicianOrders(currentUserId, currentUserEmail)
                    .map<List<ServiceOrder>, UiState<List<ServiceOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing technician orders", rootError)
                        emit(UiState.Error(rootError.message ?: "No se pudieron cargar las órdenes."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeOrder: StateFlow<ServiceOrder?> = activeChatTarget
        .flatMapLatest { target ->
            if (target == null) {
                flowOf(null)
            } else {
                repository.observeOrder(target.orderId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing active order", firestoreError ?: error)
                        emit(null)
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val chatMessagesState: StateFlow<UiState<List<ChatMessage>>> = activeChatTarget
        .flatMapLatest { target ->
            if (target == null) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Loading)
            } else {
                repository.observeMessages(
                    orderId = target.orderId,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    isTechRole = target.isTechSession
                )
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing chat messages", rootError)
                        emit(UiState.Error(rootError.message ?: "No se pudieron sincronizar los mensajes."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val catalogState: StateFlow<UiState<List<ServiceCatalogItem>>> = combine(
        isTechModeEnabled,
        activeChatTarget
    ) { techPanelActive, chatTarget ->
        techPanelActive || (chatTarget?.isTechSession == true)
    }.flatMapLatest { isTech ->
        repository.observeServiceCatalog(
            currentUserId = currentUserId,
            includeInactive = isTech
        )
            .map<List<ServiceCatalogItem>, UiState<List<ServiceCatalogItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing service catalog", rootError)
                emit(UiState.Error(rootError.message ?: "No se pudo cargar el catálogo de servicios."))
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val paymentInfo: StateFlow<PaymentInfo?> = repository.observePaymentInfo(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing payment info", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private var previousRemoteDocIds: Set<String> = emptySet()

    private val remoteClientOrdersFlow = repository.observeClientSavedOrders(currentUserId)
        .onEach { orders ->
            val currentIds = orders.map { it.documentId }.toSet()
            val removedIds = previousRemoteDocIds - currentIds
            previousRemoteDocIds = currentIds
            for (removedId in removedIds) {
                accessPreferences.removeSavedClientChat(removedId)
            }
            if (orders.isNotEmpty()) {
                accessPreferences.mergeRemoteClientChats(orders.map { it.toSavedClientChat() })
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing client saved orders", firestoreError ?: error)
            emit(emptyList())
        }
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            replay = 1
        )

    val clientSavedChats: StateFlow<List<SavedClientChat>> = combine(
        accessPreferences.savedClientChats,
        remoteClientOrdersFlow
    ) { localChats, remoteOrders ->
        val merged = localChats.associateBy { it.documentId }.toMutableMap()
        for (order in remoteOrders) {
            merged[order.documentId] = order.toSavedClientChat()
        }
        merged.values.sortedByDescending { it.updatedAtMillis }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    init {
        restoreSavedAccessCode()
        observeActiveOrderSync()
        observeActiveChatForNotifications()
    }

    private fun observeActiveChatForNotifications() {
        viewModelScope.launch {
            activeChatTarget.collect { target ->
                RealtimeNotificationMonitor.setActiveChatOrder(target?.orderId)
            }
        }
    }

    override fun onCleared() {
        RealtimeNotificationMonitor.setActiveChatOrder(null)
        super.onCleared()
    }

    private fun restoreSavedAccessCode() {
        viewModelScope.launch {
            val savedCode = accessPreferences.savedAccessCode.firstOrNull()
            if (hasHandledNotificationNavigation) return@launch
            if (savedCode.isNullOrBlank()) {
                _route.value = PortalRoute.RoleAccess
            } else {
                authenticateCode(savedCode, persistOnSuccess = false)
            }
        }
    }

    private fun observeActiveOrderSync() {
        viewModelScope.launch {
            var lastLoadedDocId: String? = null
            activeOrder
                .distinctUntilChanged { old, new ->
                    old?.documentId == new?.documentId &&
                        old?.orderCode == new?.orderCode &&
                        old?.isInquiry == new?.isInquiry &&
                        old?.clientUid == new?.clientUid &&
                        old?.unreadByTech == new?.unreadByTech &&
                        old?.unreadByClient == new?.unreadByClient &&
                        old?.lastMessage == new?.lastMessage &&
                        old?.serviceStatus == new?.serviceStatus
                }
                .collect { order ->
                    val target = activeChatTarget.value
                    if (target == null) {
                        lastLoadedDocId = null
                        return@collect
                    }
                    if (order == null) {
                        if (lastLoadedDocId == target.orderId) {
                            lastLoadedDocId = null
                            if (target.isTechSession) {
                                backToTechnicianPanel()
                            } else {
                                accessPreferences.removeSavedClientChat(target.orderId)
                                accessPreferences.clearAccessCode()
                                exitClientChatToHome()
                            }
                            _uiMessages.tryEmit("Esta orden fue eliminada.")
                        }
                        return@collect
                    }
                    lastLoadedDocId = order.documentId
                    if (!target.isTechSession) {
                        accessPreferences.upsertSavedClientChat(order.toSavedClientChat())
                    }
                    if (target.isTechSession && !order.clientUid.isNullOrBlank()) {
                        val syncKey = "${order.documentId}:${order.clientUid}"
                        if (lastSyncedClientUidForOrder != syncKey) {
                            lastSyncedClientUidForOrder = syncKey
                            repository.syncMissingClientUidOnMessages(order)
                        }
                    }
                    val unreadCount = if (target.isTechSession) order.unreadByTech else order.unreadByClient
                    if (unreadCount > 0L) {
                        repository.markOrderAsRead(order.documentId, target.isTechSession)
                    }
                }
        }
    }

    fun clearAccessError() {
        _accessError.value = null
    }

    fun submitAccessCode(rawCode: String) {
        val trimmed = rawCode.trim()
        if (trimmed.isEmpty()) {
            _accessError.value = "Ingresa un código de acceso válido."
            return
        }
        val normalized = if (trimmed.equals(TECH_MASTER_CODE, ignoreCase = true)) {
            TECH_MASTER_CODE
        } else {
            trimmed.uppercase()
        }
        viewModelScope.launch {
            authenticateCode(normalized, persistOnSuccess = true)
        }
    }

    fun startInquiryChat(clientName: String, inquiryDetails: String) {
        viewModelScope.launch {
            _isVerifyingAccess.value = true
            _accessError.value = null
            val result = repository.createInquiryOrder(
                clientName = clientName,
                inquiryDetails = inquiryDetails
            )
            _isVerifyingAccess.value = false
            result.fold(
                onSuccess = { inquiryOrder ->
                    accessPreferences.saveAccessCode(inquiryOrder.documentId)
                    accessPreferences.upsertSavedClientChat(inquiryOrder.toSavedClientChat())
                    isTechModeEnabled.value = false
                    activeChatTarget.value = ChatTarget(inquiryOrder.documentId, isTechSession = false)
                    _route.value = PortalRoute.SupportChat(inquiryOrder.documentId, isTechSession = false)
                },
                onFailure = { error ->
                    _accessError.value = error.localizedMessage ?: "No se pudo iniciar el chat de consulta."
                }
            )
        }
    }

    private suspend fun authenticateCode(rawCode: String, persistOnSuccess: Boolean) {
        _isVerifyingAccess.value = true
        _accessError.value = null
        val trimmed = rawCode.trim()

        if (trimmed.equals(TECH_MASTER_CODE, ignoreCase = true)) {
            val result = repository.verifyTechnicianAccess(currentUserName)
            _isVerifyingAccess.value = false
            result.fold(
                onSuccess = {
                    if (persistOnSuccess) {
                        accessPreferences.saveAccessCode(TECH_MASTER_CODE)
                    }
                    activeChatTarget.value = null
                    isTechModeEnabled.value = true
                    _route.value = PortalRoute.TechnicianPanel
                },
                onFailure = { error ->
                    isTechModeEnabled.value = false
                    _accessError.value = error.localizedMessage ?: "No se pudo validar el acceso de técnico."
                    _route.value = PortalRoute.RoleAccess
                }
            )
        } else {
            val normalized = trimmed.uppercase()
            val result = repository.openOrderByCode(normalized, currentUserEmail)
            _isVerifyingAccess.value = false
            result.fold(
                onSuccess = { order ->
                    if (persistOnSuccess) {
                        accessPreferences.saveAccessCode(order.documentId)
                    }
                    accessPreferences.upsertSavedClientChat(order.toSavedClientChat())
                    isTechModeEnabled.value = false
                    activeChatTarget.value = ChatTarget(order.documentId, isTechSession = false)
                    _route.value = PortalRoute.SupportChat(order.documentId, isTechSession = false)
                },
                onFailure = { error ->
                    activeChatTarget.value = null
                    if (error is NoSuchElementException) {
                        accessPreferences.removeSavedClientChat(normalized)
                    }
                    _accessError.value = error.localizedMessage ?: "Código de orden no válido."
                    if (!persistOnSuccess) {
                        accessPreferences.clearAccessCode()
                    }
                    _route.value = PortalRoute.RoleAccess
                }
            )
        }
    }

    fun exitClientChatToHome() {
        activeChatTarget.value = null
        isTechModeEnabled.value = false
        _accessError.value = null
        _route.value = PortalRoute.RoleAccess
    }

    fun switchRoleOrCode() {
        viewModelScope.launch {
            activeChatTarget.value = null
            isTechModeEnabled.value = false
            _statusFilter.value = null
            _accessError.value = null
            accessPreferences.clearAccessCode()
            _route.value = PortalRoute.RoleAccess
        }
    }

    suspend fun clearSavedAccessBeforeSignOut() {
        activeChatTarget.value = null
        isTechModeEnabled.value = false
        accessPreferences.clearAccessCode()
        accessPreferences.clearSavedClientChats()
    }

    fun setStatusFilter(status: ServiceStatus?) {
        _statusFilter.value = status
    }

    fun openOrderFromTechPanel(orderDocumentId: String) {
        activeChatTarget.value = ChatTarget(orderDocumentId, isTechSession = true)
        _route.value = PortalRoute.SupportChat(orderDocumentId, isTechSession = true)
        viewModelScope.launch {
            repository.markOrderAsRead(orderDocumentId, isTechRole = true)
        }
    }

    fun openOrderFromNotification(orderCodeOrDocId: String, isTechSession: Boolean) {
        val normalized = orderCodeOrDocId.trim().uppercase()
        if (normalized.isEmpty()) return
        hasHandledNotificationNavigation = true
        viewModelScope.launch {
            if (isTechSession) {
                repository.verifyTechnicianAccess(currentUserName)
                val resolvedId = repository.openOrderByCode(normalized, currentUserEmail)
                    .getOrNull()?.documentId ?: normalized
                isTechModeEnabled.value = true
                activeChatTarget.value = ChatTarget(resolvedId, isTechSession = true)
                _route.value = PortalRoute.SupportChat(resolvedId, isTechSession = true)
                repository.markOrderAsRead(resolvedId, isTechRole = true)
            } else {
                val result = repository.openOrderByCode(normalized, currentUserEmail)
                result.fold(
                    onSuccess = { order ->
                        accessPreferences.saveAccessCode(order.documentId)
                        accessPreferences.upsertSavedClientChat(order.toSavedClientChat())
                        isTechModeEnabled.value = false
                        activeChatTarget.value = ChatTarget(order.documentId, isTechSession = false)
                        _route.value = PortalRoute.SupportChat(order.documentId, isTechSession = false)
                        repository.markOrderAsRead(order.documentId, isTechRole = false)
                    },
                    onFailure = { error ->
                        _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo abrir la orden $normalized.")
                    }
                )
            }
        }
    }

    fun backToTechnicianPanel() {
        activeChatTarget.value = null
        isTechModeEnabled.value = true
        _route.value = PortalRoute.TechnicianPanel
    }

    suspend fun suggestNextOrderCode(): String {
        return try {
            repository.generateUniqueOrderCode()
        } catch (_: Exception) {
            "ORD-${(100..999).random()}"
        }
    }

    fun createNewOrder(
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        preferredCode: String?,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist,
        onCreated: (ServiceOrder) -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.createOrder(
                clientName = clientName,
                deviceModel = deviceModel,
                issueDescription = issueDescription,
                preferredCode = preferredCode,
                finalPrice = finalPrice,
                receptionChecklist = receptionChecklist
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = { created ->
                    _newlyCreatedOrder.value = created
                    onCreated(created)
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo crear la orden.")
                }
            )
        }
    }

    fun updateOrderDetails(
        order: ServiceOrder,
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist,
        onUpdated: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.updateOrderDetails(
                order = order,
                clientName = clientName,
                deviceModel = deviceModel,
                issueDescription = issueDescription,
                finalPrice = finalPrice,
                receptionChecklist = receptionChecklist
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    _uiMessages.tryEmit("Orden ${order.orderCode} actualizada.")
                    onUpdated()
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo actualizar la orden.")
                }
            )
        }
    }

    fun convertInquiryToFormalOrder(
        order: ServiceOrder,
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        finalPrice: Double,
        receptionChecklist: ReceptionChecklist,
        formalOrderCode: String,
        onConverted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.convertInquiryToOrder(
                order = order,
                clientName = clientName,
                deviceModel = deviceModel,
                issueDescription = issueDescription,
                finalPrice = finalPrice,
                receptionChecklist = receptionChecklist,
                formalOrderCode = formalOrderCode,
                technicianName = currentUserName
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = { converted ->
                    _uiMessages.tryEmit("Consulta convertida a Orden Formal ${converted.orderCode}.")
                    onConverted()
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo convertir la consulta.")
                }
            )
        }
    }

    fun deleteOrder(order: ServiceOrder, navigateBackIfActive: Boolean = false) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.deleteOrderWithMessages(order)
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    if (navigateBackIfActive || activeChatTarget.value?.orderId == order.documentId) {
                        backToTechnicianPanel()
                    }
                    _uiMessages.tryEmit("Orden ${order.orderCode} eliminada.")
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo eliminar la orden.")
                }
            )
        }
    }

    fun saveCatalogService(item: ServiceCatalogItem, onSaved: () -> Unit) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.saveServiceCatalogItem(item)
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    _uiMessages.tryEmit("Servicio guardado en el catálogo.")
                    onSaved()
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo guardar el servicio.")
                }
            )
        }
    }

    fun deleteCatalogService(serviceId: String) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.deleteServiceCatalogItem(serviceId)
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    _uiMessages.tryEmit("Catálogo actualizado.")
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo actualizar el catálogo.")
                }
            )
        }
    }

    fun requestCatalogServiceInChat(
        order: ServiceOrder,
        isTechSession: Boolean,
        item: ServiceCatalogItem
    ) {
        val priceSummary = item.priceLabel.ifBlank { formatMxnPrice(item.priceMxn) }
        val text = if (isTechSession) {
            "Servicio recomendado del catálogo: ${item.title} ($priceSummary). ${item.description}"
        } else {
            "Solicitud de servicio (${order.orderCode}): ${item.title} — Precio de referencia: $priceSummary. ¿Podemos agregarlo o revisarlo para mi equipo?"
        }
        sendTextMessage(order, isTechSession, text.take(1000))
    }

    fun dismissNewlyCreatedOrder() {
        _newlyCreatedOrder.value = null
    }

    fun updateServiceStatus(order: ServiceOrder, newStatus: ServiceStatus) {
        viewModelScope.launch {
            val result = repository.updateServiceStatus(order, newStatus)
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "Error al actualizar estado.")
            }
        }
    }

    fun sendTextMessage(order: ServiceOrder, isTechSession: Boolean, text: String) {
        viewModelScope.launch {
            val role = if (isTechSession) SenderRole.TECH else SenderRole.CLIENT
            val senderName = if (isTechSession) currentUserName else order.clientName
            val result = repository.sendTextMessage(order, role, senderName, text)
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo enviar el mensaje.")
            }
        }
    }

    fun sendQuoteMessage(
        order: ServiceOrder,
        description: String,
        amount: Double,
        itemsBreakdown: String,
        onSent: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.sendQuoteMessage(
                order = order,
                senderName = currentUserName,
                description = description,
                amount = amount,
                itemsBreakdown = itemsBreakdown
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = { onSent() },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo enviar la cotización.")
                }
            )
        }
    }

    fun sendImageMessage(
        order: ServiceOrder,
        isTechSession: Boolean,
        caption: String,
        base64Image: String
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val role = if (isTechSession) SenderRole.TECH else SenderRole.CLIENT
            val senderName = if (isTechSession) currentUserName else order.clientName
            val result = repository.sendImageMessage(order, role, senderName, caption, base64Image)
            _isBusyAction.value = false
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo enviar la foto.")
            }
        }
    }

    fun sendVideoMessage(
        order: ServiceOrder,
        isTechSession: Boolean,
        caption: String,
        videoBase64: String
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val role = if (isTechSession) SenderRole.TECH else SenderRole.CLIENT
            val senderName = if (isTechSession) currentUserName else order.clientName
            val result = repository.sendVideoMessage(order, role, senderName, caption, videoBase64)
            _isBusyAction.value = false
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo enviar el clip de video.")
            }
        }
    }

    fun startLiveVideoCall(
        order: ServiceOrder,
        isTechSession: Boolean,
        onRoomReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val role = if (isTechSession) SenderRole.TECH else SenderRole.CLIENT
            val senderName = if (isTechSession) currentUserName else order.clientName
            val result = repository.sendVideoCallMessage(order, role, senderName)
            _isBusyAction.value = false
            result.fold(
                onSuccess = { roomUrl -> onRoomReady(roomUrl) },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo iniciar la videollamada.")
                }
            )
        }
    }

    fun openVideoCallScreen(order: ServiceOrder, roomUrl: String, isTechSession: Boolean) {
        val resolvedUrl = roomUrl.takeIf { it.isNotBlank() } ?: run {
            val cleanRoom = order.orderCode.trim()
                .uppercase()
                .replace(Regex("[^A-Z0-9\\-_]"), "")
                .ifBlank { order.documentId }
            "https://jit.si/$cleanRoom"
        }
        _route.value = PortalRoute.VideoCall(
            orderId = order.documentId,
            orderCode = order.orderCode,
            roomUrl = resolvedUrl,
            isTechSession = isTechSession
        )
    }

    fun closeVideoCallToChat() {
        val current = _route.value
        if (current is PortalRoute.VideoCall) {
            _route.value = PortalRoute.SupportChat(
                orderId = current.orderId,
                isTechSession = current.isTechSession
            )
        } else {
            val target = activeChatTarget.value
            if (target != null) {
                _route.value = PortalRoute.SupportChat(
                    orderId = target.orderId,
                    isTechSession = target.isTechSession
                )
            }
        }
    }

    fun respondToQuote(order: ServiceOrder, messageId: String, status: QuoteStatus) {
        viewModelScope.launch {
            val result = repository.updateQuoteStatus(order, messageId, status)
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo actualizar la cotización.")
            }
        }
    }

    fun savePaymentInfo(
        bankName: String,
        beneficiaryName: String,
        clabe: String,
        cardNumber: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.savePaymentInfo(
                bankName = bankName,
                beneficiaryName = beneficiaryName,
                clabe = clabe,
                cardNumber = cardNumber
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    _uiMessages.tryEmit("Datos bancarios guardados.")
                    onSaved()
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudieron guardar los datos bancarios.")
                }
            )
        }
    }

    fun sendPaymentInfoToChat(order: ServiceOrder) {
        val currentInfo = paymentInfo.value
        if (currentInfo == null || !currentInfo.hasCompleteBankDetails()) {
            _uiMessages.tryEmit("Configura primero los Datos de Pago en el Panel del Técnico.")
            return
        }
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.sendPaymentInfoMessage(
                order = order,
                senderName = currentUserName,
                paymentInfo = currentInfo
            )
            _isBusyAction.value = false
            result.onFailure { error ->
                _uiMessages.tryEmit(error.localizedMessage ?: "No se pudieron enviar los datos de pago.")
            }
        }
    }

    fun submitClientSignature(order: ServiceOrder, signatureBase64: String) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.submitClientSignature(
                order = order,
                signatureBase64 = signatureBase64
            )
            _isBusyAction.value = false
            result.fold(
                onSuccess = {
                    _uiMessages.tryEmit("✅ Orden firmada y confirmada.")
                },
                onFailure = { error ->
                    _uiMessages.tryEmit(error.localizedMessage ?: "No se pudo guardar tu firma.")
                }
            )
        }
    }

    fun emitNotice(message: String) {
        _uiMessages.tryEmit(message)
    }

    companion object {
        private const val TAG = "TechSupportVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
