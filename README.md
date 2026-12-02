# DS KARAOKE

Aplikasi karaoke Android TV dengan antarmuka hitam–ungu neon.

## Fitur tahap awal
- Antarmuka Android TV berbahasa Indonesia.
- Kolom pencarian karaoke.
- Pencarian YouTube melalui YouTube Data API v3.
- Pemutar video YouTube tertanam.
- Antrean lagu sederhana.
- Permintaan izin mikrofon sebagai persiapan fitur penilaian.

## Menyiapkan pencarian YouTube
1. Buat project di Google Cloud Console.
2. Aktifkan YouTube Data API v3.
3. Buat API key.
4. Di GitHub, buka Settings → Secrets and variables → Actions.
5. Tambahkan repository secret bernama YOUTUBE_API_KEY.
6. Jalankan workflow Build DS KARAOKE APK pada tab Actions.

Tanpa API key, aplikasi menyediakan tombol untuk membuka pencarian YouTube.

## Build APK
Buka tab Actions, pilih Build DS KARAOKE APK, lalu tekan Run workflow. Setelah selesai, unduh artifact DS-KARAOKE-debug dan ambil app-debug.apk.

## Catatan
Penilaian suara otomatis dan efek sorakan stadion belum diimplementasikan pada build awal. Penilaian yang adil memerlukan acuan nada/waktu lagu dan akses mikrofon yang kompatibel dengan perangkat Android TV. Pemutaran YouTube mengikuti ketentuan YouTube.
