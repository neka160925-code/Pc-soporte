package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

const val TECH_MASTER_CODE = "SoporteGL"
const val SHOP_ADMIN_EMAIL = "gh.toluca@integritymexico.com"
const val WORKSHOP_INQUIRY_TECH_ID = "WORKSHOP"

enum class ServiceStatus(
    val key: String,
    val label: String,
    val shortLabel: String,
    val stepIndex: Int
) {
    EN_DIAGNOSTICO("EN_DIAGNOSTICO", "En Diagnóstico", "Diagnóstico", 0),
    EN_REPARACION("EN_REPARACION", "En Reparación", "Reparación", 1),
    ESPERANDO_REFACCION("ESPERANDO_REFACCION", "Esperando Refacción", "Refacción", 2),
    LISTO_PARA_ENTREGA("LISTO_PARA_ENTREGA", "Listo para Entrega", "Listo", 3);

    companion object {
        fun fromKey(raw: String?): ServiceStatus {
            return entries.firstOrNull { it.key == raw } ?: EN_DIAGNOSTICO
        }
    }
}

enum class SenderRole(val key: String) {
    TECH("TECH"),
    CLIENT("CLIENT");

    companion object {
        fun fromKey(raw: String?): SenderRole {
            return entries.firstOrNull { it.key == raw } ?: CLIENT
        }
    }
}

enum class MessageType(val key: String) {
    TEXT("TEXT"),
    QUOTE("QUOTE"),
    IMAGE("IMAGE"),
    VIDEO("VIDEO"),
    VIDEO_CALL("VIDEO_CALL"),
    PAYMENT("PAYMENT");

    companion object {
        fun fromKey(raw: String?): MessageType {
            return entries.firstOrNull { it.key == raw } ?: TEXT
        }
    }
}

enum class QuoteStatus(val key: String, val label: String) {
    PENDIENTE("PENDIENTE", "Pendiente de aprobación"),
    APROBADA("APROBADA", "Cotización aprobada"),
    RECHAZADA("RECHAZADA", "Cotización rechazada");

    companion object {
        fun fromKey(raw: String?): QuoteStatus {
            return entries.firstOrNull { it.key == raw } ?: PENDIENTE
        }
    }
}

