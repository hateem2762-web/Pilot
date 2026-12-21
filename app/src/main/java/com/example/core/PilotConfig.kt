package com.example.core

/**
 * Single source of truth for app identity, wake word defaults, and branding constants.
 * Changing values here updates notifications, bubble labels, wake word defaults, and prompts.
 */
object PilotConfig {
    const val APP_NAME = "Pilot"
    const val DEFAULT_WAKE_WORD = "Hey Pilot"
    const val SLOGAN_TR = "Telefonu sen konuş, o kullansın."
    const val SLOGAN_EN = "You speak, your phone acts."

    // Notification IDs & channels
    const val CHANNEL_OVERLAY = "pilot_overlay_status"
    const val CHANNEL_CAPTURE = "pilot_screen_capture"
    const val NOTIF_ID_OVERLAY = 1001
    const val NOTIF_ID_CAPTURE = 1002

    // Frame-diff MediaProjection constraints (never screenshot-per-turn!)
    const val DEFAULT_CAPTURE_FPS = 1.5f
    const val BURST_CAPTURE_FPS = 2.0f
    const val FRAME_DIFF_THRESHOLD_PERCENT = 3.5f
    const val MAX_CAPTURE_DIMENSION_PX = 720

    // Synthetic vs user touch discrimination window
    const val SYNTHETIC_GESTURE_GRACE_MS = 380L

    // Available cursor color presets
    val CURSOR_COLORS = listOf(
        0xFF22D3EEL, // Gök Mavisi / Cyan
        0xFF38BDF8L, // Buz Mavisi / Sky
        0xFF10B981L, // Zümrüt / Emerald
        0xFFF59E0BL, // Kehribar / Amber
        0xFFF43F5EL  // Mercan / Coral
    )

    // Google Play Accessibility Policy disclosure justification text
    const val PLAY_ACCESSIBILITY_JUSTIFICATION =
        "Pilot uygulaması AccessibilityService API'sini yalnızca kullanıcının açık sesli " +
        "komutlarını yerine getirmek amacıyla kullanır:\n\n" +
        "1. Ekrandaki arayüz öğelerini (metin, rol, tıklanabilirlik, konum) hafif bir anlamsal " +
        "ağaç olarak okuyarak sesli komutları doğru hedefe yönlendirmek.\n" +
        "2. Kullanıcının istediği dokunma, kaydırma, yazma ve geri/ana ekran eylemlerini yürütmek.\n" +
        "3. Kullanıcı ekrana dokunduğu anda otomasyonu durdurmak (Dokun = Anında Durdur).\n" +
        "4. Şifre, kart numarası ve OTP alanlarını tespit edip yerel olarak maskelemek.\n\n" +
        "Bu servis asla izinsiz veri toplamaz, ekran içeriğini reklam/analiz için saklamaz ve " +
        "FLAG_SECURE korumalı ekranlardan (bankacılık vb.) uzak durur."

    // Common app name -> package mapping for reliable launch
    val KNOWN_APPS = mapOf(
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "tarayıcı" to "com.android.chrome",
        "spotify" to "com.spotify.music",
        "notlar" to "com.google.android.keep",
        "notes" to "com.google.android.keep",
        "keep" to "com.google.android.keep",
        "samsung notes" to "com.samsung.android.app.notes",
        "mesajlar" to "com.google.android.apps.messaging",
        "messages" to "com.google.android.apps.messaging",
        "gmail" to "com.google.android.gm",
        "e-posta" to "com.google.android.gm",
        "youtube" to "com.google.android.youtube",
        "haritalar" to "com.google.android.apps.maps",
        "maps" to "com.google.android.apps.maps",
        "ayarlar" to "com.android.settings",
        "settings" to "com.android.settings",
        "kamera" to "android.media.action.IMAGE_CAPTURE",
        "saat" to "com.google.android.deskclock",
        "pilot" to "com.aistudio.pilotvoice.kxmpzq"
    )
}
