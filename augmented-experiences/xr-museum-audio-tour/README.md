# XR Museum Audio Tour

<p>
  <img src="./docs/images/ic_launcher.webp" width="72" alt="XR Museum Audio Tour icon" />
</p>

*An Android XR sample application with on-device AI*

> [!NOTE]
> **Coming Soon (Placeholder)**
>
> This folder reserves the project location and overview for **XR Museum Audio Tour**. The full
> Gradle project, source code, and CI integration will be published in an upcoming update.

## Overview

**XR Museum Audio Tour** delivers an interactive museum tour experience with real-time audio
guidance on mobile devices and connected intelligent eyewear.

By printing and hanging the bundled public-domain artwork selection, you can simulate a physical
museum gallery in your own space. Visitors use their mobile phone or connected intelligent eyewear
to identify artwork and ask natural-language follow-up questions.

Inference runs entirely on-device: the app identifies artwork via printed QR codes (ML Kit Barcode
Scanning) with visual fallback using an on-device MediaPipe image embedder, and generates spoken
tour guide answers locally with **Gemini Nano** and **ML Kit GenAI APIs** — requiring no internet
connection once on-device models are downloaded.

## Planned Highlights

- **Artwork Identification:** Identifies printed gallery posters from intelligent eyewear or phone
  cameras using QR code scanning with visual image-embedding fallback and artwork-boundary cropping.
- **Interactive Conversational Guide:** Answers natural-language questions about the artwork,
  artist, or related pieces in the collection on-device with Gemini Nano.
- **Hands-Free Eyewear Audio Tour:** Uses Jetpack Projected (`androidx.xr.projected`), CameraX
  over a projected context, touchpad gestures, and on-device speech recognition and text-to-speech.
- **Curated Collection & Printable Posters:** Includes a curated public-domain artwork catalog and
  built-in PDF/wall-poster printing with embedded QR codes.
- **Graceful Fallback:** Retains catalog browsing, poster printing, and artwork identification on
  devices without Gemini Nano or without connected eyewear.

## Planned Tech Stack

- **UI & Navigation:** Jetpack Compose, Material 3 adaptive layouts, and Jetpack Navigation 3.
- **Intelligent Eyewear:** Jetpack Projected (`androidx.xr.projected`) and CameraX.
- **On-Device AI & Vision:** ML Kit GenAI Prompt API (Gemini Nano), ML Kit GenAI Text-to-Speech,
  ML Kit GenAI Speech Recognition, ML Kit Barcode Scanning, ML Kit Object Detection, and MediaPipe
  Image Embedder.

## License

This project will be licensed under the Apache License, Version 2.0 (see [LICENSE](../../LICENSE)).

The app icon is based on the Android robot, which is reproduced or modified from work created and
shared by Google and used according to terms described in the
[Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).