data class ReceptionChecklist(
    val hasCharger: Boolean = false,
    val powersOn: Boolean = false,
    val screenIntact: Boolean = false,
    val casingComplete: Boolean = false,
    val physicalNotes: String = "",
    val clientSignatureData: String? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceOrder(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val technicianId: String = "",
    val clientUid: String? = null,
    val clientName: String = "",
    val deviceModel: String = "",
    val issueDescription: String? = null,
    val finalPrice: Double? = null,
    val hasCharger: Boolean = false,
    val powersOn: Boolean = false,
    val screenIntact: Boolean = false,
    val casingComplete: Boolean = false,
    val physicalNotes: String? = null,
    val clientSignatureData: String? = null,
    @ServerTimestamp val signedAt: Timestamp? = null,
    val serviceStatus: String = ServiceStatus.EN_DIAGNOSTICO.key,
    val lastMessage: String = "",
    val lastMessageSenderRole: String = SenderRole.TECH.key,
    val unreadByTech: Long = 0L,
    val unreadByClient: Long = 0L,
    @get:PropertyName("isInquiry")
    val isInquiry: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ServiceStatus
        get() = ServiceStatus.fromKey(serviceStatus)

    val hasClientSignature: Boolean
        get() = !clientSignatureData.isNullOrBlank()

    val documentId: String
        get() = id.ifBlank { orderCode }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val senderUid: String = "",
    val senderRole: String = SenderRole.TECH.key,
    val senderName: String = "",
    val type: String = MessageType.TEXT.key,
    val text: String = "",
    val technicianId: String = "",
    val clientUid: String? = null,
    val quoteAmount: Double? = null,
    val quoteItems: String? = null,
    val quoteStatus: String? = null,
    val imageData: String? = null,
    val videoBase64: String? = null,
    val videoCallUrl: String? = null,
    val paymentBank: String? = null,
    val paymentBeneficiary: String? = null,
    val paymentClabe: String? = null,
    val paymentCard: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val messageType: MessageType
        get() = MessageType.fromKey(type)

    val roleEnum: SenderRole
        get() = SenderRole.fromKey(senderRole)

    val quoteStatusEnum: QuoteStatus
        get() = QuoteStatus.fromKey(quoteStatus)
}

@Keep
@IgnoreExtraProperties
data class PaymentInfo(
    @DocumentId val id: String = "",
    val bankName: String = "",
    val beneficiaryName: String = "",
    val clabe: String = "",
    val cardNumber: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasCompleteBankDetails(): Boolean {
        return bankName.isNotBlank() &&
            beneficiaryName.isNotBlank() &&
            (clabe.length == 18 || cardNumber.length >= 4)
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceCatalogItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val priceMxn: Double = 0.0,
    val priceLabel: String = "",
    val category: String = "General",
    val estimatedTime: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object DefaultServiceCatalog {
    val items: List<ServiceCatalogItem> = listOf(
        ServiceCatalogItem(
            id = "svc_mantenimiento",
            title = "Mantenimiento Preventivo / Limpieza interna",
            description = "Limpieza profunda de polvo, cambio de pasta térmica de alto rendimiento y revisión de ventiladores.",
            priceMxn = 550.0,
            priceLabel = "$550 MXN",
            category = "Mantenimiento",
            estimatedTime = "1 - 2 hrs",
            active = true,
            sortOrder = 0
        ),
        ServiceCatalogItem(
            id = "svc_formateo",
            title = "Formateo e Instalación de Windows + Office",
            description = "Respaldo básico, instalación limpia de Windows actualizado, controladores oficiales y paquetería Office.",
            priceMxn = 650.0,
            priceLabel = "$650 MXN",
            category = "Software",
            estimatedTime = "2 - 3 hrs",
            active = true,
            sortOrder = 1
        ),
        ServiceCatalogItem(
            id = "svc_ssd_ram",
            title = "Cambio a SSD / Ampliación de RAM",
            description = "Instalación física, clonación de sistema o instalación limpia y optimización de arranque ultrarrápido.",
            priceMxn = 450.0,
            priceLabel = "Desde $450 MXN",
            category = "Hardware",
            estimatedTime = "1 - 2 hrs",
            active = true,
            sortOrder = 2
        ),
        ServiceCatalogItem(
            id = "svc_diagnostico",
            title = "Diagnóstico General",
            description = "Revisión técnica de hardware, temperaturas, batería, almacenamiento y fallas de encendido o video.",
            priceMxn = 250.0,
            priceLabel = "$250 MXN",
            category = "Diagnóstico",
            estimatedTime = "30 - 60 min",
            active = true,
            sortOrder = 3
        ),
        ServiceCatalogItem(
            id = "svc_optimizacion",
            title = "Eliminación de Virus / Optimización",
            description = "Limpieza profunda de malware, programas innecesarios, ajuste de inicio y mejora de velocidad sin borrar datos.",
            priceMxn = 400.0,
            priceLabel = "$400 MXN",
            category = "Optimización",
            estimatedTime = "1 - 2 hrs",
            active = true,
            sortOrder = 4
        ),
        ServiceCatalogItem(
            id = "svc_pantalla_teclado",
            title = "Reparación de Pantalla / Teclado",
            description = "Evaluación y reemplazo profesional de display, bisagras o teclado en laptops (mano de obra base).",
            priceMxn = 700.0,
            priceLabel = "Desde $700 MXN",
            category = "Reparación",
            estimatedTime = "Según refacción",
            active = true,
            sortOrder = 5
        )
    )
}

data class SavedClientChat(
    val orderCode: String,
    val documentId: String = orderCode,
    val deviceModel: String,
    val lastMessage: String,
    val isInquiry: Boolean = false,
    val serviceStatus: String = ServiceStatus.EN_DIAGNOSTICO.key,
    val updatedAtMillis: Long = 0L
)

fun ServiceOrder.toSavedClientChat(): SavedClientChat {
    val tsMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis()
    return SavedClientChat(
        orderCode = orderCode,
        documentId = documentId,
        deviceModel = deviceModel,
        lastMessage = lastMessage.ifBlank { issueDescription.orEmpty() },
        isInquiry = isInquiry || orderCode.startsWith("CONS-", ignoreCase = true),
        serviceStatus = serviceStatus,
        updatedAtMillis = tsMillis
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
