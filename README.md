# PICXY Camera

Part of the **PICXY Suite** (`Media`) — a 100% native minimalist Android camera built with **Kotlin**, **Jetpack Compose**, and **AndroidX CameraX**.

## Features
- **Liquid Glass UI** powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) + new PICXY color palette + **Inter** typography (`tnum`) + 100% official **Tabler Icons**
- **AndroidX CameraX (`1.4.0`)**: High-resolution JPEG Photo Capture (`DCIM/PICXY`) & HD/FHD/4K Video Capture (`Movies/PICXY`) with Pause/Resume
- **Pro Optics Controls**: Pinch-to-Zoom & Zoom Presets, Tap-to-Focus animated reticle, real Exposure Compensation (`EV`) slider, Flash (`Auto/On/Off`) & Video Torch, Front/Back Lens Switch
- **Composition Guides**: `3×3` Rule of Thirds, Golden Ratio, Crosshair, Aspect Ratios (`4:3`, `16:9`, `1:1`), Self-Timer (`3s / 10s`), and **Live Accelerometer Horizon Level**
- Instant Captured Media Preview + Share & Complete Settings Control Center
- **Flash-aware controls** — flash UI auto-hides on no-flash hardware

---

## 🎨 Color Palette

| Role | Hex |
| :--- | :--- |
| Main Background | `#080808` |
| Secondary Background | `#151515` |
| Cards & Panels | `#1B1B1B` |
| Inner Surface | `#202020` |
| Primary White | `#F4F4F0` |
| Secondary White | `#EDEDE8` |
| Soft White | `#E3E3DC` |

## 🏗 Architecture
CameraX preview/capture pipeline with a Compose control surface; sensor math isolated in `util/CameraMath.kt`.

## 🔐 Permissions
- `android.permission.CAMERA`
- `android.permission.RECORD_AUDIO`

All permissions are requested at runtime with an explanation; nothing is uploaded — every operation is local to the device.

## ✅ Testing
- `./gradlew testDebugUnitTest` — zoom/exposure math — pure JVM, no device needed.
- CI on every push: debug + release assemble, `bundleRelease`, non-blocking osv-scanner dependency report, and SHA-256 checksums published with the GitHub release.

## Liquid Glass UI

Pro identity: **no blur over the camera preview** — solid, fast controls with liquid-glass chrome.

- Shared design system in `ui/theme/` (`PicxyColors`, `PicxyTypography`, `PicxyShapes`, `PicxyDimensions`, `PicxyMotion`) and `ui/glass/PicxyGlass.kt` (`GlassSurface`, `GlassButton` variants, `GlassIconButton`, `GlassToggle`, `GlassChip`, `GlassProgress`, `GlassToolbar`, `GlassTabBar`, `GlassDialog`, `glassSheet`, `GlassScrim`).
- Real backdrop rendering via [Kyant0/AndroidLiquidGlass `backdrop` 1.0.0](https://github.com/Kyant0/AndroidLiquidGlass): one `rememberLayerBackdrop` host per activity, `drawBackdrop { vibrancy + blur + lens }` in every glass component — no fake translucency, no generic blur rectangles.
- Every control keeps a **functional opaque fallback** when no backdrop is present; 48dp touch targets, TalkBack roles, reduced-motion springs.
- Monochrome 9-hex palette, Inter typeface, Tabler Outline icons only (see `STANDARDS.md` in the suite).

## License

Licensed under the [GNU General Public License v3.0](LICENSE) — see [LICENSE](LICENSE) for the full text.
