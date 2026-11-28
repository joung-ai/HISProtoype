# NeuroHIS — Hospital Information System (Tablet Prototype)

An offline-first Android tablet app for clinicians: an infinite clinical canvas (typing + stylus), an AI sidebar with safety alerts and ICD-10 suggestions, biometric note signing, and PhilHealth CF4 claims. It syncs to a Node.js backend in [`backend/`](backend/).

- **Android app:** Kotlin, Jetpack Compose (Material 3), Hilt, Room + SQLCipher, WorkManager, Retrofit, ML Kit Digital Ink, plus native C++ (NDK/CMake) for low-latency canvas rendering.
- **Backend:** Node.js + Express + SQLite.

---

## 1. Prerequisites

Install these **before** opening the project.

| Tool | Version | Where to get it |
|---|---|---|
| Android Studio | Narwhal 3 Feature Drop (2025.1.3) or newer — needed for AGP 8.13 | https://developer.android.com/studio |
| Android SDK Platform | API **36** | Android Studio → *Settings → Languages & Frameworks → Android SDK → SDK Platforms* |
| NDK (Side by side) | **26.1.10909125** (exact version) | *SDK Tools* tab → tick **Show Package Details** → *NDK (Side by side)* |
| CMake | **3.22.1** | *SDK Tools* tab → *CMake* |
| JDK for Gradle | **21** (downloaded automatically, see below) | — |
| Node.js *(backend only)* | 18 or newer | https://nodejs.org |
| Git | any recent version | https://git-scm.com |

> **About the JDK:** `gradle/gradle-daemon-jvm.properties` pins the Gradle daemon to JetBrains JDK 21. If it isn't installed, Gradle downloads it for you (via the foojay resolver in `settings.gradle.kts`). Don't point Gradle at **JDK 25**: Gradle 8.13 can't run on it and fails with the error `What went wrong: 25.0.4`.

---

## 2. Clone and open

```bash
git clone https://github.com/joung-ai/HISProtoype.git
```

1. In Android Studio: **File → Open** → select the cloned folder.
2. Let the first **Gradle sync** finish. It downloads dependencies and may download JDK 21, so it can take several minutes.
3. If sync says the NDK or CMake is missing, install the exact versions from the table above and sync again.

---

## 3. Files you must create locally (not in Git)

These files are **ignored by Git on purpose**: they hold machine-specific paths or secrets. Every developer creates their own.

### `local.properties` (project root) — required

Android Studio usually creates this on first sync. If it's missing, create it:

```properties
# Path to YOUR Android SDK (escape backslashes and colons on Windows)
sdk.dir=C\:\\Users\\<your-windows-user>\\AppData\\Local\\Android\\Sdk

# Optional: base URL of the external ICD-10 lookup API.
# If omitted, the app builds and runs, but online ICD-10 lookups won't work.
icd10.api.base.url=https://your-icd10-api.example.com/
```

### `keystore.properties` (project root) — only for **release** builds

Debug builds don't need it. To build a signed release (`assembleRelease`):

```properties
storeFile=C:/path/to/your-release-key.jks
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

> Never commit `keystore.properties` or `.jks` files. Share them with teammates privately.

### `.idea/` folder

This isn't tracked either. Android Studio regenerates it when you open the project.

---

## 4. Run the Android app

1. Use a **tablet** emulator or device (the UI is designed for tablets; landscape is best). Minimum Android version: **Android 9 (API 28)**.
2. Select the **app** run configuration → **Run ▶**.

Supported ABIs: `arm64-v8a`, `armeabi-v7a`, `x86_64` (use an x86_64 or arm64 emulator image).

To use biometric note signing on an emulator, first enroll a fingerprint in the emulator's **Settings → Security**, then use *Extended controls → Fingerprint* to simulate a touch.

---

## 5. Run the backend (optional, for sync and login)

```bash
cd backend
npm install
npm start          # or: npm run dev   (auto-reload with nodemon)
```

The server runs at `http://localhost:3000` (API base `http://localhost:3000/api/v1`). It creates `backend/neurohis.db` (SQLite) on first start. That file is Git-ignored.

**Demo accounts**

| Username | Password | Role |
|---|---|---|
| `doctor` | `password123` | ATTENDING |
| `nurse` | `password123` | RN |

**Environment variables (optional)**

| Variable | Default | Notes |
|---|---|---|
| `PORT` | `3000` | |
| `JWT_SECRET` | built-in dev value | **Set a real secret for anything beyond local testing.** |

See [`backend/README.md`](backend/README.md) and [`API_CONTRACT.md`](API_CONTRACT.md) for the endpoints.

### Connecting the app to the backend

The app's server URL is set in `app/src/main/java/com/neurohis/di/NetworkModule.kt`:

```kotlin
private const val HIS_SYSTEM_BASE_URL = "http://localhost:3000/api/v1/"
```

`localhost` on a phone or emulator means the device itself, not your PC. Pick one option:

- **Emulator:** change it to `http://10.0.2.2:3000/api/v1/`
- **Emulator or USB device:** keep `localhost` and run `adb reverse tcp:3000 tcp:3000`
- **Wi-Fi device:** use your PC's LAN IP, e.g. `http://192.168.1.20:3000/api/v1/`

> ⚠️ **Known issue — plain HTTP is blocked.** The backend uses `http://`, and Android 9+ blocks unencrypted (cleartext) traffic by default. The app doesn't yet include a network security config that allows it, so backend calls fail until you add one. For local development only, add a `res/xml/network_security_config.xml` that permits cleartext to your dev host and reference it from `<application android:networkSecurityConfig="@xml/network_security_config">` in `AndroidManifest.xml`. Don't ship that to production; use HTTPS.

---

## 6. Troubleshooting

| Symptom | Fix |
|---|---|
| `SDK location not found` | Create `local.properties` with your `sdk.dir` (see section 3). |
| `NDK not configured` / `CMake 3.22.1 was not found` | Install the exact NDK and CMake versions from section 1. |
| `What went wrong: 25.0.4` when running `gradlew` from a terminal | Your `JAVA_HOME` points to JDK 25. Point it to a JDK 21 (for example Android Studio's bundled `jbr`, if it's 21), or build from inside Android Studio. |
| `The supplied javaHome seems to be invalid` | A stale Gradle daemon entry points at a deleted JDK. Close Android Studio, delete `%USERPROFILE%\.gradle\daemon\<gradle-version>`, and sync again. |
| Release build fails on signing | Create `keystore.properties` (section 3), or build the **debug** variant. |
| App can't reach the backend | See *Connecting the app to the backend* and the cleartext known issue above. |

---

## 7. Project layout

```
app/                         Android app
  src/main/java/com/neurohis/  Kotlin sources (ui/, data/, di/, security/, philhealth/, ...)
  src/main/cpp/                Native canvas renderer (CMake)
  schemas/                     Room schema exports
backend/                     Node.js API server (Express + SQLite)
gradle/                      Gradle wrapper + daemon JVM pin (JDK 21)
API_CONTRACT.md              REST API contract between app and backend
BACKEND_IMPLEMENTATION_GUIDE.md
CANVAS_ENHANCEMENTS.md
USER_MANUAL.md               Clinician-facing user guide
```

---

## 8. Before you commit

- Don't commit `local.properties`, `keystore.properties`, `*.jks`, `google-services.json`, `.idea/`, `.kotlin/`, `backend/node_modules/` or `backend/neurohis.db`. They're already in `.gitignore`.
- Never put real patient data in the repo or in test fixtures.
