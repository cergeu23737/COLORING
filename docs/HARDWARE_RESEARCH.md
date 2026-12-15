# Redmi 17 4G hardware investigation

The Redmi 17 4G has a user-facing Backlight effects setting and a dynamic RGB rear light. Public setup material shows that the built-in settings allow enabling the effect and choosing colors. This confirms the feature exists, but does not document a third-party API.

A community reverse-engineering project documents Xiaomi's `miui.lights.ILightsManager` Binder interface and Shizuku access on other POCO/Redmi hardware. Its findings are device- and firmware-specific and must not be copied blindly to Redmi 17 4G.

## Required verification on the target phone
1. Record the exact HyperOS build number.
2. Identify whether `miui.lights` / `ILightsManager` is present.
3. Inspect available interfaces and method signatures without invoking unknown write transactions.
4. Confirm a safe, reversible test command on the actual phone.
5. Only then implement the Shizuku controller.

Until these checks pass, the app must show "hardware API not verified" and must not pretend that a selected color has been applied.
