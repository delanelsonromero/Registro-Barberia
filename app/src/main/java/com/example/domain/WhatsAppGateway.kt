package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class WhatsAppMessageKind(val label: String) {
    CONFIRMATION("Confirmación de turno"),
    CANCELLATION("Aviso de cancelación"),
    REMINDER("Recordatorio de turno"),
    RATING("Invitación a calificar"),
    MANUAL("Mensaje personalizado")
}

data class PendingWhatsAppDispatch(
    val appointmentId: Long?,
    val clientId: Long?,
    val clientName: String,
    val phoneNumber: String,
    val messageKind: WhatsAppMessageKind,
    val preparedMessage: String
)

/**
 * Abstraction designed so a future WhatsApp Business API backend provider can replace
 * or complement the wa.me deep-link launcher without touching ViewModels or UI.
 */
interface WhatsAppMessagingGateway {
    fun buildWaMeUri(rawPhone: String, message: String): Uri?
    fun launchExternalWhatsApp(context: Context, rawPhone: String, message: String): Result<Unit>
}

class WaMeWhatsAppGateway : WhatsAppMessagingGateway {

    override fun buildWaMeUri(rawPhone: String, message: String): Uri? {
        val normalized = normalizePhoneForWaMe(rawPhone)
        if (normalized.length < 8) return null
        val encoded = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
        return Uri.parse("https://wa.me/$normalized?text=$encoded")
    }

    override fun launchExternalWhatsApp(
        context: Context,
        rawPhone: String,
        message: String
    ): Result<Unit> {
        val uri = buildWaMeUri(rawPhone, message)
            ?: return Result.failure(IllegalArgumentException("Número de WhatsApp inválido."))
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "No se pudo abrir WhatsApp o el navegador en este dispositivo.",
                    e
                )
            )
        }
    }

    companion object {
        fun normalizePhoneForWaMe(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (digits.isEmpty()) return ""
            return when {
                digits.startsWith("549") -> digits
                digits.startsWith("54") && digits.length >= 11 -> digits
                digits.startsWith("0") && digits.length >= 10 -> "549${digits.drop(1)}"
                digits.length == 10 -> "549$digits"
                else -> digits
            }
        }

        fun normalizePhoneForStorage(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (digits.isEmpty()) return ""
            return when {
                digits.startsWith("549") && digits.length > 10 -> digits.takeLast(10)
                digits.startsWith("54") && digits.length > 10 -> digits.takeLast(10)
                digits.startsWith("0") && digits.length > 10 -> digits.drop(1).takeLast(10)
                else -> digits
            }
        }
    }
}

object WhatsAppTemplates {
    val DEFAULT_CONFIRMATION = """
¡Hola, [NOMBRE]! 💈

Tu turno en [NOMBRE DE LA BARBERÍA] ha sido registrado correctamente.

📅 Fecha: [FECHA]
🕒 Hora: [HORA]
✂️ Servicio: [SERVICIO]

¡Te esperamos!
    """.trimIndent()

    val DEFAULT_CANCELLATION = """
Hola, [NOMBRE].

Te informamos que tu turno del día [FECHA] a las [HORA] ha sido cancelado.

Si deseas reservar otro horario, puedes comunicarte con nosotros.

¡Gracias por avisarnos!
    """.trimIndent()

    val DEFAULT_REMINDER = """
¡Hola, [NOMBRE]! 👋

Te recordamos tu turno en [NOMBRE DE LA BARBERÍA]:

📅 Fecha: [FECHA]
🕒 Hora: [HORA] hs
✂️ Servicio: [SERVICIO]

Si necesitás reprogramar, avisanos con anticipación. ¡Nos vemos!
    """.trimIndent()

    val DEFAULT_RATING = """
¡Gracias por visitarnos, [NOMBRE]! 💈

Tu opinión nos ayuda a mejorar cada día. Calificá tu atención de [SERVICIO] ([FECHA]) con un toque en este enlace único:

[LINK_CALIFICACION]

¡Te esperamos pronto en [NOMBRE DE LA BARBERÍA]!
    """.trimIndent()

    fun render(
        template: String,
        clientName: String,
        shopName: String,
        dateDisplay: String = "",
        timeDisplay: String = "",
        serviceName: String = "",
        ratingLink: String = ""
    ): String {
        return template
            .replace("[NOMBRE]", clientName)
            .replace("[NOMBRE DE LA BARBERÍA]", shopName)
            .replace("[BARBERIA]", shopName)
            .replace("[FECHA]", dateDisplay)
            .replace("[HORA]", timeDisplay)
            .replace("[SERVICIO]", serviceName)
            .replace("[LINK_CALIFICACION]", ratingLink)
    }

    fun buildRatingDeepLink(token: String): String = "barberia://calificar/$token"
}
