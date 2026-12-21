# Pilot — Sesli Ekran Kontrol Asistanı

**"Telefonu sen konuş, o kullansın."**

Pilot; ekranı anlamsal Erişilebilirlik ağacı (`AccessibilityService`) ve isteğe bağlı düşük FPS fark-tabanlı `MediaProjection` akışı ile canlı takip eden, Firebase AI Logic (Gemini) ve Cloud Firestore destekli bir Android asistan uygulamasıdır.

## Özellikler
- **Firebase Entegrasyonu:** Firebase AI Logic (Gemini), Firebase App Check, Google Sign-In (`CredentialManager`) ve Cloud Firestore (kullanıcıya özel güvenli senkronizasyon).
- **Kayan Baloncuk ve Görsel İmleç:** `SYSTEM_ALERT_WINDOW` ile sürüklenebilir baloncuk, sanal imleç, dokunma halkası, kaydırma oku, vurgu çerçevesi ve serbest çizim modu.
- **Güvenlik ve Onay Katmanı:** Mesaj gönderme, ödeme, silme, hesap değiştirme ve izin verme öncesi zorunlu kullanıcı onayı. Şifre, OTP ve kart alanları yerel olarak maskelenir.
- **Dokun = Anında Durdur:** Kullanıcı ekrana dokunduğu anda otomasyon durdurulur ve *"Devam edeyim mi?"* sorusu gösterilir.
- **Dil Desteği:** Türkçe (birincil) ve İngilizce (ikincil), Ayarlar ekranından anlık değiştirilebilir.

---

## GitHub Actions ile APK Oluşturma

Bu depo `.github/workflows/android-apk.yml` iş akışıyla otomatik APK derlemesine hazırdır.

1. Bu projeyi AI Studio üzerindeki **GitHub** butonuyla deponuza aktarın (push edin).
2. GitHub deponuzda **Actions** sekmesine gidin.
3. **`Android APK Build`** iş akışı her `main` push işleminde otomatik çalışır veya **Run workflow** ile manuel başlatabilirsiniz.
4. İşlem tamamlandığında sayfanın altındaki **Artifacts** bölümünden **`pilot-debug-apk`** dosyasını indirip telefonunuza kurabilirsiniz.

### İsteğe Bağlı: GitHub Secrets (İmzalı Release APK & Firebase)
GitHub → **Settings → Secrets and variables → Actions** altına ekleyebilirsiniz:
- `GOOGLE_SERVICES_JSON_BASE64`: `app/google-services.json` depoda yoksa Base64 hali.
- `RELEASE_KEYSTORE_BASE64`: `.jks` imza dosyasının Base64 hali.
- `RELEASE_STORE_PASSWORD`: Keystore şifresi.
- `RELEASE_KEY_PASSWORD`: Anahtar (alias: `upload`) şifresi.

Release secret'ları tanımlandığında **`pilot-release-apk`** artifact'ı da otomatik üretilir.

---

## Notlar
- `FLAG_SECURE` korumalı ekranlar (bankacılık uygulamaları vb.) Android güvenliği gereği görüntülenemez.
- Yerel Firestore güvenlik kuralı testleri için:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
