# Android XR Samples (`xr-samples`)

Sample applications demonstrating how to build [**Android XR**](https://www.android.com/xr/)
experiences across **Immersive Experiences** (XR headsets) and **Augmented Experiences**
(intelligent eyewear). See the [Android XR developer documentation](https://developer.android.com/develop/xr)
for guides, API references, and design resources.

Each sample is a self-contained Android Studio / Gradle project — open an individual sample
directory directly in Android Studio rather than the repository root.

> [!NOTE]
> **Experimental Sample Code**
>
> This is not an officially supported Google product. These sample apps are reference
> implementations intended for learning, prototyping, and starting points; review, adapt, and test
> them thoroughly before shipping to end users.

## Immersive Experiences

Spatial computing samples for Android XR headsets built with the Jetpack XR SDK. See
[`immersive-experiences/`](./immersive-experiences/README.md).

<table>
  <tbody>
    <tr>
      <td align="center" width="104">
        <a href="./immersive-experiences/hello-android-xr/README.md">
          <img src="./immersive-experiences/hello-android-xr/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="64" alt="Hello Android XR icon" />
        </a>
      </td>
      <td>
        <a href="./immersive-experiences/hello-android-xr/README.md"><strong>Hello Android XR</strong></a> (<code>immersive-experiences/hello-android-xr</code>)<br />
        Foundational Android XR sample demonstrating spatial panels, orbiters, custom environments, and 3D object rendering (Bugdroid GLTF model, materials, and animation) with the Jetpack XR SDK.
      </td>
    </tr>
  </tbody>
</table>

## Augmented Experiences

Standalone sample apps for intelligent eyewear paired with companion mobile experiences. See
[`augmented-experiences/`](./augmented-experiences/README.md).

<table>
  <tbody>
    <tr>
      <td align="center" width="104">
        <a href="./augmented-experiences/xr-museum-audio-tour/README.md">
          <img src="./augmented-experiences/xr-museum-audio-tour/docs/images/ic_launcher.webp" width="64" alt="XR Museum Audio Tour icon" />
        </a>
      </td>
      <td>
        <a href="./augmented-experiences/xr-museum-audio-tour/README.md"><strong>XR Museum Audio Tour</strong></a> (<code>augmented-experiences/xr-museum-audio-tour</code>) <em>— Coming soon</em><br />
        On-device AI museum guide for phone and connected intelligent eyewear using Jetpack Projected, ML Kit GenAI APIs, MediaPipe, and Gemini Nano for offline artwork identification, hands-free voice Q&amp;A, and printable QR gallery posters.
      </td>
    </tr>
  </tbody>
</table>

## Development Environment

Samples use the Gradle build system and are designed to be opened individually in Android Studio:

1. Clone this repository.
2. In Android Studio (**File → Open**), select a specific sample folder (for example,
   `immersive-experiences/hello-android-xr`).
3. Ensure you have a recent Android Studio preview/release and the required Android XR SDK &
   emulator images installed via the SDK Manager. See each sample's `README.md` for exact build
   and device requirements.

## Additional Resources

- [Android XR Overview](https://developer.android.com/xr)
- [Develop for Android XR](https://developer.android.com/develop/xr)
- [Design for Android XR](https://developer.android.com/design/ui/xr)
- [Android XR Bootcamp](https://developer.android.com/develop/xr#bootcamp)

## Contributing & License

- **Contributing:** See [docs/contributing.md](./docs/contributing.md)
- **Code of Conduct:** See [docs/code-of-conduct.md](./docs/code-of-conduct.md)
- **License:** Distributed under the terms of the Apache License (Version 2.0) — see
  [LICENSE](./LICENSE) for more information.
