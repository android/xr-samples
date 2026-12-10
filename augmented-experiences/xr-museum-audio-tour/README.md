# 👓 XR Museum Audio Tour

<p>
  <img src="./docs/images/ic_launcher.webp" width="72" alt="XR Museum Audio Tour icon" />
</p>

*An Android XR sample application with on-device AI*

The **XR Museum Audio Tour** is an Android XR sample application that delivers an interactive museum
tour experience with real-time audio guidance on intelligent eyewear.

By printing and hanging the included artwork selection, you can simulate a physical museum
environment in your own space. Visitors use their mobile phone and connected intelligent eyewear to
identify artwork, and ask natural language follow-up questions.

Inference runs entirely on-device. The app identifies artwork by reading the posters' QR codes with
ML Kit, and you can print the posters directly from the app. Without a QR code, it compares the
photo with the collection's own images using an on-device MediaPipe image embedder. The tour guide's
answers to follow-up questions are generated locally by **Gemini Nano** using the collection's
metadata. Once the on-device AI models are downloaded, **no internet connection is required**.

📌 **Key Takeaway:** This project serves as a showcase for how you can use **Jetpack Projected**,
**ML Kit GenAI APIs**, **MediaPipe** and **Gemini Nano** to build robust offline experiences with
low latency, which is key for intelligent eyewear whose users may be on the go with varying network
connectivity.

---

## 📸 Screenshots

<p>
  <img src="screenshots/live_tour_phone.png" alt="Live Tour tab on a phone with a photo of a printed wall poster" height="420">
  <img src="screenshots/conversation_phone.png" alt="Full-screen conversation with the guide about the photographed poster" height="420">
</p>
<p>
  <img src="screenshots/artwork_detail_tablet.png" alt="Artwork tab on a tablet showing the collection next to a piece of art's details" height="420">
</p>

---

## 🚀 Key Features

- **⚡ Artwork Identification:** Take a photo to identify artwork. Use the touchpad on your
  intelligent eyewear or use your phone directly. The app first scans for the
  poster's QR code, utilizing multi-zoom and cropping to read small codes from up to a meter
  away. If a QR code is not found, it compares the photo with the collection's images using a
  MediaPipe image embedder. If neither identifies the artwork, the guide asks you to try a closer
  photo with the QR code in view.
  - *Glasses photos:* Shown cropped to the artwork boundary using ML Kit Object Detection.
  - *Phone photos:* Optimized with a `1.5x` viewfinder center zoom.
- **🗣️ Interactive Conversational Guide:** Ask natural-language questions about the art, the
  artist, or related pieces in the collection (such as matching art by origin or artist). Once
  identified, Gemini Nano references the catalog details and the collection's own image of the
  artwork to answer art-focused questions. 
- **🔊 Natural Text-to-Speech:** Audio responses are synthesized locally using ML Kit GenAI Text to
  Speech, with the standard Android system voice acting as a fallback. 
- **🎧 Glasses Audio Tour:** Launch the tour from your phone the first time, and after that with a
  Gemini voice command on your glasses. Tap the glasses' touchpad to identify what artwork is in
  front of you, and swipe forward to ask questions aloud. The phone's **Live Tour** companion card
  displays the camera stream or last photo taken and has a synced conversation log.
- **🖼️ Curated Global Art Collection:** Includes a built-in catalog of artwork, detailed with
  artist bios, creation dates, media, locations, and guided "what to look for" highlights.
- **🖨️ High-Fidelity Poster Printing:** Print individual wall posters or the entire collection at
  once. Posters automatically scale the framed artwork to fit the page, appending a 1.5-inch QR code
  directly below the frame.
- **🛡️ Fallback Mode (No Gemini Nano):** If Gemini Nano is unavailable on the target phone, the app
  degrades gracefully, retaining catalog browsing, poster printing, and artwork identification
  while disabling conversational Q&A.

---

## 📋 System Requirements

