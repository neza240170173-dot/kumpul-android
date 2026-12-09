# Kumpul (Android native: Kotlin + Jetpack Compose + Supabase)

Memakai proyek Supabase dan database yang sama dengan versi Flutter (schema.sql tidak berubah).

Bangun dan pasang ke HP lewat kabel USB:

    .\gradlew.bat installDebug

Lalu buka aplikasi "Kumpul" di HP, atau:

    adb shell am start -n com.kumpul.app/.MainActivity

Struktur kode: app/src/main/java/com/kumpul/app/
  MainActivity.kt        pintu masuk + pemilihan layar
  MainViewModel.kt       login, daftar server, buat/gabung server
  ServerController.kt    channel, anggota, pesan, realtime untuk satu server
  data/                  model, klien Supabase, akses database (Repo)
  ui/                    tema, komponen, layar login/server/chat
