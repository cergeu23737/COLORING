# COLORING

Android app for the Redmi 17 4G to control the RGB light ring on the rear camera module.

## Modes
- **Always On** — keep a selected color active.
- **Adaptive** — use the overall color from the upper part of the screen, similar to YouTube's ambient side colors.
- **Custom** — choose a color manually.
- **Off** — stop the ring output.

## Low-resource design (4 GB RAM target)
- No permanent background worker in Always On, Custom, or Off.
- Adaptive is opt-in and targets one small color sample per second.
- Only the top 12% of the screen is sampled, using a small fixed set of pixels.
- Skip hardware writes when the sampled color has barely changed.
- Release capture resources as soon as Adaptive stops or the display turns off.
- No analytics, polling, ads, or background network activity.

See [LOW_RESOURCE_DESIGN.md](docs/LOW_RESOURCE_DESIGN.md) for the resource budget.

## Shizuku and hardware support
Shizuku is the planned privileged bridge for the camera-ring controller. The actual low-level HyperOS interface has not yet been verified on a Redmi 17 4G. Similar Xiaomi/POCO projects document undocumented Binder interfaces on other models, but their commands are not assumed compatible.

See [HARDWARE_RESEARCH.md](docs/HARDWARE_RESEARCH.md). Until the interface is verified on the target phone, the app must not claim that a selected color has been applied.

## Current status
**0.1.0-alpha — early prototype.** The project includes the Android app shell, Shizuku permission status, mode/color UI, and a lightweight top-screen color sampling helper. Screen capture and the device-specific ring controller are not yet connected.

## Build
The GitHub Actions workflow builds a debug APK with JDK 17 and Gradle 8.9. The output is `app/build/outputs/apk/debug/app-debug.apk`.
