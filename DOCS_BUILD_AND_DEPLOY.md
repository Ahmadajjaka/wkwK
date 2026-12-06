# MAMO ISLAM — Architecture, Build & Deployment Guide

**Brand:** MAMO  
**Management:** Ahmed Nawar Al-Mamo (`Mohammedmamo2003@gmail.com`)  
**Application ID:** `com.aistudio.mamoislam.k7m2nq`

---

## 1. Architecture Overview
MAMO ISLAM follows a clean MVVM + Repository + Hybrid Offline/Cloud architecture built natively in Kotlin and Jetpack Compose (Material 3):
- **Offline Storage (Room + DataStore + Internal Files):**
  - `MamoDatabase`: Caches 114 Surahs, Uthmani Ayahs + Tafsir al-Muyassar, verified Quran.com verse millisecond timings, 15+ reciters metadata, Prayer Times, and Hadith collections (`ara-bukhari`, `ara-muslim`, `ara-abudawud`, `ara-tirmidhi`, `ara-nasai`, `ara-ibnmajah`), plus `downloaded_audio` state for resumable MP3 downloads.
  - `UserPreferencesStore`: Persists Guest mode state, local Guest bookmarks/Adhkar, RTL Arabic/English language, Dark/Light theme, GPS/city coordinates, prayer calculation method, Asr school, Adhan schedule toggle, audio quality, and last playback/reading positions.
- **Cloud Persistence & Auth (Firebase) + Guest Access:**
  - **Google Sign-In** via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` & `GetGoogleIdOption`) for Cloud Sync, MAMO PRO, and Admin Dashboard.
  - **Guest Mode ("الدخول كضيف")**: Immediate local access to Quran, Audio Player, Prayer Times, Qibla, Adhkar, and Hadith stored offline via Room + DataStore, with zero unauthenticated Firestore writes and seamless upgrade to Google Sign-In at any time.
  - **Firebase App Check**: `DebugAppCheckProviderFactory` in debug builds, `RecaptchaAppCheckProviderFactory` in release builds (`configureAppCheck` called first in `MainActivity.onCreate`).
  - **Named Cloud Firestore Database**: `ai-studio-android-mamoisla-2fe901c4-4625-4bb2-a257-6e17fea74e75` configured in `res/values/firebase_applet_config.xml`.
  - **Server-Side Security Rules (`firestore.rules`)**: Enforces owner-only access on `/users/{uid}`, `/bookmarks`, `/adhkarProgress`; atomic single-use Pro code redemption; and strict server-side Admin privileges (`Mohammedmamo2003@gmail.com` with `email_verified == true` or `/admins/{uid}`).
- **MAMO AI (`MamoAiRepository` + Firebase Cloud Functions `mamoAiChat`):**
  - Android client sends authenticated requests (Firebase Auth ID token + App Check token) with zero API keys bundled in the APK to the Firebase Cloud Functions v2 backend (`functions/index.js`), which securely reads `GROQ_API_KEY` from Cloud Secret Manager and streams `openai/gpt-oss-120b` responses via Groq API with server-enforced Islamic scholarly guardrails.
- **Audio Engine (`QuranAudioPlaybackService` + `AudioDownloadManager`):**
  - AndroidX Media3 `ExoPlayer` + `MediaSessionService` (`foregroundServiceType="mediaPlayback"`), configured with `DefaultMediaNotificationProvider`, `C.WAKE_MODE_NETWORK`, audio focus handling, lock-screen controls, playback resumption, playback speed, single-Ayah/Surah/Queue repeat, sleep timer, and resumable `Range` HTTP downloads with `StatFs` storage verification.

---

## 2. Building & Generating APK / AAB
1. Verify Kotlin & Compose compilation:
   ```bash
   gradle :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
2. Run Unit, Robolectric, and Firestore Security Rule tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
3. Release build (configure `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` in your CI/environment, or export from AI Studio):
   ```bash
   gradle :app:bundleRelease
   ```

---

## 3. Firebase Setup, Rules & Cloud Functions Deployment
- `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are provisioned for project `gen-lang-client-0674523557`.
- Security rules live in `firestore.rules` and schema blueprint in `firebase-blueprint.json`.
- Always deploy rules changes via the Firebase CLI or AI Studio deployment pipeline:
  ```bash
  firebase deploy --only firestore:rules
  ```
- Deploy the secure MAMO AI Cloud Function backend and configure `GROQ_API_KEY` in Google Cloud Secret Manager (never stored in the Android APK):
  ```bash
  cd functions && npm install && cd ..
  firebase functions:secrets:set GROQ_API_KEY
  firebase deploy --only functions
  ```

---

## 4. Admin Dashboard Usage (أحمد نوار المامو)
1. Sign in with the verified Admin Google account (`Mohammedmamo2003@gmail.com`).
2. Open **لوحة تحكم الإدارة** from the Home screen or the More tab.
3. Available server-enforced modules:
   - **Overview:** User counts, MAMO PRO subscribers, Admin reciters/tracks, and telemetry logs.
   - **Users & Pro Codes:** Grant/revoke MAMO PRO directly for any user, and generate single-use activation codes (e.g. `MAMO-PRO-2026`).
   - **Quran Audio Management:** Add new reciters or individual Surah tracks with Riwayah, category, quality (`128/64/32 kbps`), license source verification, image URL, and live **HTTP HEAD** reachability testing before publishing.
   - **CMS, Announcements & Versions:** Publish verified Islamic articles (`prophets`, `seerah`, `ruqyah`, `ramadan`), send active announcements, and manage app version codes & maintenance mode.
