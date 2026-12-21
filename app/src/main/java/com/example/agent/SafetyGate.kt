package com.example.agent

import com.example.core.ActionRisk
import com.example.core.ConfirmationLevel
import com.example.core.PilotPreferences
import com.example.core.PilotToolCall

/**
 * Mandatory security checkpoint between Gemini tool proposals and ActionExecutor.
 * The model can never bypass this layer to execute critical actions or read/write sensitive fields.
 */
class SafetyGate {

    private val visualOnlyTools = setOf(
        "draw_highlight",
        "move_cursor",
        "show_swipe_path",
        "show_step_list",
        "read_screen",
        "wait_for"
    )

    private val criticalKeywords = listOf(
        "gönder", "send", "whatsapp", "e-posta", "email", "mail", "sms", "mesaj",
        "öde", "ödeme", "pay", "satın al", "buy", "purchase", "kart", "sipariş",
        "sil", "delete", "remove", "kaldır", "hesap", "izin ver", "allow permission",
        "ara", "call", "paylaş", "share", "dosya gönder", "havale", "transfer"
    )

    private val sensitiveFieldKeywords = listOf(
        "şifre", "password", "parola", "otp", "doğrulama kodu", "cvv", "cvc",
        "kart numarası", "card number", "iban", "pin"
    )

    fun evaluateRisk(
        call: PilotToolCall,
        targetPackage: String,
        sensitiveFieldPresent: Boolean,
        prefs: PilotPreferences
    ): Pair<ActionRisk, String> {
        val tool = call.tool.lowercase()
        val contextText = "${call.label} ${call.text} ${call.confirmationMessage} ${call.appName}".lowercase()

        // 1. Visual feedback & read tools never require confirmation.
        if (tool in visualOnlyTools) {
            return ActionRisk.VISUAL_ONLY to "Görsel geri bildirim / salt okunur işlem"
        }

        // 2. Hard block typing/entering into sensitive fields (password, OTP, card number).
        if (tool == "type_text" && (sensitiveFieldPresent || sensitiveFieldKeywords.any { it in contextText })) {
            return ActionRisk.BLOCKED_SENSITIVE to
                "Şifre, OTP veya kart alanı algılandı. Güvenliğiniz için bu bilgiyi sizin girmeniz gerekir."
        }

        // 3. Explicit model confirmation request.
        if (tool == "ask_user_confirmation") {
            return ActionRisk.CRITICAL to call.confirmationMessage.ifBlank {
                "Kritik işlem için açık kullanıcı onayı gerekiyor."
            }
        }

        // 4. Detect critical actions via keyword & semantic intent.
        val isCriticalAction = criticalKeywords.any { it in contextText } ||
            (tool == "tap" && (contextText.contains("gönder") || contextText.contains("sil") || contextText.contains("satın")))

        val isPaymentOrDeletion = listOf("öde", "satın al", "kart", "sil", "delete", "havale", "transfer", "hesap")
            .any { it in contextText }

        if (isCriticalAction) {
            // Payment/deletion/account changes ALWAYS ask regardless of trusted apps!
            if (isPaymentOrDeletion) {
                return ActionRisk.CRITICAL to "Ödeme, silme veya hesap işlemi açık onay gerektirir."
            }
            if (prefs.confirmationLevel == ConfirmationLevel.TRUSTED_APPS_SKIP &&
                targetPackage in prefs.trustedApps
            ) {
                return ActionRisk.LOW to "Güvenilir uygulama listesinde izin verildi."
            }
            return ActionRisk.CRITICAL to "Kritik eylem (mesaj/arama/paylaşım/izin) açık onay gerektirir."
        }

        // 5. Confirmation level: ALWAYS_ASK prompts even for navigation actions.
        if (prefs.confirmationLevel == ConfirmationLevel.ALWAYS_ASK &&
            tool !in setOf("finish_task", "take_screenshot")
        ) {
            return ActionRisk.CRITICAL to "Onay seviyesi 'Her zaman sor' olarak ayarlandı."
        }

        return ActionRisk.LOW to "Standart güvenli işlem"
    }
}
