package com.example.agent

import com.example.core.PilotConfig
import com.example.core.PilotToolCall

/**
 * Lightweight on-device fallback parser used when network connectivity is unavailable
 * for instant basic commands (open app, back, home, screenshot).
 */
object OfflineCommandParser {

    fun parseSimpleCommand(command: String): List<PilotToolCall>? {
        val lower = command.trim().lowercase()
        val calls = mutableListOf<PilotToolCall>()

        if (lower.contains("geri") || lower == "back") {
            calls.add(PilotToolCall(tool = "back", label = "Geri git"))
        }
        if (lower.contains("ana ekran") || lower == "home") {
            calls.add(PilotToolCall(tool = "home", label = "Ana ekrana dön"))
        }
        if (lower.contains("ekran görüntüsü") || lower.contains("ekran fotoğrafı") || lower.contains("screenshot")) {
            calls.add(
                PilotToolCall(
                    tool = "take_screenshot",
                    label = "Ekran görüntüsü al",
                    saveToGallery = true
                )
            )
        }

        PilotConfig.KNOWN_APPS.keys.forEach { key ->
            if (lower.contains(key) && (lower.contains("aç") || lower.contains("gir") || lower.contains("open"))) {
                calls.add(PilotToolCall(tool = "open_app", appName = key, label = "${key.replaceFirstChar { it.uppercase() }} uygulamasını aç"))
            }
        }

        if (calls.isEmpty()) return null
        calls.add(
            PilotToolCall(
                tool = "finish_task",
                summary = "Çevrimdışı modda temel komut tamamlandı."
            )
        )
        return calls
    }
}
