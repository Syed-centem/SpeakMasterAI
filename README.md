# SpeakMaster AI

Cross-platform **Kotlin Multiplatform (KMP) + Compose Multiplatform** AI Voice Coaching & Technical Mock Interview Studio targeting **Android** (`minSdk 26`, `targetSdk 35`) and **Windows Desktop**.

## Personas
1. **Prof. Evelyn Vance — Senior English Professor & Global Fluency Coach:** Real-time spoken English coaching with a 1.5s Smart VAD pause threshold, Gentle Human Correction Flow, color-coded Live Diff Cards, phonetic syllable breakdowns, `0.75x`/`1.0x` playback, 570+ high-frequency phrases, Topic of the Day, Shadowing, and Roleplay Scenarios.
2. **Alex Mercer — Principal SDE & Engineering Manager:** Adaptive mock interviews for **Java Full Stack** and **SDE** roles across Core Java & JVM, Spring Boot & Microservices, Databases & SQL, React & Web, DSA & System Design, and STAR Behavioral, delivering 4-part evaluations and spoken 10/10 model answers.

## Build Commands
```bash
# Android Debug APK
./gradlew :composeApp:assembleDebug

# Windows Desktop Executable & MSI Installer
./gradlew :composeApp:compileKotlinDesktop
./gradlew :composeApp:createDistributable
./gradlew :composeApp:packageMsi
```
