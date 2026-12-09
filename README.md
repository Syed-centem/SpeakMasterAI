# SpeakMaster AI

Cross-platform **Kotlin Multiplatform (KMP) + Compose Multiplatform** AI Voice Coaching & Technical Mock Interview Studio targeting **Android** (`minSdk 26`, `targetSdk 35`) and **Windows Desktop**.

## Mobile App Screenshots (Android APK)

| Live Studio (Home) | Live Voice Call & Diff Card | English Fluency Academy (569 Phrases) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01-live-studio.png" width="260" alt="Live Studio Home"/> | <img src="docs/screenshots/02-live-call.png" width="260" alt="Live Call & Neural Waveform Orb"/> | <img src="docs/screenshots/03-english-academy.png" width="260" alt="English Fluency Academy"/> |

| Java & SDE Interview Prep | Progress & Exact-Time Scheduler | Encrypted API Setup & Test |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04-tech-interview.png" width="260" alt="Java Full Stack & SDE Interview Prep"/> | <img src="docs/screenshots/05-progress-schedule.png" width="260" alt="Progress & Scheduled Calls"/> | <img src="docs/screenshots/06-api-setup.png" width="260" alt="API Setup & Connection Test"/> |

## Two Real-Time AI Voice Personas
1. **Prof. Evelyn Vance — Senior English Professor & Global Fluency Coach:** Real-time spoken English coaching with a 1.5s Smart VAD pause threshold, Gentle Human Correction Flow, color-coded Live Diff Cards (`Red` Grammar Fix, `Amber` Filler/Clunky Phrasing, `Cyan` Native Upgrade), phonetic syllable breakdowns, `0.75x`/`1.0x` playback, **569 curated phrases**, Topic of the Day, Shadowing, and Roleplay Scenarios.
2. **Alex Mercer — Principal SDE & Engineering Manager:** Adaptive mock interviews for **Java Full Stack** and **SDE** roles across Core Java & JVM, Spring Boot & Microservices, Databases & SQL, React & Web, DSA & System Design, and STAR Behavioral, delivering 4-part evaluations and spoken 10/10 model answers.

## Tech Stack
- **UI & Architecture:** Compose Multiplatform (Material 3, *Midnight Aurora Studio* theme), MVVM + Clean Architecture (`StateFlow`), Koin Multiplatform.
- **Database & Security:** SQLDelight (offline curriculum, phrase bank, mistake log, interview vault, schedules) + Multiplatform Settings (`EncryptedSharedPreferences` on Android, AES-256-GCM store on Windows).
- **Dual Real-Time Voice Pipeline:**
  1. **Primary Audio-to-Audio:** Gemini Multimodal Live API (`gemini-2.5-flash` via Ktor `OkHttp` WebSocket) + raw 16kHz/24kHz PCM capture & playback with barge-in support.
  2. **Deep Speech & Pronunciation Analyzer:** Deepgram Nova-3 STT (word confidence + filler detection) + Gemini 2.5 Flash structured JSON analysis + ElevenLabs / Deepgram Aura TTS.
- **Exact-Time Auto-Start Call Scheduler (`expect`/`actual`):**
  - **Android:** `AlarmManager.setAlarmClock()`, `BOOT_COMPLETED` receiver, typed `ForegroundService` (`microphone|mediaPlayback`), and full-screen lock-screen `IncomingCallActivity` with Auto-Answer Hands-Free mode.
  - **Windows Desktop:** Persistent System Tray daemon, exact coroutine alarm loop, optional `schtasks.exe` startup registration, and always-on-top incoming call popup.

## Build Commands
```bash
# Android Debug APK
./gradlew :composeApp:assembleDebug

# Windows Desktop Executable & MSI Installer
./gradlew :composeApp:compileKotlinDesktop
./gradlew :composeApp:createDistributable
./gradlew :composeApp:packageMsi
```
