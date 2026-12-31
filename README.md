# OriginToggle

A **no-root, Shizuku-powered** Android feature unlocker and tweak lab for Vivo/iQOO OriginOS and Android 12–16 devices.

Instead of blindly writing hardcoded keys that break or reset across models, **OriginToggle probes your phone first**, exposes honest capability badges (`Ready`, `Experimental`, `Active`, `Verified`, `Locked`), snapshots exact original values before every write, and verifies after reboot which tweaks your firmware actually keeps.

> **Latest Release:** [`v1.0.0`](https://github.com/Shibmagit/origintoggle/releases/latest) — persistently signed APK upgrades cleanly over `v0.4.0-beta.1+` with zero package conflicts.

## What You Can Do

### Verified Tweaks on `iQOO Z10x 5G` (`PD2445F_EX_A_16.1.20.1.W30`, OriginOS 6 / Android 16)
- **Liquid-Glass Lock Screen Clock Studio:** switch between built-in OriginOS layouts (`s7-4x4` wide serif, `s8-2x5` vertical stacked sans, `s9-2x5` alt), adjust live `#AARRGGBB` glass opacity (`20%–100%`), and pick separate hour/minute translucent colors — while leaving `front_type` and `wallpaper_apply_info_lock` untouched so AI Depth stays safe.
- **Status Bar Clock Seconds:** enables live ticking seconds using typed integer `content insert --bind value:i:1`.
- **Corner Rotate Button Toggle:** hides the floating auto-rotate suggestion button (`show_rotation_suggestions=0`).
- **Force Multi-Window & Floating Windows:** enables split-screen/floating windows for non-resizable apps (`enable_non_resizable_multi_window=1`).
- **Origin Island & SuperX Capsules:** toggles Hotspot Island, Music Card, Smartshot capsule, and **auto-discovers** every `superx_notification_*` key present in your ROM.
- **Animation Scale Presets:** instant `Fluid (1.0x)`, `Snappy (0.5x)`, or `Instant (0.0x)` transitions.
- **Silent Writes:** never force-stops `SystemUI` or `Launcher` during toggles, so live wallpapers stay intact.

### Honest Tested Findings (`PD2445F_EX_A_16.1.20.1.W30`, Tier 3)
| Key / Feature | Observed Result |
|---|---|
| `lock_screen_theme_id_os` (`#AARRGGBB`, `s8-2x5` / `s7-4x4`) | **Visually verified** — real translucent glass clock & stacked layout |
| `secure.clock_seconds=1` (typed `i`) | **Visually verified** — ticks live immediately |
| `system.realtime_blur_state` | Sticks as `1`, no extra visual change (Control Center blur is already stock) |
| `secure.launcher_widget_support_blur` | OS resets to `0` after reboot; opaque dark widgets unchanged |
| `secure.launcher_folder_blur_style` | Opened folders render frosted blur; dock pill stays flat translucent on Tier 3 |
| `doze_always_on` (on TFT LCD) & `ro.system.vivo.tierlevel` | **Locked** (hardware / read-only `ro.*` partition) |

### Diagnostics & Safety Vault
- **Inspector:** live Vivo **RMS 60 Hz throttle detector** (`vivo_rms_active_request_reason`), supported display refresh modes (`60 / 90 / 120 Hz`), SurfaceFlinger blur, bypass charging, 4D game vibration, and panel-type checks.
- **Exact Stock Backups:** stores prior value (or `UNSET`, deleting keys on revert) before every write.
- **Reboot-Persistence Verifier:** marks applied changes as `Pending reboot`, `Stuck`, or `Reset by OS`.
- **1-Tap Revert Single / Panic Revert All.**
- **Privacy-Safe Export:** automatically redacts account, UUID, `pushservice.*`, and biometric identifiers from shareable reports.
- **Multi-Device Catalog:** declarative `app/src/main/assets/catalog/features.json` scales across Vivo/iQOO and general Android devices.

### Appearance (Optional)
Includes 4 switchable themes (`OriginOS`, `Material 3`, `Pixel OS`, `Nothing OS`), Light/Dark/System modes, Pure AMOLED Black, and haptic feedback.

## Tech Stack
- **Kotlin** + **Jetpack Compose** + **Gradle (Kotlin DSL)**
- **Shizuku API** (`13.1.5`) with typed AIDL `UserService` (`UID 2000`)
- **DataStore Preferences**, **Kotlinx Serialization**, **Coroutines & Flow**

## Install (No PC Required)
1. Download `app-release.apk` from the [**latest GitHub Release**](https://github.com/Shibmagit/origintoggle/releases/latest) and install it.
2. Start **Shizuku** via Wireless Debugging.
3. Open **OriginToggle**, tap **Grant** (Shizuku pill at top right), and run a device probe.

## Disclaimer
Non-root settings changes only. Read-only `ro.*` properties (such as `ro.system.vivo.tierlevel`) and hardware-locked features cannot be bypassed without root/unlocked bootloader. Always review toggles tagged `Experimental` or `Medium`.

## License
[MIT](LICENSE)
