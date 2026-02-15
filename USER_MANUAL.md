# NeuroHIS Tablet: Clinician User Guide 🏥

## Overview
NeuroHIS is your intelligent clinical companion, designed to streamline note-taking, automate coding, and ensure secure claim generation.

---

## 🔐 1. Security & Login
### Biometric Signature
To ensure fast and secure access, NeuroHIS uses your tablet's fingerprint or face scanner.
1.  **Draft your note** as usual.
2.  **Tap "Sign Note"** at the bottom of the Patient Context panel.
3.  **Scan your Fingerprint** when prompted.
    - *Success*: The note is finalized, logged, and queued for upload.
    - *Failure*: You will be asked to try again or use your PIN.

---

## 🧠 2. Intelligent Features (AI)
### The NeuroHIS AI Sidebar
As you type in the *Clinical Canvas*, the AI analyzes your text in real-time.

-   **Safety Alerts (Red/Orange)**: Warns of potential drug interactions or critical lab values.
-   **Smart Suggestions (Blue)**: Proposes ICD-10 codes based on your keywords (e.g., "Chest Pain" -> I20.0).
-   **Action**: Tap `Accept` on any suggestion to instantly add it to the patient's record.

### Infinite Canvas
-   **Typing**: Use the keyboard for rapid entry.
-   **Handwriting**: Use the stylus to draw or annotate diagrams. The AI reads both!

---

## ☁️ 3. Sync & Offline Mode
NeuroHIS works offline.
-   **Green Icon**: Online. Data syncs instantly.
-   **Amber Icon**: Offline. Data is saved locally and will auto-upload when Wi-Fi returns.
-   **Do NOT uninstall** the app if you have unsynced data (Amber icon).

---

## 🖥️ 4. Backend Server (IT Admin)
To receive claims, the backend server must be running.
1.  Open Terminal/Command Prompt.
2.  Navigate to the `backend` folder: `cd backend`
3.  Install dependencies: `npm install`
4.  Start server: `node server.js`
5.  Server runs on: `http://localhost:3000`

---

## 📞 Support
For technical issues, contact **Hospital IT** at ext. 5000.
