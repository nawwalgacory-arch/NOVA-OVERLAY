# NOVA OVERLAY

NOVA OVERLAY is an Android overlay utility with three main sections: Overlay, Nova EKD, and Preset.

## Implemented in the current build

- Select a still image from device storage and preview it.
- Resize and adjust opacity of the overlay image.
- Display or stop the image using Android's "Display over other apps" permission.
- Save common overlay positions and custom screen-relative placement.
- Drag the overlay when touch/drag mode is enabled; the last position is saved.
- Basic green-screen chroma key for still images, with tolerance and edge-softness controls.
- Save a Nova EKD visual profile per selected game, including custom game names.
- Apply saturation, contrast, and sharpening filters to the selected overlay image.

## Current limitations

- Transparent pixels do not yet create a pixel-accurate touch-through region. Touch-through mode currently makes the whole overlay window non-touchable; drag mode makes the window touchable. Android may also restrict overlay touch behavior on Android 12 and later.
- Nova EKD currently changes the selected overlay image only. It does not change the graphics renderer of a game, provide DLSS, or perform GPU-level upscaling.
- Chroma key currently processes still images, not live video.
- The app has not yet been validated on a matrix of physical devices or Android versions. A successful CI build is not a substitute for on-device testing.
- Ads removal/premium billing is not implemented in this build.

## Two APK editions

GitHub Actions builds two separate debug APKs:

- **NOVA OVERLAY Public** (`public` flavor): ORGI, SUPER, VIVID, and COSTUM are available. SUPER EKD is shown as locked and cannot be activated.
- **NOVA OVERLAY Dev / Owner** (`dev` flavor): includes access to SUPER EKD. This is a separate developer build with application ID suffix `.dev`, so it can be installed alongside the public edition.

The public edition also checks the selected profile inside the overlay service, so passing a crafted service intent cannot unlock SUPER EKD.

## Build

Run `gradle assemblePublicDebug assembleDevDebug` to build both debug APKs. Minimum Android version is Android 12 (API 31); compile/target SDK is 36. Android 17 compatibility and device-specific behavior still require real-device validation.