| To Perform... | Required Dependencies & Hardware |
| :--- | :--- |
| **Build the app** | Android Studio with Android Gradle Plugin (AGP) 9.5.2, JDK 17, and Android SDK Platform 37.2 (`compileSdk` configured as `release(37) { minorApiLevel = 2 }`). |
| **Run the app** | An Android phone or tablet running Android 9 (API 28) or later. |
| **On-Device AI Capabilities** | A device supporting Gemini Nano via AICore. *(Note: Network access is required on the first launch to download the AI model. Refer to [ML Kit GenAI APIs](https://developers.google.com/ml-kit/genai) for details.)* |
| **Glasses Audio Tour** | A host phone running Android 16 (API 36) or later, paired with Android XR intelligent eyewear. |
| **Scan QR codes** | Printed posters generated directly from the app, or posters displayed on an external screen. |

---

## 🛠️ Step-by-Step Usage Guide

### 1. Initial Setup

1. Open the project in Android Studio, allow Gradle to sync completely, and deploy the `app`
   configuration to your device.
2. On first launch, the app verifies Gemini Nano and speech model availability, downloading them in
   the background if necessary.
3. Monitor download progress via the status indicator at the top of the **Live Tour** tab. You can
   still identify artwork while the models download.

### 2. Print and Set Up Wall Posters

1. Navigate to the **Artwork** tab.
2. Tap the **Print** icon in the top app bar to export the entire gallery, or select a specific
   artwork and tap **Print Wall Poster**.
3. Print directly to a local printer or choose **Save as PDF** for later. Wide-format artworks are
   automatically rotated sideways to maximize printable space.
4. Position the posters around your space. QR codes are optimized to be scanned from approximately
   1 meter away or less.

### 3. Take the Tour via Mobile Phone

1. Open the **Live Tour** tab and tap **Identify Artwork in View**. The first time, allow camera
   access when prompted.
2. Point your camera at a poster so both the artwork and the QR code are visible, then tap
   **Identify Artwork in View**.
3. The guide introduces the artwork. You can follow along in the **Conversation** card.
4. Ask a follow-up question by typing, or tap a suggested prompt (such as **"Who is the artist?"**
   or **"Tell me more about it"**).
5. Use the **Expand conversation** button for a full-screen view, toggle the **Mute** icon to
   silence audio playback, or tap **Take a new photo** to identify a different piece.

### 4. Glasses Audio Tour via Intelligent Eyewear

1. Pair your intelligent eyewear with your host phone.
2. Launch the glasses audio tour:
   - **The first time, from your phone:** Navigate to the **Live Tour** tab, tap **Start
     audio tour** on the **Glasses audio tour** card, and accept the system permissions (phone
     camera, microphone, Bluetooth, and glasses camera).
   - **On later visits, from your glasses:** Once the permissions are granted, you can also ask
     Gemini on your glasses to *"Open the XR Museum Audio Tour on my glasses."*
3. Once you hear the audio cue *"The museum audio tour is ready,"* navigate the tour using the glasses'
   touchpad gestures:

   | Gesture | Action | System Response |
   | :--- | :--- | :--- |
   | **Tap** | Scan Current View | Triggers artwork identification. A short loading sound plays, then the guide introduces the piece. |
   | **Swipe Forward** | Ask a Question | The guide asks *"What would you like to know?"* and listens for voice input. *(Note: If microphone permission is missing, the guide asks "Tell me more." instead.)* |
   | **Swipe Forward (while listening)** | Cancel Input | Immediately stops listening for voice input. |
   | **Tap (during playback or listening)** | Interrupt Guide | Stops current speech or active voice listening. |
   | **Swipe Backward** | Exit Tour | Exits the active glasses experience (maps to the system Back action). |

4. To end the experience from the phone at any time, tap **End audio tour**.

### ⚠️ Common Pitfalls to Watch Out For

- **Keep QR Code in Frame:** Ensure the poster's QR code remains fully visible below the artwork.
  If the QR code is too small, obscured, or too far away to scan, the app compares the photo with
  the collection's images instead, which works best when the artwork fills most of the photo.
- **Motion Blur Prevention:** The app also scans the glasses' frames from just before your touchpad
  tap, so a readable image is available even if the tap slightly shakes the glasses.
- **Troubleshooting Identification:** If identification fails, step slightly closer to the poster,
  ensure the poster is well-lit and in frame, and tap again.

---

## 🏗️ XR Implementation Notes

- **Projected Permission Handling & Audio Routing:**
  - `GlassesActivity` streams the glasses' camera through a `ProjectedContext`. The app also holds
    the phone `CAMERA` permission, so the system doesn't interrupt the glasses' camera stream.
  - Spoken questions are recorded through the phone's `hostDeviceContext`, using `RECORD_AUDIO` and
    `BLUETOOTH_CONNECT` over Bluetooth HFP, rather than requesting microphone permission on the
    glasses.

---

## 🧰 Unified Tech Stack

- **UI Foundation:** Jetpack Compose and Material 3, incorporating adaptive navigation layouts for
  multi-device scalability.
- **Navigation:** Jetpack Navigation 3 utilizing a list-detail scene pattern.
- **Glasses Integration:** Jetpack Projected (`androidx.xr.projected`) manages the projected
  activity lifecycle, the glasses' camera stream, and touchpad input.
- **Camera Integration:** CameraX, configured to capture the glasses' camera feed through a
  projected context.
- **On-Device GenAI Orchestration:**
  - *ML Kit GenAI Prompt API (Gemini Nano):* Handles contextual conversational Q&A about the
    identified artwork.
  - *ML Kit GenAI Text to Speech:* Generates the guide's spoken responses on-device.
  - *ML Kit GenAI Speech Recognition:* Powers on-device voice transcription for the glasses.
  - *ML Kit Object Detection:* Crops glasses photos to the artwork boundary for display.
  - *MediaPipe Image Embedder:* Identifies artwork without a QR code by comparing the photo with
    the collection's images.
  - *ML Kit Barcode Scanning:* Decodes the posters' QR codes from captured frames.
- **Utilities & Build Pipeline:** ZXing (QR code generation), Coil 3 (asynchronous image loading),
  Gradle Version Catalogs (`gradle/libs.versions.toml`), AGP 9.5.2, and Kotlin 2.4.21.

---

## 📂 Project Structure

```
app/src/main/java/com/example/museumguide/
├── MainActivity.kt   Single-activity entry point and phone-side permission launcher
├── data/             Artwork metadata, Gemini Nano prompts, QR and image matching, and TTS
├── navigation/       Navigation 3 keys, back stack management, and NavDisplay host
├── ui/
│   ├── artworks/     Collection list and detailed artwork views
│   ├── camera/       Phone camera viewfinder and capture workflows
│   ├── components/   Shared interface elements (such as the full-screen photo viewer)
│   ├── home/         Live Tour dashboard, conversation, and HomeViewModel
│   ├── print/        Poster page layouts and the Android print adapter
│   └── theme/        Material 3 styling and color palettes
└── xr/               Glasses audio tour: projected activity, camera, and gestures
```

- **Configuration Files:** Prompts sent to Gemini Nano are located in
  `app/src/main/res/raw/prompt_*.txt`.
- **Assets:** The artwork catalog images are stored in `app/src/main/assets/artworks/`.

---

## ✅ Build and Test

Compile the debug build, run local unit tests, and run static code analysis with a single command:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Format the Kotlin files with ktlint, and add any missing license headers to Kotlin, Gradle, and XML
files, using [Spotless](https://github.com/diffplug/spotless):

```bash
./gradlew spotlessApply
```

### 💻 Testing Without Glasses Hardware

You do not need glasses hardware to test core app features. You can test collection browsing, PDF
poster generation, artwork identification, QR code scanning, and phone-side Gemini Nano flows
directly on standard devices.

To test the glasses audio tour, use an Android 16 (API 36+) phone paired with Android XR
intelligent eyewear.

---

## ⚖️ License

This project is licensed under the Apache License, Version 2.0 (see [LICENSE](../../LICENSE)).
Bundled artwork images located in `app/src/main/assets/artworks/` represent public-domain works.
Samples using ML Kit SDKs are subject to the
[ML Kit Terms of Service](https://developers.google.com/ml-kit/terms).
