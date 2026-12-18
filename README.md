# ASTRA RP Mobile 0.6

Android offline prototype using native Android + OpenGL ES 2.0.

## Build APK in GitHub

1. Open the **Actions** tab.
2. Select **Build ASTRA RP APK**.
3. Press **Run workflow** (the workflow also runs on pushes to `main`).
4. Open the completed run and download **ASTRA-RP-0.6-debug-apk** under Artifacts.

The APK is a debug build for testing. It is not a finished multiplayer role-play game yet.

## Current prototype

- Android landscape mode, immersive full-screen.
- Offline launch; no account, ads, analytics, or network permissions.
- Interactive OpenGL ES 2.0 3D scene; drag to rotate the scene.
- Min SDK 23 (Android 6.0+).

## Next development stages

1. Add a controllable character and a third-person camera.
2. Add a small 3D city block, roads, and a drivable vehicle.
3. Add HUD, settings, and local save data.
4. Profile performance on real Android devices.

A complete open-world RP game requires substantial 3D assets, optimization, testing, and (if multiplayer is desired) a separate secure server.
