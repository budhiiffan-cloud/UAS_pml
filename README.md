# Tamafarm Mobile Android (UAS Pemrograman Mobile Lanjut)

Aplikasi Mobile Android (**Kotlin + Jetpack Compose**) untuk proyek **Tamafarm** (`iffan.budhi.uas_pml`), terintegrasi dengan backend Laravel & web React Tamafarm.

## Menjalankan Proyek di Android Studio (Untuk Anggota Kelompok)
1. Clone repositori ini dan buka folder proyek di **Android Studio**.
2. Pastikan file `app/google-services.json` tersedia (sudah disertakan untuk proyek Firebase `tamafarm-f6191`).
3. Buka file `local.properties` di root proyek, lalu tambahkan isi dari `local.properties.example` di bawah baris `sdk.dir=...`:
   ```properties
   TAMAFARM_BASE_URL=http://10.0.2.2:8088/
   SUPABASE_URL=https://djachmaybwshyyuoawpm.supabase.co
   SUPABASE_PUBLISHABLE_KEY=sb_publishable_H-V6lbmdosQt_ofWjg_MqQ_ZkVfUxl6
   SUPABASE_PROOF_BUCKET=bukti-pembayaran
   TAMAFARM_AES_KEY=TamafarmUasPml2026SecureAesKey32
   ```
4. Jalankan backend Tamafarm (`docker compose up -d` di repo `Tamafarm-Backend`, port `8088`).
5. Untuk demo di **HP fisik**, atur URL server dari menu **Akun -> Pengaturan & Keamanan Sistem** (isi URL Cloudflare Tunnel / IP laptop / `http://localhost:8088/` via `adb reverse tcp:8088 tcp:8088`).
