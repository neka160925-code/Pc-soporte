package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TechSupportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de continuar.")
    }

    private fun isShopAdminEmail(email: String?): Boolean {
        return email.equals(SHOP_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun verifyTechnicianAccess(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Debes iniciar sesión con Google.")
        )
        val path = "technicians/$uid"
        return try {
            val docRef = db.collection("technicians").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Técnico" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "verifiedCode" to TECH_MASTER_CODE,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTechnicianOrders(
        currentUserId: String,
        currentUserEmail: String?
    ): Flow<List<ServiceOrder>> = flow {
        require(currentUserId.isNotBlank()) { "Usuario no autenticado." }
        val baseCollection = db.collection("orders")

        val ordersFlow: Flow<List<ServiceOrder>> = if (isShopAdminEmail(currentUserEmail)) {
            baseCollection.snapshots().map { snapshot ->
                snapshot.toObjects(
                    ServiceOrder::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        } else {
            val ownOrdersFlow = baseCollection
                .whereEqualTo("technicianId", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            val inquiriesFlow = baseCollection
                .whereEqualTo("isInquiry", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            combine(ownOrdersFlow, inquiriesFlow) { own, inquiries ->
                (own + inquiries).distinctBy { it.orderCode }
            }
        }

        emitAll(
            ordersFlow
                .map { list ->
                    list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    fun observeClientSavedOrders(currentUserId: String): Flow<List<ServiceOrder>> = callbackFlow {
        require(currentUserId.isNotBlank()) { "Usuario no autenticado." }
        val registration = db.collection("orders")
            .whereEqualTo("clientUid", currentUserId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(error, OperationType.LIST, "orders")
                    }
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val orders = snapshot.toObjects(
                    ServiceOrder::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                trySend(orders)
            }
        awaitClose {
            registration.remove()
        }
    }

    fun observeOrder(orderId: String): Flow<ServiceOrder?> = flow {
        val uid = requireUserId()
        val normalized = orderId.trim().uppercase()
        require(normalized.isNotBlank()) { "Código de orden inválido." }
        val docRef = db.collection("orders").document(normalized)

        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ServiceOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(
        orderId: String,
        currentUserId: String,
        currentUserEmail: String?,
        isTechRole: Boolean
    ): Flow<List<ChatMessage>> = callbackFlow {
        require(currentUserId.isNotBlank()) { "Usuario no autenticado." }
        val normalized = orderId.trim().uppercase()
        val collectionRef = db.collection("orders")
            .document(normalized)
            .collection("messages")

        val registration = collectionRef.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                if (auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(
                        error,
                        OperationType.LIST,
                        "orders/$normalized/messages"
                    )
                }
                close(error)
                return@addSnapshotListener
            }

            if (snapshot == null) return@addSnapshotListener

            val pendingFallbackTime = System.currentTimeMillis()
            val messages = snapshot.documents.mapNotNull { doc ->
                try {
                    doc.toObject(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } catch (_: Exception) {
                    ChatMessage(
                        id = doc.id,
                        orderId = doc.getString("orderId") ?: normalized,
                        senderUid = doc.getString("senderUid").orEmpty(),
                        senderRole = doc.getString("senderRole") ?: SenderRole.TECH.key,
                        senderName = doc.getString("senderName").orEmpty(),
                        type = doc.getString("type") ?: MessageType.TEXT.key,
                        text = doc.getString("text").orEmpty(),
                        technicianId = doc.getString("technicianId").orEmpty(),
                        clientUid = doc.getString("clientUid"),
                        imageData = doc.getString("imageData"),
                        videoBase64 = doc.getString("videoBase64"),
                        videoCallUrl = doc.getString("videoCallUrl"),
                        createdAt = doc.getTimestamp(
                            "createdAt",
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    )
                }
            }.sortedBy { msg ->
                msg.createdAt?.toDate()?.time ?: pendingFallbackTime
            }

            trySend(messages)
        }

        awaitClose {
            registration.remove()
        }
    }

    suspend fun createOrder(
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        preferredCode: String? = null,
        finalPrice: Double? = null,
        receptionChecklist: ReceptionChecklist = ReceptionChecklist()
    ): Result<ServiceOrder> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val cleanClient = clientName.trim().take(80)
            val cleanDevice = deviceModel.trim().take(100)
            val cleanIssue = issueDescription.trim().take(500)
            val cleanPhysicalNotes = receptionChecklist.physicalNotes.trim().take(300)
            val cleanSignature = receptionChecklist.clientSignatureData?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanClient.isNotEmpty()) { "Ingresa el nombre del cliente." }
            require(cleanDevice.isNotEmpty()) { "Ingresa el modelo del equipo." }
            if (finalPrice != null) {
                require(finalPrice in 0.0..10_000_000.0) { "Ingresa un precio final válido en MXN." }
            }
            if (cleanSignature != null) {
                require(cleanSignature.length <= 150_000) { "La firma digital excede el tamaño permitido." }
            }

            val candidateCode = normalizeOrderCode(preferredCode)
                ?: generateUniqueOrderCode()

            require(candidateCode.length in 4..20 && ORDER_CODE_REGEX.matches(candidateCode)) {
                "El código debe tener entre 4 y 20 caracteres (A-Z, 0-9 o guion)."
            }

            val docRef = db.collection("orders").document(candidateCode)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                return Result.failure(
                    IllegalStateException("El código $candidateCode ya existe. Genera uno diferente.")
                )
            }

            val initialSummary = if (cleanIssue.isNotEmpty()) {
                "Orden registrada: $cleanIssue".take(300)
            } else {
                "Orden registrada. Equipo en recepción para diagnóstico."
            }

            val payload = mapOf(
                "orderCode" to candidateCode,
                "technicianId" to uid,
                "clientName" to cleanClient,
                "deviceModel" to cleanDevice,
                "issueDescription" to cleanIssue.takeIf { it.isNotEmpty() },
                "finalPrice" to finalPrice,
                "hasCharger" to receptionChecklist.hasCharger,
                "powersOn" to receptionChecklist.powersOn,
                "screenIntact" to receptionChecklist.screenIntact,
                "casingComplete" to receptionChecklist.casingComplete,
                "physicalNotes" to cleanPhysicalNotes.takeIf { it.isNotEmpty() },
                "clientSignatureData" to cleanSignature,
                "signedAt" to if (cleanSignature != null) FieldValue.serverTimestamp() else null,
                "serviceStatus" to ServiceStatus.EN_DIAGNOSTICO.key,
                "lastMessage" to initialSummary,
                "lastMessageSenderRole" to SenderRole.TECH.key,
                "unreadByTech" to 0L,
                "unreadByClient" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            val created = ServiceOrder(
                id = candidateCode,
                orderCode = candidateCode,
                technicianId = uid,
                clientName = cleanClient,
                deviceModel = cleanDevice,
                issueDescription = cleanIssue.takeIf { it.isNotEmpty() },
                finalPrice = finalPrice,
                hasCharger = receptionChecklist.hasCharger,
                powersOn = receptionChecklist.powersOn,
                screenIntact = receptionChecklist.screenIntact,
                casingComplete = receptionChecklist.casingComplete,
                physicalNotes = cleanPhysicalNotes.takeIf { it.isNotEmpty() },
                clientSignatureData = cleanSignature,
                signedAt = if (cleanSignature != null) Timestamp.now() else null,
                serviceStatus = ServiceStatus.EN_DIAGNOSTICO.key,
                lastMessage = initialSummary,
                lastMessageSenderRole = SenderRole.TECH.key,
                unreadByTech = 0L,
                unreadByClient = 0L
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createInquiryOrder(
        clientName: String,
        inquiryDetails: String
    ): Result<ServiceOrder> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val cleanClient = clientName.trim().take(80)
            val cleanInquiry = inquiryDetails.trim().take(500)
            require(cleanClient.isNotEmpty()) { "Ingresa tu nombre." }
            require(cleanInquiry.isNotEmpty()) { "Describe brevemente tu equipo o consulta." }

            val inquiryCode = generateUniqueInquiryCode()
            val deviceHeadline = cleanInquiry.lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                ?.take(100)
                ?: cleanInquiry.take(100)

            val docRef = db.collection("orders").document(inquiryCode)
            docPath = docRef.path

            val orderPayload = mapOf(
                "orderCode" to inquiryCode,
                "technicianId" to WORKSHOP_INQUIRY_TECH_ID,
                "clientUid" to uid,
                "clientName" to cleanClient,
                "deviceModel" to deviceHeadline,
                "issueDescription" to cleanInquiry,
                "isInquiry" to true,
                "serviceStatus" to ServiceStatus.EN_DIAGNOSTICO.key,
                "lastMessage" to cleanInquiry.take(300),
                "lastMessageSenderRole" to SenderRole.CLIENT.key,
                "unreadByTech" to 1L,
                "unreadByClient" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(orderPayload).await()

            val msgRef = docRef.collection("messages").document()
            val msgPayload = mapOf(
                "orderId" to inquiryCode,
                "senderUid" to uid,
                "senderRole" to SenderRole.CLIENT.key,
                "senderName" to cleanClient,
                "type" to MessageType.TEXT.key,
                "text" to "Hola, consulta / cotización: $cleanInquiry".take(1000),
                "technicianId" to WORKSHOP_INQUIRY_TECH_ID,
                "clientUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            Result.success(
                ServiceOrder(
                    id = inquiryCode,
                    orderCode = inquiryCode,
                    technicianId = WORKSHOP_INQUIRY_TECH_ID,
                    clientUid = uid,
                    clientName = cleanClient,
                    deviceModel = deviceHeadline,
                    issueDescription = cleanInquiry,
                    isInquiry = true,
                    serviceStatus = ServiceStatus.EN_DIAGNOSTICO.key,
                    lastMessage = cleanInquiry.take(300),
                    lastMessageSenderRole = SenderRole.CLIENT.key,
                    unreadByTech = 1L,
                    unreadByClient = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun generateUniqueInquiryCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(10) {
            val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
            val code = "CONS-$suffix"
            if (!db.collection("orders").document(code).get().await().exists()) {
                return code
            }
        }
        return "CONS-${System.currentTimeMillis().toString().takeLast(6)}"
    }

    suspend fun convertInquiryToOrder(
        order: ServiceOrder,
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        finalPrice: Double,
        receptionChecklist: ReceptionChecklist,
        formalOrderCode: String,
        technicianName: String
    ): Result<ServiceOrder> {
        val docId = order.documentId
        val docRef = db.collection("orders").document(docId)
        return try {
            val uid = requireUserId()
            val cleanClient = clientName.trim().take(80)
            val cleanDevice = deviceModel.trim().take(100)
            val cleanIssue = issueDescription.trim().take(500)
            val cleanPhysicalNotes = receptionChecklist.physicalNotes.trim().take(300)
            val cleanCode = normalizeOrderCode(formalOrderCode)
                ?.let { if (it.startsWith("ORD-")) it else "ORD-$it" }
                ?: generateUniqueOrderCode()

            require(cleanClient.isNotEmpty()) { "Ingresa el nombre del cliente." }
            require(cleanDevice.isNotEmpty()) { "Ingresa el modelo del equipo." }
            require(cleanIssue.isNotEmpty()) { "Describe el servicio a realizar." }
            require(finalPrice in 0.0..10_000_000.0) { "Ingresa un precio final válido en MXN." }
            require(cleanCode.length in 5..20 && FORMAL_ORDER_CODE_REGEX.matches(cleanCode)) {
                "El código formal debe iniciar con ORD- seguido de letras o números."
            }

            if (cleanCode != docId && db.collection("orders").document(cleanCode).get().await().exists()) {
                return Result.failure(
                    IllegalStateException("El código $cleanCode ya existe. Genera uno diferente.")
                )
            }
            val duplicateByCode = db.collection("orders")
                .whereEqualTo("technicianId", uid)
                .whereEqualTo("orderCode", cleanCode)
                .limit(1)
                .get()
                .await()
            if (duplicateByCode.documents.any { it.id != docId }) {
                return Result.failure(
                    IllegalStateException("Ya tienes otra orden asignada con el código $cleanCode.")
                )
            }

            val targetTechnicianId = if (order.technicianId == WORKSHOP_INQUIRY_TECH_ID) {
                uid
            } else {
                order.technicianId
            }
            val formattedPrice = NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(finalPrice)
            val preview = "Orden formal $cleanCode registrada · $formattedPrice MXN".take(300)

            val updates = mutableMapOf<String, Any?>(
                "orderCode" to cleanCode,
                "technicianId" to targetTechnicianId,
                "isInquiry" to false,
                "clientName" to cleanClient,
                "deviceModel" to cleanDevice,
                "issueDescription" to cleanIssue,
                "finalPrice" to finalPrice,
                "hasCharger" to receptionChecklist.hasCharger,
                "powersOn" to receptionChecklist.powersOn,
                "screenIntact" to receptionChecklist.screenIntact,
                "casingComplete" to receptionChecklist.casingComplete,
                "physicalNotes" to cleanPhysicalNotes.takeIf { it.isNotEmpty() },
                "serviceStatus" to ServiceStatus.EN_DIAGNOSTICO.key,
                "lastMessage" to preview,
                "lastMessageSenderRole" to SenderRole.TECH.key,
                "unreadByTech" to 0L,
                "unreadByClient" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()

            val safeTechName = technicianName.trim().ifBlank { "Técnico" }.take(80)
            val autoMessageText = buildString {
                appendLine("📋 Consulta convertida a Orden Formal $cleanCode")
                appendLine("• Equipo: $cleanDevice")
                appendLine("• Servicio a realizar: $cleanIssue")
                appendLine("• Precio acordado: $formattedPrice MXN")
                appendLine("• Estado actual: En Diagnóstico")
                append("Ya puedes revisar el checklist de recepción y firmar de conformidad en la parte superior.")
            }.take(1000)

            val msgRef = docRef.collection("messages").document()
            val msgPayload = mapOf(
                "orderId" to docId,
                "senderUid" to uid,
                "senderRole" to SenderRole.TECH.key,
                "senderName" to safeTechName,
                "type" to MessageType.TEXT.key,
                "text" to autoMessageText,
                "technicianId" to targetTechnicianId,
                "clientUid" to order.clientUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(msgPayload).await()

            Result.success(
                order.copy(
                    id = docId,
                    orderCode = cleanCode,
                    technicianId = targetTechnicianId,
                    isInquiry = false,
                    clientName = cleanClient,
                    deviceModel = cleanDevice,
                    issueDescription = cleanIssue,
                    finalPrice = finalPrice,
                    hasCharger = receptionChecklist.hasCharger,
                    powersOn = receptionChecklist.powersOn,
                    screenIntact = receptionChecklist.screenIntact,
                    casingComplete = receptionChecklist.casingComplete,
                    physicalNotes = cleanPhysicalNotes.takeIf { it.isNotEmpty() },
                    serviceStatus = ServiceStatus.EN_DIAGNOSTICO.key,
                    lastMessage = preview,
                    lastMessageSenderRole = SenderRole.TECH.key
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrderWithMessages(order: ServiceOrder): Result<Unit> {
        val docId = order.documentId
        val docRef = db.collection("orders").document(docId)
        return try {
            requireUserId()
            val messagesCollection = docRef.collection("messages")
            while (true) {
                val snap = messagesCollection.limit(400).get().await()
                if (snap.isEmpty) break
                val batch = db.batch()
                for (msgDoc in snap.documents) {
                    batch.delete(msgDoc.reference)
                }
                batch.commit().await()
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderDetails(
        order: ServiceOrder,
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist? = null
    ): Result<Unit> {
        val docRef = db.collection("orders").document(order.documentId)
        return try {
            requireUserId()
            val cleanClient = clientName.trim().take(80)
            val cleanDevice = deviceModel.trim().take(100)
            val cleanIssue = issueDescription.trim().take(500)
            require(cleanClient.isNotEmpty()) { "Ingresa el nombre del cliente." }
            require(cleanDevice.isNotEmpty()) { "Ingresa el modelo del equipo." }
            if (finalPrice != null) {
                require(finalPrice in 0.0..10_000_000.0) { "Ingresa un precio final válido en MXN." }
            }

            val updates = mutableMapOf<String, Any?>(
                "clientName" to cleanClient,
                "deviceModel" to cleanDevice,
                "issueDescription" to cleanIssue.takeIf { it.isNotEmpty() },
                "finalPrice" to finalPrice,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (receptionChecklist != null) {
                val cleanPhysicalNotes = receptionChecklist.physicalNotes.trim().take(300)
                val cleanSignature = receptionChecklist.clientSignatureData?.trim()?.takeIf { it.isNotEmpty() }
                if (cleanSignature != null) {
                    require(cleanSignature.length <= 150_000) { "La firma digital excede el tamaño permitido." }
                }
                updates["hasCharger"] = receptionChecklist.hasCharger
                updates["powersOn"] = receptionChecklist.powersOn
                updates["screenIntact"] = receptionChecklist.screenIntact
                updates["casingComplete"] = receptionChecklist.casingComplete
                updates["physicalNotes"] = cleanPhysicalNotes.takeIf { it.isNotEmpty() }
                updates["clientSignatureData"] = cleanSignature
                if (cleanSignature == null) {
                    updates["signedAt"] = null
                } else if (cleanSignature != order.clientSignatureData) {
                    updates["signedAt"] = FieldValue.serverTimestamp()
                }
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitClientSignature(
        order: ServiceOrder,
        signatureBase64: String
    ): Result<Unit> {
        val docRef = db.collection("orders").document(order.documentId)
        return try {
            requireUserId()
            val cleanSignature = signatureBase64.trim()
            require(cleanSignature.length in 20..150_000) {
                "La firma digital no es válida o excede el tamaño permitido."
            }
            docRef.update(
                mapOf(
                    "clientSignatureData" to cleanSignature,
                    "signedAt" to FieldValue.serverTimestamp(),
                    "lastMessage" to "✅ Orden firmada digitalmente por el cliente",
                    "lastMessageSenderRole" to SenderRole.CLIENT.key,
                    "unreadByTech" to FieldValue.increment(1),
                    "unreadByClient" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun openOrderByCode(
        orderCode: String,
        currentUserEmail: String?
    ): Result<ServiceOrder> {
        val normalized = orderCode.trim().uppercase()
        if (normalized.length !in 4..20 || !ORDER_CODE_REGEX.matches(normalized)) {
            return Result.failure(
                IllegalArgumentException("Código inválido. Usa formato como ORD-101.")
            )
        }
        val docRef = db.collection("orders").document(normalized)
        return try {
            val uid = requireUserId()
            val directSnapshot = db.collection("orders").document(normalized).get().await()
            val snapshot = if (directSnapshot.exists()) {
                directSnapshot
            } else {
                findOrderByCodeField(normalized, uid, currentUserEmail)
            }
            if (snapshot == null || !snapshot.exists()) {
                return Result.failure(
                    NoSuchElementException("No se encontró la orden $normalized. Verifica el código con tu técnico.")
                )
            }
            val order = snapshot.toObject(
                ServiceOrder::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("No se pudo leer la orden $normalized."))

            val isAdmin = isShopAdminEmail(currentUserEmail)
            if (order.clientUid.isNullOrBlank() && order.technicianId != uid && !isAdmin) {
                snapshot.reference.update(
                    mapOf(
                        "clientUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(order.copy(clientUid = uid))
            }
            Result.success(order)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun findOrderByCodeField(
        normalizedCode: String,
        uid: String,
        currentUserEmail: String?
    ): DocumentSnapshot? {
        val byClient = try {
            db.collection("orders")
                .whereEqualTo("clientUid", uid)
                .whereEqualTo("orderCode", normalizedCode)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
        } catch (_: Exception) {
            null
        }
        if (byClient != null) return byClient

        if (isShopAdminEmail(currentUserEmail)) {
            val byAdmin = try {
                db.collection("orders")
                    .whereEqualTo("orderCode", normalizedCode)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
            } catch (_: Exception) {
                null
            }
            if (byAdmin != null) return byAdmin
        }

        val byTech = try {
            db.collection("orders")
                .whereEqualTo("technicianId", uid)
                .whereEqualTo("orderCode", normalizedCode)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
        } catch (_: Exception) {
            null
        }
        return byTech
    }

    suspend fun updateServiceStatus(
        order: ServiceOrder,
        newStatus: ServiceStatus
    ): Result<Unit> {
        val docRef = db.collection("orders").document(order.documentId)
        return try {
            requireUserId()
            val preview = "Estado actualizado: ${newStatus.label}".take(300)
            docRef.update(
                mapOf(
                    "serviceStatus" to newStatus.key,
                    "lastMessage" to preview,
                    "lastMessageSenderRole" to SenderRole.TECH.key,
                    "unreadByClient" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markOrderAsRead(orderCode: String, isTechRole: Boolean): Result<Unit> {
        val docRef = db.collection("orders").document(orderCode)
        return try {
            requireUserId()
            val field = if (isTechRole) "unreadByTech" else "unreadByClient"
            docRef.update(
                mapOf(
                    field to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendTextMessage(
        order: ServiceOrder,
        senderRole: SenderRole,
        senderName: String,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim().take(1000)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("El mensaje no puede estar vacío."))
        }
        return sendMessageInternal(
            order = order,
            senderRole = senderRole,
            senderName = senderName,
            type = MessageType.TEXT,
            text = cleanText,
            previewText = cleanText
        )
    }

    suspend fun sendQuoteMessage(
        order: ServiceOrder,
        senderName: String,
        description: String,
        amount: Double,
        itemsBreakdown: String
    ): Result<Unit> {
        val cleanDesc = description.trim().take(1000)
        val cleanItems = itemsBreakdown.trim().take(500)
        if (cleanDesc.isEmpty() || amount < 0.0 || amount > 10_000_000.0) {
            return Result.failure(IllegalArgumentException("Revisa la descripción y el monto de la cotización."))
        }
        val formattedPrice = NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(amount)
        return sendMessageInternal(
            order = order,
            senderRole = SenderRole.TECH,
            senderName = senderName,
            type = MessageType.QUOTE,
            text = cleanDesc,
            previewText = "Cotización: $formattedPrice - $cleanDesc",
            quoteAmount = amount,
            quoteItems = cleanItems.takeIf { it.isNotEmpty() },
            quoteStatus = QuoteStatus.PENDIENTE.key
        )
    }

    suspend fun sendImageMessage(
        order: ServiceOrder,
        senderRole: SenderRole,
        senderName: String,
        caption: String,
        base64Image: String
    ): Result<Unit> {
        val cleanCaption = caption.trim().ifBlank { "Foto adjunta" }.take(1000)
        if (base64Image.length > 450_000) {
            return Result.failure(IllegalArgumentException("La imagen excede el tamaño permitido."))
        }
        return sendMessageInternal(
            order = order,
            senderRole = senderRole,
            senderName = senderName,
            type = MessageType.IMAGE,
            text = cleanCaption,
            previewText = "Foto: $cleanCaption",
            imageData = base64Image
        )
    }

    suspend fun sendVideoMessage(
        order: ServiceOrder,
        senderRole: SenderRole,
        senderName: String,
        caption: String,
        videoBase64: String
    ): Result<Unit> {
        val cleanCaption = caption.trim().ifBlank { "Clip de video (máx. 6 seg)" }.take(1000)
        if (videoBase64.length > VideoMediaHelper.MAX_VIDEO_BASE64_LENGTH) {
            return Result.failure(
                IllegalArgumentException("El clip supera el límite de 750 KB. Graba un video más corto.")
            )
        }
        return sendMessageInternal(
            order = order,
            senderRole = senderRole,
            senderName = senderName,
            type = MessageType.VIDEO,
            text = cleanCaption,
            previewText = "🎥 Video: $cleanCaption",
            videoBase64 = videoBase64
        )
    }

    suspend fun sendVideoCallMessage(
        order: ServiceOrder,
        senderRole: SenderRole,
        senderName: String
    ): Result<String> {
        val cleanRoom = order.orderCode.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9\\-_]"), "")
            .ifBlank { order.documentId }
        val roomUrl = "https://jit.si/$cleanRoom"
        val sendResult = sendMessageInternal(
            order = order,
            senderRole = senderRole,
            senderName = senderName,
            type = MessageType.VIDEO_CALL,
            text = "Videollamada de diagnóstico en vivo — Sala ${order.orderCode}",
            previewText = "📹 Videollamada en vivo (${order.orderCode})",
            videoCallUrl = roomUrl
        )
        return sendResult.map { roomUrl }
    }

    suspend fun sendPaymentInfoMessage(
        order: ServiceOrder,
        senderName: String,
        paymentInfo: PaymentInfo
    ): Result<Unit> {
        val cleanBank = paymentInfo.bankName.trim().take(60)
        val cleanBeneficiary = paymentInfo.beneficiaryName.trim().take(80)
        val cleanClabe = paymentInfo.clabe.filter { it.isDigit() }.take(18)
        val cleanCard = paymentInfo.cardNumber.trim().take(24)
        if (cleanBank.isEmpty() || cleanBeneficiary.isEmpty() || (cleanClabe.length != 18 && cleanCard.length < 4)) {
            return Result.failure(IllegalStateException("Configura primero los datos bancarios en el Panel del Técnico."))
        }
        return sendMessageInternal(
            order = order,
            senderRole = SenderRole.TECH,
            senderName = senderName,
            type = MessageType.PAYMENT,
            text = "Datos para transferencia bancaria ($cleanBank)",
            previewText = "Datos de pago enviados ($cleanBank)",
            paymentBank = cleanBank,
            paymentBeneficiary = cleanBeneficiary,
            paymentClabe = cleanClabe.takeIf { it.isNotEmpty() },
            paymentCard = cleanCard.takeIf { it.isNotEmpty() }
        )
    }

    suspend fun updateQuoteStatus(
        order: ServiceOrder,
        messageId: String,
        status: QuoteStatus
    ): Result<Unit> {
        val docId = order.documentId
        val msgRef = db.collection("orders")
            .document(docId)
            .collection("messages")
            .document(messageId)
        return try {
            requireUserId()
            msgRef.update(mapOf("quoteStatus" to status.key)).await()

            val preview = when (status) {
                QuoteStatus.APROBADA -> "Cliente aprobó la cotización"
                QuoteStatus.RECHAZADA -> "Cliente rechazó la cotización"
                QuoteStatus.PENDIENTE -> "Cotización pendiente"
            }
            db.collection("orders").document(docId).update(
                mapOf(
                    "lastMessage" to preview,
                    "lastMessageSenderRole" to SenderRole.CLIENT.key,
                    "unreadByTech" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncMissingClientUidOnMessages(order: ServiceOrder) {
        val clientUid = order.clientUid ?: return
        val uid = auth.currentUser?.uid ?: return
        try {
            val snapshot = db.collection("orders")
                .document(order.documentId)
                .collection("messages")
                .whereEqualTo("technicianId", uid)
                .get()
                .await()
            for (doc in snapshot.documents) {
                if (doc.getString("clientUid").isNullOrBlank()) {
                    doc.reference.update("clientUid", clientUid).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort background backfill for pre-claim messages
        }
    }

    private suspend fun sendMessageInternal(
        order: ServiceOrder,
        senderRole: SenderRole,
        senderName: String,
        type: MessageType,
        text: String,
        previewText: String,
        quoteAmount: Double? = null,
        quoteItems: String? = null,
        quoteStatus: String? = null,
        imageData: String? = null,
        videoBase64: String? = null,
        videoCallUrl: String? = null,
        paymentBank: String? = null,
        paymentBeneficiary: String? = null,
        paymentClabe: String? = null,
        paymentCard: String? = null
    ): Result<Unit> {
        val docId = order.documentId
        val orderRef = db.collection("orders").document(docId)
        val msgRef = orderRef.collection("messages").document()
        return try {
            val uid = requireUserId()
            val safeName = senderName.trim().ifBlank {
                if (senderRole == SenderRole.TECH) "Técnico" else order.clientName
            }.take(80)

            val payload = mapOf(
                "orderId" to docId,
                "senderUid" to uid,
                "senderRole" to senderRole.key,
                "senderName" to safeName,
                "type" to type.key,
                "text" to text,
                "technicianId" to order.technicianId,
                "clientUid" to order.clientUid,
                "quoteAmount" to quoteAmount,
                "quoteItems" to quoteItems,
                "quoteStatus" to quoteStatus,
                "imageData" to imageData,
                "videoBase64" to videoBase64,
                "videoCallUrl" to videoCallUrl,
                "paymentBank" to paymentBank,
                "paymentBeneficiary" to paymentBeneficiary,
                "paymentClabe" to paymentClabe,
                "paymentCard" to paymentCard,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(payload).await()

            val unreadField = if (senderRole == SenderRole.TECH) "unreadByClient" else "unreadByTech"
            val clearOwnUnreadField = if (senderRole == SenderRole.TECH) "unreadByTech" else "unreadByClient"
            orderRef.update(
                mapOf(
                    "lastMessage" to previewText.take(300),
                    "lastMessageSenderRole" to senderRole.key,
                    unreadField to FieldValue.increment(1),
                    clearOwnUnreadField to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    private fun normalizeOrderCode(preferredCode: String?): String? {
        val trimmed = preferredCode?.trim()?.uppercase()
        return if (trimmed.isNullOrBlank()) null else trimmed
    }

    suspend fun generateUniqueOrderCode(): String {
        val firstDefault = db.collection("orders").document("ORD-101").get().await()
        if (!firstDefault.exists()) {
            return "ORD-101"
        }
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(8) {
            val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
            val code = "ORD-$suffix"
            if (!db.collection("orders").document(code).get().await().exists()) {
                return code
            }
        }
        return "ORD-${System.currentTimeMillis().toString().takeLast(6)}"
    }

    fun observeServiceCatalog(
        currentUserId: String,
        includeInactive: Boolean
    ): Flow<List<ServiceCatalogItem>> = flow {
        require(currentUserId.isNotBlank()) { "Usuario no autenticado." }
        emitAll(
            db.collection("services")
                .snapshots()
                .map { snapshot ->
                    val remoteItems = snapshot.toObjects(
                        ServiceCatalogItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.id }

                    val mergedDefaults = DefaultServiceCatalog.items.map { defItem ->
                        remoteItems[defItem.id] ?: defItem
                    }
                    val defaultIds = DefaultServiceCatalog.items.map { it.id }.toSet()
                    val customItems = remoteItems.values.filter { it.id !in defaultIds }

                    (mergedDefaults + customItems)
                        .filter { includeInactive || it.active }
                        .sortedWith(compareBy<ServiceCatalogItem> { it.sortOrder }.thenBy { it.title })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "services")
                    }
                    throw error
                }
        )
    }

    suspend fun saveServiceCatalogItem(item: ServiceCatalogItem): Result<Unit> {
        val docId = item.id.trim()
            .ifBlank { "svc_${System.currentTimeMillis()}" }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(64)
        val docRef = db.collection("services").document(docId)
        return try {
            requireUserId()
            val cleanTitle = item.title.trim().take(100)
            val cleanDesc = item.description.trim().take(300)
            val cleanCategory = item.category.trim().ifBlank { "General" }.take(40)
            val cleanTime = item.estimatedTime.trim().ifBlank { "1 - 2 hrs" }.take(40)
            require(cleanTitle.isNotEmpty()) { "Ingresa el nombre del servicio." }
            require(item.priceMxn in 0.0..10_000_000.0) { "Ingresa un precio válido en MXN." }

            val currency = NumberFormat.getCurrencyInstance(Locale("es", "MX"))
            val cleanPriceLabel = item.priceLabel.trim()
                .ifBlank { "${currency.format(item.priceMxn)} MXN" }
                .take(40)

            val payload = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "priceMxn" to item.priceMxn,
                "priceLabel" to cleanPriceLabel,
                "category" to cleanCategory,
                "estimatedTime" to cleanTime,
                "active" to item.active,
                "sortOrder" to item.sortOrder.coerceIn(0, 1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteServiceCatalogItem(serviceId: String): Result<Unit> {
        val cleanId = serviceId.trim()
        val docRef = db.collection("services").document(cleanId)
        return try {
            requireUserId()
            val isDefault = DefaultServiceCatalog.items.any { it.id == cleanId }
            if (isDefault) {
                val defaultItem = DefaultServiceCatalog.items.first { it.id == cleanId }
                return saveServiceCatalogItem(defaultItem.copy(active = false))
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePaymentInfo(currentUserId: String): Flow<PaymentInfo?> = flow {
        require(currentUserId.isNotBlank()) { "Usuario no autenticado." }
        val docRef = db.collection("settings").document("payment_info")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PaymentInfo::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePaymentInfo(
        bankName: String,
        beneficiaryName: String,
        clabe: String,
        cardNumber: String
    ): Result<Unit> {
        val docRef = db.collection("settings").document("payment_info")
        return try {
            val uid = requireUserId()
            val cleanBank = bankName.trim().take(60)
            val cleanBeneficiary = beneficiaryName.trim().take(80)
            val cleanClabe = clabe.filter { it.isDigit() }.take(18)
            val cleanCard = cardNumber.filter { it.isDigit() || it == ' ' }.trim().take(24)

            require(cleanBank.isNotEmpty()) { "Ingresa el nombre del banco." }
            require(cleanBeneficiary.isNotEmpty()) { "Ingresa el nombre del beneficiario." }
            require(cleanClabe.isEmpty() || cleanClabe.length == 18) {
                "La CLABE interbancaria debe tener exactamente 18 dígitos."
            }
            require(cleanClabe.length == 18 || cleanCard.length >= 4) {
                "Captura la CLABE (18 dígitos) o el número de tarjeta."
            }

            val payload = mapOf(
                "bankName" to cleanBank,
                "beneficiaryName" to cleanBeneficiary,
                "clabe" to cleanClabe,
                "cardNumber" to cleanCard,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        private val ORDER_CODE_REGEX = Regex("^[A-Z0-9\\-]+$")
        private val FORMAL_ORDER_CODE_REGEX = Regex("^ORD-[A-Z0-9\\-]+$")
    }
}
