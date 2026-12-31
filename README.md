# OriginToggle

A polished, **no-root, Shizuku-powered** Android app that probes your phone first, shows honest capability badges, and safely toggles hidden OriginOS & universal Android features — with exact backups, reboot-persistence verification, and **4 full switchable UI styles**.

> **Status:** `v0.2.0-beta.1` test build (CI artifact only). **No public GitHub Release** will be published until real-device APK testing on `PD2445F_EX_A_16.1.20.1.W30` (iQOO Z10x 5G) is complete.

## 4 Built-In UI Styles
Switch live in the **Style Studio** tab (plus Light / Dark / System & Pure AMOLED Black):
- **Material 3** — expressive tonal depth & Android dynamic colors
- **OriginOS** — layered frosted glass surfaces, specular borders & elastic spring motion
- **Pixel OS** — calm pastel rhythm, spacious rounded pills & crisp hierarchy
- **Nothing OS** — stark monochrome, dotted canvas grid, crisp `1 dp` wireframe borders & signature red indicator dot

## Features
- **Liquid-Glass Clock Studio (Screenshot-Verified on `PD2445F_EX`):** switch `s7-4x4` (wide serif), `s8-2x5` (vertical stacked sans), and `s9-2x5` (alt), adjust live `#AARRGGBB` opacity (`20%–100%`), pick separate hour/minute glass colors, and preserve `front_type` & `wallpaper_apply_info_lock` so AI Depth stays safe.
- **Typed `content insert` Engine:** writes integer flags with `value:i:` so SystemUI observers (like `clock_seconds`, verified live!) respond immediately, with optional `am force-stop` package reload.
- **Probe-First Capability Badges:** `Ready`, `Experimental`, `Active`, `Verified`, `Locked` (e.g., LCD vs. AMOLED AOD, read-only `ro.system.vivo.tierlevel`).
- **Declarative Multi-Phone Catalog:** `app/src/main/assets/catalog/features.json` scales across Vivo/iQOO & general Android 12–16 devices.
- **Dynamic SuperX Discovery:** auto-discovers `superx_notification_*` keys present in your build.
- **Guarded Lock Screen Glass Patcher:** safely patches `time_view.glass` inside `lock_screen_theme_id_os` with full JSON backup.
- **Live Inspector:** RMS 60 Hz throttle detector (`vivo_rms_active_request_reason`), supported Hz modes, SurfaceFlinger blur, bypass charging & 4D game vibration checks.
- **Safety Vault:** automatic exact pre-write backups (`UNSET` keys deleted on revert), **Reboot-Persistence Verifier** (`Stuck` / `Pending reboot` / `Reset by OS`), 1-tap **Panic Revert All**, and **privacy-redacted report export**.

## Tech Stack
- **Kotlin** + **Jetpack Compose** + **Gradle (Kotlin DSL)**
- **Shizuku API** (`13.1.5`) with typed AIDL `UserService` (`UID 2000`)
- **DataStore Preferences**, **Kotlinx Serialization**, **Coroutines & Flow**

## Build With No PC (GitHub Actions)
1. Open the **Actions** tab → **Build Debug APK (No Release)**.
2. Download the **`OriginToggle-debug-apk`** artifact from the latest green run.
3. Install on your phone, start **Shizuku** via Wireless Debugging, open OriginToggle, tap **Grant**, then **Probe**.

## Disclaimer
Non-root settings changes only; read-only `ro.*` properties (like `ro.system.vivo.tierlevel`) cannot be modified without root. Always review items tagged `Experimental` or `Medium`.
