<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/icon.svg"/>
    <img src="assets/readme/light/icon.svg" alt="Buge Files Icon" width="150"/>
  </picture>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/title.svg"/>
    <img src="assets/readme/light/title.svg" alt="Buge Files" width="300"/>
  </picture>
</p>

<p align="center">
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Android/android2.svg">
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Kotlin/kotlin2.svg">
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Github/github3.svg">
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/LicenceGPLv3/licencegplv32.svg">
</p>

**Buge Files** is a modern Android file manager application designed for efficient file browsing and storage management. Built with **Material Design 3 Expressive**, it offers a clean and intuitive interface for managing your device's files.

---

## Screenshots

<div align="center">

<img src="assets/readme/screenshots/1.png" alt="Buge Files screenshot 1" width="30%">
<img src="assets/readme/screenshots/2.png" alt="Buge Files screenshot 2" width="30%">
<img src="assets/readme/screenshots/3.png" alt="Buge Files screenshot 3" width="30%">
<img src="assets/readme/screenshots/4.png" alt="Buge Files screenshot 4" width="30%">
<img src="assets/readme/screenshots/5.png" alt="Buge Files screenshot 5" width="30%">
<img src="assets/readme/screenshots/6.png" alt="Buge Files screenshot 6" width="30%">

</div>

---

## Features

### Core Capabilities

| Feature                             | Description                                                                      |
| ----------------------------------- | -------------------------------------------------------------------------------- |
| **Material Design 3 Expressive** | Clean, system-themed interface that follows the latest Google Android design guidelines |
| **File Browsing**                   | Browse and manage files and folders with a modern card-style layout              |
| **Smart Categories**                | Automatically organize files by type for quick access                            |
| **Storage Overview**                | View storage usage with visual progress indicators                               |

### File Manager

- Browse internal storage with a clean, intuitive interface
- Open folders and navigate through the file system
- View file details including size and modification date
- Quick access to common file types through smart categories

### Smart Categories

- **Images**: JPEG, PNG, GIF, BMP, WebP, HEIC
- **Videos**: MP4, MKV, AVI, MOV, WMV, FLV, WebM
- **Music**: MP3, WAV, FLAC, AAC, OGG, M4A
- **Documents**: PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX, TXT, MD
- **Archives**: ZIP, RAR, 7Z, TAR, GZ, BZ2
- **APK**: Android application packages

### Settings

- Switch between multiple languages
- Light, Dark, or System default theme
- Toggle visibility of hidden files and folders

### Privacy & Security

- Clear file organization for better privacy management
- No unnecessary permissions required
- Local-only file access - your data stays on your device

---

## Requirements

| Requirement | Minimum Version        |
| ----------- | ---------------------- |
| Android OS | 8.0 (API 26) or higher |
| ROOT (optional) | Device has been rooted and authorized |

---

## Installation

[![Get it on GitHub](assets/readme/release/get-it-on-github.svg)](https://github.com/BugeStudioTeam/Buge-Files/releases) [![Get it on Telegram](assets/readme/release/get-it-on-telegram.svg)](https://t.me/bugestudio) [![Get it on F-Droid](assets/readme/release/get-it-on-fdroid.svg)](https://f-droid.org/packages/com.buge.files/)

---

## Build

### Requirements

- JDK 17
- Android NDK (optional, only few versions need it)
- Android SDK

### Build command

```bash
# Linux
./gradlew assembleRelease # build release apk
./gradlew assembleDebug # build debug apk

# Windows
gradlew.bat assembleRelease # build debug apk
gradlew.bat assembleDebug # build debug apk
```

### Signature

Create file: `/keystore.properties`
```bash
storeFile=keystore.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

Generate your own `keystore.jks` and place it at `/app/keystore.jks`

---

## Star History

<a href="https://www.star-history.com/?repos=BugeStudioTeam%2FBuge-Files&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=BugeStudioTeam/Buge-Files&type=date&theme=dark&legend=top-left&sealed_token=eUhhIDMtzo84WGxIis4Eu702prjjYEt9SdUtnY5PV1v6RoMWW9fvR5ROcR1eiKO_sqDgKpngiIY6FbCkevTi4Hp8ntCIHWEf_MHB9XkHwXrUt-ESAI9DFQ" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=BugeStudioTeam/Buge-Files&type=date&legend=top-left&sealed_token=eUhhIDMtzo84WGxIis4Eu702prjjYEt9SdUtnY5PV1v6RoMWW9fvR5ROcR1eiKO_sqDgKpngiIY6FbCkevTi4Hp8ntCIHWEf_MHB9XkHwXrUt-ESAI9DFQ" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=BugeStudioTeam/Buge-Files&type=date&legend=top-left&sealed_token=eUhhIDMtzo84WGxIis4Eu702prjjYEt9SdUtnY5PV1v6RoMWW9fvR5ROcR1eiKO_sqDgKpngiIY6FbCkevTi4Hp8ntCIHWEf_MHB9XkHwXrUt-ESAI9DFQ" />
 </picture>
</a>

---

## Support

If you find Buge Files useful, consider supporting the project.<br>
Your support helps keep development going!

<p align="center">
  <a href="https://bugestudio.website/support/">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/support.svg"/>
      <img src="assets/readme/light/support.svg" alt="Support Us"/>
    </picture>
  </a>
</p>

---

## License

This project is licensed under the **GNU General Public License v3.0**.
