package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.R
import com.example.auth.authStateFlow
import com.example.data.AccessPreferences
import com.example.data.SHOP_ADMIN_EMAIL
import com.example.data.SenderRole
import com.example.data.ServiceStatus
import com.example.data.TECH_MASTER_CODE
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

object RealtimeNotificationMonitor {
    private const val TAG = "RealtimeNotifMonitor"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null

    private var techOrdersRegistration: ListenerRegistration? = null
    private var techInquiriesRegistration: ListenerRegistration? = null
    private var clientOrderRegistration: ListenerRegistration? = null
    private var clientMessagesRegistration: ListenerRegistration? = null

    @Volatile
    private var isAppInForeground: Boolean = false

    @Volatile
    private var activeChatOrderCode: String? = null

    private var lastClientNotifMessageKey: String? = null
    private var lastClientNotifTimeMs: Long = 0L

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun setActiveChatOrder(orderCode: String?) {
        activeChatOrderCode = orderCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
    }

    fun start(context: Context) {
        if (monitorJob?.isActive == true) return
        val appContext = context.applicationContext
        val accessPreferences = AccessPreferences(appContext)

        monitorJob = scope.launch {
            combine(
                Firebase.auth.authStateFlow(),
                accessPreferences.savedAccessCode
            ) { user, savedCode ->
                user to savedCode?.trim()?.takeIf { it.isNotBlank() }
            }.collectLatest { (user, savedCode) ->
                detachAllListeners()
                if (user == null || savedCode.isNullOrBlank()) {
                    return@collectLatest
                }

                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)

                if (savedCode.equals(TECH_MASTER_CODE, ignoreCase = true)) {
                    attachTechnicianOrdersListener(
                        appContext = appContext,
                        db = db,
                        uid = user.uid,
                        email = user.email
                    )
                } else {
                    attachClientListeners(
                        appContext = appContext,
                        db = db,
                        uid = user.uid,
                        orderCode = savedCode.uppercase()
                    )
                }
            }
        }
    }

    private fun attachTechnicianOrdersListener(
        appContext: Context,
        db: FirebaseFirestore,
        uid: String,
        email: String?
    ) {
        val isShopAdmin = email.equals(SHOP_ADMIN_EMAIL, ignoreCase = true)
        val query = if (isShopAdmin) {
            db.collection("orders")
        } else {
            db.collection("orders").whereEqualTo("technicianId", uid)
        }

        val baselineByOrder = mutableMapOf<String, Pair<Long, String>>()

        fun handleTechOrdersSnapshot(
            snapshot: com.google.firebase.firestore.QuerySnapshot?,
            error: com.google.firebase.firestore.FirebaseFirestoreException?,
            isInitialFlag: () -> Boolean,
            clearInitialFlag: () -> Unit
        ) {
            if (error != null) {
                Log.w(TAG, "Technician notification listener error", error)
                return
            }
            if (snapshot == null) return

            if (isInitialFlag()) {
                clearInitialFlag()
                for (doc in snapshot.documents) {
                    val code = doc.getString("orderCode") ?: doc.id
                    val unread = doc.getLong("unreadByTech") ?: 0L
                    val lastMsg = doc.getString("lastMessage").orEmpty()
                    baselineByOrder[code] = unread to lastMsg
                }
                return
            }

            for (change in snapshot.documentChanges) {
                if (change.type != DocumentChange.Type.ADDED &&
                    change.type != DocumentChange.Type.MODIFIED
                ) continue

                val doc = change.document
                if (doc.metadata.hasPendingWrites()) continue

                val docId = doc.id
                val orderCode = doc.getString("orderCode") ?: docId
                val clientName = doc.getString("clientName").orEmpty().ifBlank { "Cliente" }
                val unreadByTech = doc.getLong("unreadByTech") ?: 0L
                val lastMessage = doc.getString("lastMessage").orEmpty()
                val lastSenderRole = doc.getString("lastMessageSenderRole").orEmpty()

                val previous = baselineByOrder[docId]
                baselineByOrder[docId] = unreadByTech to lastMessage

                val unreadIncreased = (previous == null && unreadByTech > 0L) ||
                    (previous != null && unreadByTech > previous.first)
                val newClientMessage = lastSenderRole == SenderRole.CLIENT.key &&
                    (previous == null || lastMessage != previous.second)

                if (unreadIncreased || newClientMessage) {
                    val isViewingSameChat = isAppInForeground &&
                        (activeChatOrderCode == docId || activeChatOrderCode == orderCode)
                    if (!isViewingSameChat) {
                        NotificationHelper.showTechnicianMessageNotification(
                            context = appContext,
                            orderCode = orderCode,
                            clientName = clientName,
                            messagePreview = lastMessage
                        )
                    }
                }
            }
        }

        var isFirstPrimarySnapshot = true
        techOrdersRegistration = query.addSnapshotListener { snapshot, error ->
            handleTechOrdersSnapshot(
                snapshot = snapshot,
                error = error,
                isInitialFlag = { isFirstPrimarySnapshot },
                clearInitialFlag = { isFirstPrimarySnapshot = false }
            )
        }

        if (!isShopAdmin) {
            var isFirstInquirySnapshot = true
            techInquiriesRegistration = db.collection("orders")
                .whereEqualTo("isInquiry", true)
                .addSnapshotListener { snapshot, error ->
                    handleTechOrdersSnapshot(
                        snapshot = snapshot,
                        error = error,
                        isInitialFlag = { isFirstInquirySnapshot },
                        clearInitialFlag = { isFirstInquirySnapshot = false }
                    )
                }
        }
    }

    private fun attachClientListeners(
        appContext: Context,
        db: FirebaseFirestore,
        uid: String,
        orderCode: String
    ) {
        val orderRef = db.collection("orders").document(orderCode)
        var isFirstOrderSnapshot = true
        var lastKnownStatus: String? = null
        var lastKnownUnreadClient = 0L
        var lastKnownOrderMessage = ""
        var latestDisplayCode = orderCode

        clientOrderRegistration = orderRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Client order notification listener error", error)
                return@addSnapshotListener
            }
            if (snapshot == null || !snapshot.exists()) return@addSnapshotListener

            val displayCode = snapshot.getString("orderCode") ?: orderCode
            latestDisplayCode = displayCode
            val currentStatus = snapshot.getString("serviceStatus") ?: ServiceStatus.EN_DIAGNOSTICO.key
            val deviceModel = snapshot.getString("deviceModel").orEmpty()
            val unreadByClient = snapshot.getLong("unreadByClient") ?: 0L
            val lastMessage = snapshot.getString("lastMessage").orEmpty()
            val lastSenderRole = snapshot.getString("lastMessageSenderRole").orEmpty()

            if (isFirstOrderSnapshot) {
                isFirstOrderSnapshot = false
                lastKnownStatus = currentStatus
                lastKnownUnreadClient = unreadByClient
                lastKnownOrderMessage = lastMessage
                return@addSnapshotListener
            }

            if (snapshot.metadata.hasPendingWrites()) return@addSnapshotListener

            if (lastKnownStatus != null && currentStatus != lastKnownStatus) {
                lastKnownStatus = currentStatus
                NotificationHelper.showClientStatusNotification(
                    context = appContext,
                    orderCode = displayCode,
                    statusLabel = ServiceStatus.fromKey(currentStatus).label,
                    deviceModel = deviceModel
                )
            } else {
                lastKnownStatus = currentStatus
            }

            val messageUpdatedFromTech = lastSenderRole == SenderRole.TECH.key &&
                (unreadByClient > lastKnownUnreadClient || lastMessage != lastKnownOrderMessage) &&
                !lastMessage.startsWith("Estado actualizado:")
            lastKnownUnreadClient = unreadByClient
            lastKnownOrderMessage = lastMessage

            val isViewingSameChat = isAppInForeground &&
                (activeChatOrderCode == orderCode || activeChatOrderCode == displayCode)
            if (messageUpdatedFromTech && !isViewingSameChat) {
                notifyClientTechMessageDeduped(
                    appContext = appContext,
                    orderCode = displayCode,
                    senderName = "Técnico",
                    messageText = lastMessage
                )
            }
        }

        val messagesQuery = orderRef.collection("messages")
        var isFirstMessagesSnapshot = true
        val seenMessageIds = mutableSetOf<String>()

        clientMessagesRegistration = messagesQuery.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Client messages notification listener error", error)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener

            if (isFirstMessagesSnapshot) {
                isFirstMessagesSnapshot = false
                snapshot.documents.forEach { seenMessageIds.add(it.id) }
                return@addSnapshotListener
            }

            for (change in snapshot.documentChanges) {
                if (change.type != DocumentChange.Type.ADDED) continue
                val doc = change.document
                if (!seenMessageIds.add(doc.id)) continue
                if (doc.metadata.hasPendingWrites()) continue

                val senderRole = doc.getString("senderRole").orEmpty()
                if (senderRole != SenderRole.TECH.key) continue

                val isViewingSameChat = isAppInForeground &&
                    (activeChatOrderCode == orderCode || activeChatOrderCode == latestDisplayCode)
                if (isViewingSameChat) continue

                val senderName = doc.getString("senderName").orEmpty().ifBlank { "Técnico" }
                val text = doc.getString("text").orEmpty()
                notifyClientTechMessageDeduped(
                    appContext = appContext,
                    orderCode = latestDisplayCode,
                    senderName = senderName,
                    messageText = text
                )
            }
        }
    }

    private fun notifyClientTechMessageDeduped(
        appContext: Context,
        orderCode: String,
        senderName: String,
        messageText: String
    ) {
        val now = System.currentTimeMillis()
        val key = "$orderCode:${messageText.trim()}"
        if (lastClientNotifMessageKey == key && (now - lastClientNotifTimeMs) < 3500L) {
            return
        }
        lastClientNotifMessageKey = key
        lastClientNotifTimeMs = now
        NotificationHelper.showClientMessageNotification(
            context = appContext,
            orderCode = orderCode,
            senderName = senderName,
            messagePreview = messageText
        )
    }

    private fun detachAllListeners() {
        techOrdersRegistration?.remove()
        techOrdersRegistration = null
        techInquiriesRegistration?.remove()
        techInquiriesRegistration = null
        clientOrderRegistration?.remove()
        clientOrderRegistration = null
        clientMessagesRegistration?.remove()
        clientMessagesRegistration = null
    }
}
