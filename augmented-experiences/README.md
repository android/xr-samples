# Android XR Augmented Experiences — Intelligent Eyewear Samples

Standalone Android Studio-native **Augmented Experiences** sample applications for **Android XR
intelligent eyewear**. Each sample pairs an adaptive Material 3 companion mobile experience with a
projected eyewear experience built with **Jetpack Projected**, CameraX, and on-device AI APIs.

[**Repository Home**](../README.md) • [**Sample Applications**](#sample-applications) • [**Tech Stack**](#tech-stack) • [**Prerequisites**](#prerequisites) • [**Quickstart**](#quickstart-commands) • [**Additional Resources**](#additional-resources)

> [!IMPORTANT]
> **Open a Sample Directory in Android Studio — NOT the Repository Root**
>
> There is intentionally **no root `settings.gradle.kts`, `build.gradle.kts`, or root `gradlew`**.
> Once samples are published here, open any individual sample directory directly in Android Studio
> (**File → Open → `augmented-experiences/<name>`**, for example
> `augmented-experiences/xr-museum-audio-tour`).

> [!NOTE]
> **Experimental Sample Code**
>
> This is not an officially supported Google product. These sample apps are reference
> implementations built against Jetpack XR (`androidx.xr.projected`) and ML Kit GenAI APIs. They
> are intended for learning, prototyping, and starting points; review, adapt, and test them
> thoroughly for your own hardware, error-handling, privacy, and product requirements before
> shipping to end users.

---

## Sample Applications

Explore the standalone intelligent eyewear sample apps below — open each sample's `README.md` for
architecture, setup, permissions, and testing details, or consult the official
[Android XR Developer Documentation](https://developer.android.com/develop/xr).

### <img src="./xr-museum-audio-tour/docs/images/ic_launcher.webp" width="36" height="36" align="absmiddle" alt="XR Museum Audio Tour icon" /> &nbsp;XR Museum Audio Tour ([`xr-museum-audio-tour`](./xr-museum-audio-tour/README.md)) *(Coming soon)*

Interactive on-device AI museum guide delivering real-time audio guidance across a companion phone
and connected intelligent eyewear. Bundles a curated public-domain artwork collection with built-in
PDF/wall-poster printing (embedding scannable QR codes so you can simulate a physical gallery at
home), identifies artwork via **ML Kit Barcode Scanning** with **MediaPipe Image Embedder** visual
fallback and **ML Kit Object Detection** artwork-boundary cropping, answers natural-language
follow-up questions completely offline with **Gemini Nano** (ML Kit GenAI Prompt API), and handles
hands-free spoken interaction using **ML Kit GenAI Text-to-Speech** and **ML Kit GenAI Speech
Recognition** over **Jetpack Projected** and **CameraX** — degrading gracefully when Gemini Nano
or eyewear hardware is not present.

* **Status:** Placeholder — full Gradle project, source code, and CI integration publishing in an
  upcoming update.
* **Documentation:** [Sample README](./xr-museum-audio-tour/README.md)

---

## Tech Stack

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Projected Runtime** | Jetpack Projected (`androidx.xr.projected`) | Projected & host `Context` resolution, glasses connection state, projected activity lifecycle, and eyewear touchpad input |
| **Companion Mobile UI** | Jetpack Compose, Material 3 & Navigation 3 | Adaptive phone and tablet companion experiences with live tour controls, synced conversation views, and printable gallery posters |
| **Camera Pipeline** | CameraX (`core`, `camera2`, `lifecycle`) | Capturing eyewear camera streams over a projected context and phone camera previews |
| **On-Device GenAI** | ML Kit GenAI APIs (Prompt / Gemini Nano, Text-to-Speech, Speech Recognition) | Offline conversational artwork Q&A, natural spoken guide responses, and hands-free voice input |
| **On-Device Vision** | ML Kit Barcode Scanning, ML Kit Object Detection & MediaPipe Image Embedder | Printed QR poster decoding, artwork boundary cropping, and visual similarity fallback |

---

## Prerequisites

- **Android Studio & Android SDK:** Install a recent Android Studio release or
  [Canary preview](https://developer.android.com/studio/preview), with the Android SDK configured
  via `ANDROID_HOME` or `local.properties`.
- **JDK:** Gradle builds compile with a **JDK 17** toolchain.
- **Devices:**
  - **Phone-only testing:** An Android phone or tablet (with Gemini Nano via AICore for on-device
    GenAI features; core browsing, printing, and vision flows degrade gracefully without Gemini
    Nano).
  - **Hands-free eyewear testing:** A compatible host phone paired with Android XR intelligent
    eyewear or the
    [Android XR glasses emulator](https://developer.android.com/develop/xr/jetpack-xr-sdk/run/create-avds/glasses#create-avd).

---

## Quickstart Commands

### Opening Samples in Android Studio

Each sample under `augmented-experiences/<name>/` is a self-contained Android Studio project (**no
root `settings.gradle.kts`, `build.gradle.kts`, or root `gradlew`**). Choose **File → Open** and
select a specific sample directory (for example `augmented-experiences/xr-museum-audio-tour` once
published) — **do not open the repository root**.

### Command-Line Workflows

Once a sample Gradle project is published under `augmented-experiences/<name>/`, standard Gradle
tasks run directly inside its directory:

```bash
# Build, run local unit tests, and run lint inside an individual sample directory
cd augmented-experiences/<sample-name>
./gradlew assembleDebug testDebugUnitTest lintDebug

# Install onto a connected phone
./gradlew installDebug
```

---

## Additional Resources

- [Android XR Overview](https://developer.android.com/xr) • [XR Device Types](https://developer.android.com/develop/xr/devices)
- [Develop for Android XR](https://developer.android.com/develop/xr) • [Create Your First Activity for Intelligent Eyewear](https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/first-activity)
- [Design for Android XR](https://developer.android.com/design/ui/xr) • [Android XR Bootcamp](https://developer.android.com/develop/xr#bootcamp)
- [CameraX](https://developer.android.com/media/camera/camerax) • [ML Kit GenAI APIs](https://developers.google.com/ml-kit/genai) • [MediaPipe](https://developers.google.com/edge/mediapipe/solutions)

---

## Contributing, Terms of Service & License

- **Contributing:** See [docs/contributing.md](../docs/contributing.md) for Contributor License
  Agreement (CLA) and pull request guidelines.
- **Code of Conduct:** See [docs/code-of-conduct.md](../docs/code-of-conduct.md).
- **API Terms of Service:** Samples using ML Kit SDKs are subject to the
  [ML Kit Terms of Service](https://developers.google.com/ml-kit/terms).

```text
Copyright 2026 The Android Open Source Project

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

See [LICENSE](../LICENSE) for the full license text. The sample app icon is based on the Android
robot, which is reproduced or modified from work created and shared by Google and used according to
terms described in the
[Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).
