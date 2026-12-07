# Antigravity Pocket (GrapitiPorabel)

Aplikasi Android (Kotlin + Jetpack Compose) untuk mengakses proyek & chat AI coding saat PC mati.

## Fitur Utama
1. **Chat AI (Gemini API)** — Berjalan langsung dari HP menggunakan Gemini API Key (`gemini-2.5-flash`, `gemini-2.5-pro`, `gemini-2.0-flash`), dengan riwayat chat tersimpan lokal di SQLite.
2. **Proyek GitHub** — Browse repository, lihat file kode, edit & commit langsung ke GitHub, serta **Pin ke Chat** agar AI memahami konteks kode proyek Anda saat PC mati.
3. **Antigravity Portal (`antigravity.google`)** — Akses web portal resmi Google Antigravity untuk Remote Agents Cloud atau Remote Control saat PC menyala.
4. **Auto-Build APK di GitHub Actions** — Setiap push ke `main` otomatis menjalankan unit test dan menghasilkan artifact `AntigravityPocket-debug-apk`.

## Cara Download APK
Buka tab **Actions** di repository GitHub ini -> pilih workflow run terbaru -> download artifact **AntigravityPocket-debug-apk**.
