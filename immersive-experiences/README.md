# Android XR Immersive Experiences — Headset Samples

Standalone Android Studio-native **Immersive Experiences** sample applications for Android XR
headsets built with the **Jetpack XR SDK** (Jetpack Compose for XR and SceneCore).

[**Repository Home**](../README.md) • [**Sample Applications**](#sample-applications) • [**Tech Stack**](#tech-stack) • [**Prerequisites**](#prerequisites) • [**Quickstart**](#quickstart-commands) • [**Additional Resources**](#additional-resources)

> [!IMPORTANT]
> **Open a Sample Directory in Android Studio — NOT the Repository Root**
>
> There is intentionally **no root `settings.gradle.kts`, `build.gradle.kts`, or root `gradlew`**.
> Open any individual sample directly in Android Studio (**File → Open →
> `immersive-experiences/<name>`**, for example `immersive-experiences/hello-android-xr`).

> [!NOTE]
> **Experimental Sample Code**
>
> This is not an officially supported Google product. These sample apps are reference
> implementations intended for learning, prototyping, and starting points; review, adapt, and test
> them thoroughly before shipping to end users.

---

## Sample Applications

Explore the standalone Android XR headset sample apps below — open each sample's `README.md` for
feature walk-throughs, setup, and build details, or consult the official
[Android XR Developer Documentation](https://developer.android.com/develop/xr).

### <img src="./hello-android-xr/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="36" height="36" align="absmiddle" alt="Hello Android XR icon" /> &nbsp;Hello Android XR ([`hello-android-xr`](./hello-android-xr/README.md))

Foundational Android XR sample demonstrating core spatial computing capabilities in Jetpack Compose
for XR and SceneCore: **Spatial Panels**, **Orbiters**, custom **3D Environments**, **Home Space /
Full Space** transitions, and interactive **3D GLTF object rendering** (Bugdroid model with material
and texture overrides, animation playback, and spatial positioning controls).

* **Documentation:** [Sample README](./hello-android-xr/README.md)
* **Run on XR Emulator / Headset:** Open `immersive-experiences/hello-android-xr` in Android
  Studio, or run `cd immersive-experiences/hello-android-xr && ./gradlew installDebug`

<p>
  <img src="./hello-android-xr/readme/hello_android_xr.gif" width="600" alt="Hello Android XR app preview" />
</p>

---

## Tech Stack

| Layer | Technology | Version (`hello-android-xr`) | Purpose |
| :--- | :--- | :--- | :--- |
| **Platform & Language** | Android SDK / Kotlin / AGP | `compileSdk = 37`, `minSdk = 24`, `targetSdk = 37`, Kotlin `2.4.21`, AGP `9.4.1` | Standalone Android XR headset sample projects |
| **Spatial UI** | `androidx.xr.compose:compose` | `1.0.0-beta02` | Spatial panels, orbiters, and spatialized Compose layouts |
| **3D Scene Graph** | `androidx.xr.scenecore:scenecore` | `1.1.0-alpha01` | GLTF 3D model loading, PBR materials, animations, and custom environments |
| **XR Runtime** | `androidx.xr.runtime` | `1.1.0-alpha01` (transitive via Jetpack XR) | XR `Session` and spatial math types (`Pose`, `Vector3`, `Quaternion`) |
| **2D UI** | Jetpack Compose Material 3 | BOM `2026.09.00` | Material 3 UI inside spatial panels and non-spatial modes |

---

## Prerequisites

- **Android Studio:** Install a recent Android Studio release or
  [Canary preview](https://developer.android.com/studio/preview), and update the Android XR Emulator
  image in the SDK Manager.
- **JDK:** Gradle compiles with a **JDK 17** toolchain (`JavaLanguageVersion.of(17)`).
- **Target Device:** An Android XR headset or the Android XR Emulator.

---

## Quickstart Commands

### Opening a Sample in Android Studio

Choose **File → Open** and select a specific sample directory under `immersive-experiences/` (for
example `immersive-experiences/hello-android-xr`) — **do not open the repository root**.

### Command-Line Workflows

```bash
# Build and run unit tests for Hello Android XR
cd immersive-experiences/hello-android-xr
./gradlew build
./gradlew test

# Install the debug APK onto a connected XR headset or running XR Emulator
./gradlew installDebug
```

---

## Additional Resources

- [Android XR Overview](https://developer.android.com/xr) • [XR Device Types](https://developer.android.com/develop/xr/devices)
- [Develop for Android XR](https://developer.android.com/develop/xr) • [Design for Android XR](https://developer.android.com/design/ui/xr)
- [Android XR Bootcamp](https://developer.android.com/develop/xr#bootcamp) • [Android Studio Preview](https://developer.android.com/studio/preview)

---

## Contributing & License

- **Contributing:** See [docs/contributing.md](../docs/contributing.md) for Contributor License
  Agreement (CLA) and pull request guidelines.
- **Code of Conduct:** See [docs/code-of-conduct.md](../docs/code-of-conduct.md).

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
