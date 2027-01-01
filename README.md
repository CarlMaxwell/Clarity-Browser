<div align="center">

# Clarity Browser

**A simple, privacy-focused Android browser powered by Mozilla GeckoView and Jetpack Compose.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Engine](https://img.shields.io/badge/Engine-GeckoView-FF7139?logo=firefox-browser&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)
## Acknowledgments
Built with development and release assistance from **Gemini**.

</div>

---

Clarity is a lightweight, open-source browser built to stay out of your way—focused on privacy, smooth everyday browsing, and useful essentials without the bloat. It's an independent project still growing, so feedback, bug reports, and ideas are always welcome.

## Features

- **GeckoView Engine** — Modern web compatibility with Strict Tracking Protection enabled by default and private browsing tabs.
- **Firefox WebExtensions** — Install and manage signed `.xpi` extensions from local files or direct URLs.
- **Encrypted Password Vault** — Hardware-backed local storage (`AES-256-GCM` via Android Keystore) with CSV/JSON import and autofill.
- **Smart Tab Management** — Memory-aware background tab hibernation and configurable auto-close schedules.
- **Clean Everyday Tools** — Floating bottom bar,pull-to-refresh, and fullscreen video.

## Download

Grab the latest signed APK from the **[Releases](../../releases)** page.

| Build | Best For |
| :--- | :--- |
| **`arm64-v8a`** | Most modern Android phones *(recommended)* |
| **`armeabi-v7a`** | Older 32-bit Android devices |
| **`x86_64`** | Android emulators & x86 Chromebooks |
| **`universal`** | Works on all devices *(larger download)* |

### Linux

An unofficial RPM launcher is available at **[clarity-browser-linux](https://github.com/TwoTimeMilestone4/clarity-browser-linux)**. It runs Clarity Browser on Linux through Waydroid and supports Fedora and openSUSE.

Requirements:

- A Wayland session
- A kernel with Android binder support
- `waydroid`, `curl`, and `python3`

On openSUSE, Waydroid is provided by the [Emulators:Waydroid repository](https://en.opensuse.org/Portal:Waydroid), not the default repositories.

```bash
# Fedora
sudo dnf install ./clarity-browser-linux-*.noarch.rpm

# openSUSE
sudo zypper addrepo \
  https://download.opensuse.org/repositories/Emulators:/Waydroid/openSUSE_Tumbleweed/ \
  Emulators:Waydroid
sudo zypper refresh
sudo zypper install waydroid curl python3
sudo zypper install --allow-unsigned-rpm ./clarity-browser-linux-*.noarch.rpm

# Initialize Waydroid once, then launch Clarity
sudo waydroid init
clarity-browser
```

> **Coming soon:** Package repositories (including COPR) for easier installation and updates.

### APK Verification

You can verify official builds using [AppVerifier](https://github.com/soupslurpr/AppVerifier) or `apksigner` against this signing certificate fingerprint:

    **SHA-256:** `28:20:8B:34:A2:C0:18:C9:08:5C:FC:28:95:CA:88:82:EF:CC:C0:55:E6:61:D7:CD:20:0F:3D:33:01:02:0A:A3`

## Building from Source

1. Clone this repository and open it in **Android Studio**.
2. Let Gradle sync the GeckoView and Jetpack Compose dependencies.
3. Build or run the `debug` variant on a device or emulator.

## License

Clarity Browser is open-source software licensed under the [Apache License 2.0](LICENSE).
