# COLORING

Android app for Redmi 17 4G to control the RGB ring on the rear camera module.

## Planned modes
- **Always On** — keep a selected color active.
- **Adaptive** — sample a narrow strip at the top of the display and use its dominant color, similar to YouTube's ambient side colors.
- **Custom** — choose a color manually.
- **Off** — stop ring output.

## Battery-conscious behavior
- Adaptive sampling is opt-in and runs only while the display is on.
- Sample a small image region rather than the full screen.
- Target update interval: 500 ms.
- Ignore near-identical colors to avoid redundant hardware writes.
- Stop screen capture immediately when Adaptive is disabled or the display turns off.
- Always On and Custom do not capture the screen.

## Important hardware note
Shizuku provides a privileged execution channel; it does not itself define the Redmi camera-ring control command. The device-specific HyperOS service/interface still needs to be identified and verified on a Redmi 17 4G. Until that is confirmed, the app must report that hardware control is unavailable rather than pretend a color was changed.

## Build
Open this project in Android Studio and sync Gradle. The initial scaffold contains the Shizuku permission/status integration and the app UI. Adaptive screen capture and the device-specific ring backend are staged for implementation after validating the phone's actual interface.

## Requirements
- Android 8.0+
- Shizuku installed and running for privileged operations
- Redmi 17 4G for hardware validation
