# Susui

Pendamping menyusui & perawatan bayi baru lahir untuk Android — pengingat menyusui, catatan sesi, dan ensiklopedia berbasis bukti dengan ilustrasi 2D. Bahasa Indonesia, offline-first, tanpa akun.

- Paket: `id.zoldy.susui`
- Versi: 1.0.9 (versionCode 10900)
- Android: 8.0+ (minSdk 26), targetSdk 35, compileSdk 36
- Teknologi: Kotlin 2.1.21, Jetpack Compose (Material 3), Room 2.7.1 (KSP), AlarmManager, Gradle 8.11.1

## Fitur

- **Onboarding** — tiga layar saat pertama kali dibuka: perkenalan timer/pengingat/ensiklopedia, daftar periksa izin (notifikasi, alarm tepat waktu, layar kunci, baterai) dengan tombol langsung ke pengaturan sistem, dan ringkasan privasi. Bisa dilewati; pengguna lama tidak melihatnya.
- **Splash screen** — latar krem (gelap saat mode gelap) dengan lambang hati Susui di Android 12+ dan jendela peluncuran untuk versi lama; ikon adaptif sudah menyertakan layer `monochrome` untuk ikon bertema.
- **Beranda** — ilustrasi storybook bergerak di bagian atas (napas pelan, cahaya jendela, bokeh, hati kecil, dan kilau lembut; berhenti saat aplikasi tidak di depan atau animasi sistem dimatikan), ringkasan hari ini, pengingat berikutnya, tombol `Mulai timer` / `Catat manual`, catatan terakhir, dan pintasan panduan.
- **Timer menyusui** — pilih sisi (disarankan otomatis dari sisi terakhir), timer berjalan per detik, `Ganti sisi` (menit sebelum ganti sisi pertama tercatat untuk sisi pertama, sisanya untuk sisi lain — tampil sebagai `Kiri x mnt · Kanan y mnt` di Riwayat dan rekap), `Selesai & simpan` → jadi catatan dan jadwal pengingat dihitung ulang. Sesi tetap tersimpan bila aplikasi ditutup atau perangkat reboot; durasi dibulatkan ke menit terdekat (minimal 1, maksimal 240 menit). Saat timer berjalan, muncul notifikasi berjalan senyap dengan chronometer serta tombol `Ganti sisi` dan `Selesai` yang bekerja tanpa membuka aplikasi; notifikasi dipulihkan setelah reboot.
- **Widget layar utama** — `Susui · Timer`: saat idle menampilkan ringkasan hari ini dan tombol `Mulai timer`; saat timer berjalan menampilkan chronometer, sisi aktif, `Ganti sisi`, dan `Selesai`. Semua aksi berjalan langsung dari launcher dan widget diperbarui setelah timer, catatan, atau pengingat berubah.
- **Tile Pengaturan Cepat (Quick Settings)** — `Susui`: satu ketukan di panel notifikasi untuk memulai timer (sisi disarankan otomatis) saat idle, atau menyelesaikan & menyimpan sesi yang berjalan; label tile ikut menunjukkan status (`Mulai timer` / `Selesai · sisi`).
- **Catat menyusui** - sisi kiri/kanan/keduanya, waktu mulai (bisa diubah, waktu masa depan > 1 menit digulung ke kemarin), durasi preset 10-30 menit atau `Lainnya` (1-240, opsional), dan **memo opsional** (maks. 200 karakter, misalnya keluhan atau kondisi menyusui). Bisa diedit dan dihapus dengan `Urungkan`. Mengubah durasi saat edit menghapus rincian menit per-sisi catatan itu.
- **Riwayat** — filter rentang `Semua` / `7 hari` / `30 hari`, rekap 7 hari berupa grafik batang (total sesi, total menit, rata-rata menit/hari, jumlah hari aktif; batang hari ini lebih tegas), lalu catatan dikelompokkan per hari dengan ringkasan jumlah sesi, total menit, dan waktu menyusui terakhir.
- **Pengingat** — satu pengatur dengan alarm:
  - Interval 30–360 menit (langkah 15, bawaan **2 jam 30 menit**) dihitung dari waktu mulai sesi terakhir.
  - Sisi berikutnya bergilir otomatis atau dipilih manual.
  - Tunda 10 / 15 / 30 / 60 menit: layar alarm menampilkan empat tombol tunda; notifikasi memakai satu tombol `Tunda <lama> mnt` sesuai pengaturan `Lama tunda` (bawaan 15 menit). Jam tenang 22.00–05.00, mode getar, pilihan nada.
  - Alarm penuh dengan layar kunci (`USE_FULL_SCREEN_INTENT`) plus notifikasi aksi `Catat` dan tombol tunda.
  - Tes notifikasi alarm langsung dari tab Pengingat atau menu `Notifikasi & alarm` di Pengaturan (bunyi, getar, dan tampilan sesuai pengaturan).
  - Dijadwalkan ulang setelah reboot, pembaruan aplikasi, perubahan waktu/zona waktu, dan saat izin berubah.
- **Ensiklopedia** — 17 panduan bawaan (9 Menyusui, 8 Newborn, termasuk `Makanan & minuman untuk Bunda menyusui`) yang bisa dicari, dengan ilustrasi 2D gaya storybook hangat, langkah bergambar, kartu perbandingan perlekatan, daftar periksa, dan rujukan sumber (AAP, WHO/UNICEF, Kemenkes RI, CDC, ACOG, Cochrane/ABM, WHO IMCI). Panduan pilihan: `cara-menyusui-yang-benar` dan `tidur-aman-abc`. Panduan `tanda-bahaya-newborn` menampilkan kartu darurat `Telepon 119`.
- **Pengaturan** — tema (Sistem/Terang/Gelap), ukuran teks (Normal/Besar/Sangat besar), pembaruan konten otomatis (harian, bisa dibatasi Wi-Fi), pembaruan aplikasi lewat GitHub Releases, menu **Notifikasi & alarm** (izin notifikasi & alarm, pengaturan kanal `Notifikasi alarm` di sistem, `Tes notifikasi alarm`, pintasan pengaturan baterai), ekspor catatan ke CSV untuk bidan/dokter (UTF-8 dengan BOM, kolom Tanggal, Waktu mulai, Sisi, Durasi (menit), Waktu selesai, Menit kiri, Menit kanan, Memo) atau bagikan langsung lewat WhatsApp/email (`Bagikan CSV`), cadangkan/pulihkan file JSON lokal, hapus semua catatan, tentang/sumber/lisensi/privasi.

## Privasi

> Internet hanya dipakai untuk mengambil pembaruan konten dan aplikasi. Tanpa akun, iklan, atau pelacakan.

- Catatan menyusui (Room) dan pengaturan (SharedPreferences) tersimpan lokal di perangkat. `allowBackup=false`, `dataExtractionRules` mengecualikan cloud backup & transfer perangkat (Android 12+), tidak ada sinkronisasi cloud.
- Cadangan hanya ditulis ke file yang dipilih pengguna lewat Storage Access Framework.
- Tidak ada analytics, crash reporting, atau iklan. `usesCleartextTraffic=false`; pembaruan konten diunduh lewat HTTPS.
- Izin yang diminta: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `WAKE_LOCK`, `REQUEST_INSTALL_PACKAGES` (hanya untuk memasang APK pembaruan yang disetujui pengguna).

## Pembaruan

### Konten (ensiklopedia)

- Sumber: `BuildConfig.CONTENT_BASE_URL`, bawaan `https://raw.githubusercontent.com/alphacasss/susui/main/content-pack/`.
- Format: `manifest.json` (`schema`, `version`, `updated`, `file`, `sha256`) + `encyclopedia.json` dengan skema yang sama seperti aset bawaan `app/src/main/assets/content/encyclopedia_v1.json`.
- Pemeriksaan otomatis maksimal sekali per 24 jam saat aplikasi dibuka (bila `Pembaruan konten otomatis` aktif dan syarat Wi-Fi terpenuhi), atau manual lewat `Pengaturan → Perbarui konten sekarang`.
- Unduhan diverifikasi SHA-256, ditulis atomik, dan divalidasi sebelum dipakai. Bila gagal, konten lama tetap dipakai. Versi yang berhasil dipasang disimpan di penyimpanan aplikasi dan menang atas aset bawaan.
- Aplikasi hanya membaca `manifest.json` dan file yang ditunjuk field `file` di dalamnya.
- Folder `content-pack/` di repo ini adalah kanal pembaruan konten di cabang `main`. Saat ini live: **v2, 17 artikel, 2027-01-02** (`sha256` `04f59030…0088`). Sejak rilis APK v1.0.5, aset bawaan juga v2 (identik dengan `content-pack/encyclopedia.json`; dijaga oleh `BundledContentTest`). Setiap kali konten berubah: naikkan `version` dan `updated` di `encyclopedia.json` + `manifest.json`, hitung ulang `sha256`, commit, dan push ke `main`. Salin ke aset bawaan hanya saat rilis APK berikutnya:

```powershell
# dari folder susui
$h = (Get-FileHash content-pack\encyclopedia.json -Algorithm SHA256).Hash.ToLower()
# perbarui "version", "updated", "sha256" di content-pack\manifest.json
# untuk rilis APK berikutnya, salin ke aset bawaan:
Copy-Item content-pack\encyclopedia.json app\src\main\assets\content\encyclopedia_v1.json -Force
```

### Aplikasi (APK)

- Sumber: GitHub Releases repo `alphacasss/susui` (`BuildConfig.UPDATE_REPO`). Rilis diambil dari `releases/latest`. Bila API GitHub gagal atau kena batas kuota (403/5xx/timeout), aplikasi memakai pengalihan `github.com/<repo>/releases/latest` → `github.com/<repo>/releases/tag/<tag>` lalu menyusun URL aset `releases/download/<tag>/Susui-<tag>.apk` (tanpa catatan rilis) — tidak butuh token maupun kuota API.
- Tag rilis wajib `vX.Y.Z` (contoh `v1.1.0`). `versionCode` dihitung dari tag: `major × 10000 + minor × 100 + patch` (v1.1.0 → 10100). Versi dianggap lebih baru hanya jika `versionCode` tag > `versionCode` terpasang.
- Aset rilis wajib bernama `Susui-v*.apk` (contoh `Susui-v1.1.0.apk`). Catatan rilis di badan rilis ditampilkan di dialog pembaruan. Unduhan memakai `browser_download_url` (`github.com/.../releases/download/...`) agar tidak memakai kuota API; URL aset API hanya cadangan.
- Pemeriksaan otomatis: maksimal sekali per 15 menit, dievaluasi ulang setiap aplikasi kembali ke foreground dan oleh penanda foreground tiap 60 detik selama aplikasi terbuka (`UpdatePolicy.FOREGROUND_TICK_MS`); setelah versi aplikasi baru dipasang, cek pertama langsung berjalan tanpa menunggu 15 menit (`appCheckedVersion`). Bila ada versi baru, dialog `Versi baru tersedia` muncul sendiri tanpa menekan tombol. Dialog tidak bisa hilang karena ketukan di luar atau tombol Back - pilihan hanya `Unduh & pasang`, `Buka di GitHub`, atau `Nanti` (tunda 24 jam). Rilis yang sudah diketahui ditawarkan lagi saat foreground/tick berikutnya bila dialog ditutup tanpa `Nanti`, atau begitu masa tunda habis, tanpa menunggu cek jaringan berikutnya. Layar `Pembaruan aplikasi` juga otomatis memeriksa ulang saat dibuka bila hasil terakhir sudah lebih dari 30 detik (jadi kartu `Kamu memakai versi terbaru` lama tidak tertinggal). Cek yang gagal (offline, timeout, rate limit) tidak dihitung sebagai cek selesai; aplikasi mencoba lagi paling cepat 5 menit kemudian (`UpdatePolicy.RETRY_MS`) saat foreground/tick berikutnya. Setiap permintaan memakai cache-buster `?_=waktu` + header `Cache-Control: no-cache` / `Pragma: no-cache` agar cache operator/proxy tidak menyajikan `releases/latest` versi lama.
- Alur: dialog `Versi baru tersedia` → `Unduh & pasang` atau `Buka di GitHub`. APK diunduh ke cache aplikasi, diverifikasi (paket & versionCode), lalu pemasangan lewat dialog sistem (`REQUEST_INSTALL_PACKAGES` + FileProvider). Tidak ada pemasangan diam-diam. Opsi `Nanti` menunda dialog untuk versi tersebut selama 24 jam.
- Token GitHub opsional untuk repo privat/rate limit: tambahkan `github.token=...` di `local.properties` (tidak ikut ter-commit). Token ditanam di `BuildConfig`, jadi jangan pakai token dengan izin tulis pada rilis publik.

### `local.properties` (tidak di-commit)

```properties
sdk.dir=C\:\\Users\\<nama>\\AppData\\Local\\Android\\Sdk
susui.update.repo=alphacasss/susui
# opsional
# susui.content.baseUrl=https://raw.githubusercontent.com/alphacasss/susui/main/content-pack/
# github.token=ghp_...
keystore.password=...
keystore.alias=susui
keystore.alias.password=...
```

## Membangun

Butuh JDK 17 dan Android SDK Platform 36.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug   # tes JVM + APK debug
.\gradlew.bat assembleRelease lint               # APK rilis + laporan lint
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`
- APK rilis: `app/build/outputs/apk/release/app-release.apk` (ditandatangani keystore rilis di `keystore/susui.jks`; bila keystore belum ada, build rilis memakai kunci debug dan tidak bisa dipakai untuk memperbarui versi terpasang).

## Struktur

```
app/src/main/java/id/zoldy/susui/
  MainActivity.kt, SusuiApplication.kt, AppContainer.kt, SusuiViewModel.kt
  data/         Room, SettingsStore, BackupCodec, FeedingCsv, FeedingMath, FeedingTimer, SusuiFormat
  reminder/     ReminderPolicy, ReminderCoordinator, ReminderScheduler, AlarmReceiver, BootReceiver, NotificationHelper, TimerActionReceiver, TimerActions
  encyclopedia/ EncyclopediaModels, EncyclopediaParser, EncyclopediaRepository, EncyclopediaSearch, ContentUpdateManager
  update/       Version, ReleaseParser, UpdatePolicy, AppUpdateChecker, AppUpdateManager, ApkDownload, ApkInstaller
  widget/       SusuiWidget, SusuiWidgetProvider (widget layar utama RemoteViews)
  tile/         TimerTileService (tile Pengaturan Cepat)
  ui/           SusuiRoot, theme, components, onboarding, home, record, history, reminder, alarm, encyclopedia, settings
app/src/main/assets/content/encyclopedia_v1.json    konten bawaan (17 artikel, v2)
app/src/main/assets/licenses/OFL-PlusJakartaSans.txt
app/src/main/res/drawable-nodpi/                    10 ilustrasi JPG (960×600 / 1056×512; latch 480×328), tepi menyatu dengan latar krem
content-pack/                                       manifest.json + encyclopedia.json untuk kanal pembaruan konten
design/illustrations/                               sumber SVG ilustrasi lama
design/illustrations/ai/                            sumber JPG resolusi penuh dari Gemini (lokal, di-.gitignore)
docs/superpowers/                                   spesifikasi & rencana implementasi
```

## Pengujian

- **Unit test JVM** (tanpa perangkat): `ReminderPolicyTest`, `BackupCodecTest`, `FeedingCsvTest`, `FeedingMathTest`, `FeedingTimerTest`, `EncyclopediaParserTest`, `EncyclopediaSearchTest`, `BundledContentTest`, `ContentManifestTest`, `ContentUpdateEngineTest`, `VersionTest`, `ReleaseParserTest`, `AppUpdateCheckerTest`, `UpdatePolicyTest`, `RecordTimeRulesTest`.
- **Belum diuji di perangkat/emulator**: lingkungan build ini tidak memiliki emulator atau perangkat Android. Karena itu alur berikut wajib dicek manual sebelum rilis publik.

### Daftar cek manual di perangkat

1. Pasang APK baru (hapus data dulu untuk menguji onboarding). Saat dibuka: splash krem dengan lambang hati (Android 12+), lalu onboarding 3 layar. Coba `Lewati` dan coba selesaikan sampai `Mulai pakai Susui`; di layar izin pastikan tiap tombol membuka pengaturan sistem yang benar dan status berubah menjadi centang saat kembali. Setelah selesai, buka lagi aplikasi — onboarding tidak boleh muncul lagi. Pasang di atas data lama: onboarding tidak boleh muncul. Pastikan Beranda tampil tanpa crash. Kartu ilustrasi di atas beranda bergerak halus; matikan animasi sistem lalu buka lagi — ilustrasi harus diam (statis).
2. `Catat menyusui`: simpan sesi (sisi, waktu, durasi preset dan `Lainnya`), edit, hapus, lalu `Urungkan` dari snackbar. Timer: tekan `Mulai timer`, pilih sisi, pastikan timer berjalan tiap detik dan **notifikasi berjalan** muncul di panel notifikasi dengan chronometer serta tombol `Ganti sisi` / `Selesai`. Coba `Ganti sisi` dari notifikasi (label sisi di notifikasi ikut berubah), lalu `Selesai` dari notifikasi tanpa membuka aplikasi (catatan tersimpan, notifikasi hilang, pengingat dihitung ulang). Ulangi lewat tombol di aplikasi: `Ganti sisi` (catatan akhir harus `Kedua sisi`), `Selesai & simpan` (catatan muncul dengan sisi & durasi benar dan pengingat dihitung ulang), tutup paksa aplikasi saat timer berjalan lalu buka lagi (timer lanjut dari waktu mulai dan notifikasi kembali), reboot saat timer berjalan (notifikasi kembali setelah dibuka/reboot), dan `Batalkan timer` (tidak ada catatan baru, notifikasi hilang).
2b. Widget: tambahkan widget `Susui · Timer` ke layar utama. Saat idle harus tampil ringkasan hari ini dan `Mulai timer`; tekan `Mulai timer` → timer mulai dan widget berganti ke chronometer + `Ganti sisi` + `Selesai`. Uji ketiga tombol dari launcher, lalu buka aplikasi untuk memastikan statusnya sama. Tambah/edit/hapus catatan dan ubah interval pengingat — teks ringkasan dan jam `Pengingat` di widget harus ikut berubah. Uji juga widget di mode gelap launcher (widget tetap memakai palet kremnya sendiri).
2d. Riwayat filter: pilih `7 hari` lalu `30 hari` lalu `Semua`; daftar catatan harus tersaring sesuai rentang, rekap 7 hari tetap tampil, dan bila rentang kosong muncul pesan `Tidak ada catatan di rentang ini`.
2b2. Tile Pengaturan Cepat: tarik panel notifikasi → edit tile → tambahkan `Susui`. Saat idle label tile `Mulai timer`; ketuk → timer mulai, tile aktif dengan label `Selesai · sisi`. Ketuk lagi → sesi selesai & tersimpan, notifikasi timer hilang. Uji juga saat layar terkunci (bila tile diizinkan di layar kunci) dan pastikan label tile berubah ketika timer dimulai/diganti/dihentikan dari aplikasi, widget, atau notifikasi.
2c. Riwayat: setelah ada catatan beberapa hari (atau ubah tanggal catatan), kartu `Rekap 7 hari` harus tampil dengan 7 batang Sen–Min (atau sesuai hari), angka menit di atas batang, batang hari ini lebih tegas, dan total/rata-rata cocok dengan daftar. Bila tidak ada catatan dalam 7 hari, kartu tidak tampil.
3. Pengingat: aktifkan, izinkan notifikasi + alarm tepat waktu. Set `interval` 30 menit, catat sesi, pastikan alarm berbunyi pada waktu mulai + interval; coba tombol tunda di notifikasi (label mengikuti `Lama tunda`, bawaan `Tunda 15 mnt`) dan pilih `Lama tunda` 10/30/60 menit di tab Pengingat, lalu pastikan alarm berikutnya bergeser sesuai durasi.
4. Kunci layar, tunggu alarm: layar alarm penuh muncul (izin `USE_FULL_SCREEN_INTENT`), tombol `Catat` dan empat tombol tunda `10 mnt`, `15 mnt`, `30 mnt`, `60 mnt` bekerja.
5. Jam tenang: aktifkan 22.00–05.00, pastikan alarm di dalam rentang memakai mode senyap/getar.
6. Reboot perangkat, pastikan pengingat dijadwalkan ulang. Ubah zona waktu/jam, pastikan jadwal menyesuaikan.
7. Ensiklopedia: cari kata (mis. `perlekatan`, `tidur aman`), buka artikel, ganti segmen Menyusui/Newborn, filter kategori, buka `tanda-bahaya-newborn`, tekan `Telepon 119` (harus membuka dialer), buka `Lihat rujukan` dan tautan sumber, bagikan panduan.
8. Pengaturan: ganti tema dan ukuran teks, pastikan seluruh layar mengikuti. Matikan ketuk `Izin notifikasi & alarm` untuk melihat kartu peringatan izin. Di menu `Notifikasi & alarm`, buka `Notifikasi alarm` (harus membuka halaman kanal alarm di pengaturan sistem) dan tekan `Kirim` pada `Tes notifikasi alarm` (notifikasi contoh harus muncul dengan bunyi/getar sesuai nada & getaran; juga tersedia di tab Pengingat).
9. Ekspor CSV: di Pengaturan › Data tekan `Ekspor CSV`, simpan file, buka di aplikasi spreadsheet — header `Tanggal,Waktu mulai,Sisi,Durasi (menit),Waktu selesai,Menit kiri,Menit kanan,Memo`, baris urut dari yang terlama, catatan tanpa durasi punya kolom durasi & selesai kosong, memo dan rincian per-sisi ikut bila ada; uji juga isi memo di form catatan lalu pastikan muncul di baris Riwayat dan file CSV; bila belum ada catatan, baris `Ekspor CSV` nonaktif. Cadangkan ke file, hapus semua catatan, pulihkan dari file, pastikan jumlah catatan kembali. Coba file JSON rusak: harus muncul `File cadangan tidak dikenali` tanpa menghapus data. Uji `Bagikan CSV`: pilih aplikasi tujuan (WhatsApp/email/drive), file CSV harus terkirim dengan nama `susui-catatan-YYYY-MM-DD-HHMM.csv` dan isi sama dengan hasil `Ekspor CSV`; bila belum ada catatan, baris `Bagikan CSV` nonaktif.
10. Pembaruan konten: tekan `Perbarui konten sekarang` (butuh jaringan). Dengan pack live v2, harus muncul `Konten diperbarui ke v2` dan artikel `Makanan & minuman untuk Bunda menyusui` muncul di domain Menyusui; status berubah jadi `Konten v2 · 2 Jan 2027 · diperbarui`. Tekan lagi: `Konten sudah versi terbaru`. Bila server tidak tersedia, harus muncul pesan gagal dan konten lama tetap tampil.
11. Pembaruan aplikasi: tekan `Periksa sekarang`. Bila rilis belum ada, harus muncul pesan bahwa versi terbaru sudah dipakai atau gagal terhubung. Setelah rilis GitHub tersedia, uji `Unduh & pasang` (URL `browser_download_url`), dialog izin pemasangan, dan `Buka di GitHub`. Uji juga auto-cek: pasang versi lebih lama, buka aplikasi dalam keadaan offline (tidak boleh menandai cek harian selesai), lalu buka lagi setelah online - dialog `Versi baru tersedia` harus muncul tanpa menunggu 24 jam (maks. 5 menit setelah gagal, maks. 15 menit setelah cek sukses terakhir, atau langsung saat aplikasi baru dipasang). Biarkan aplikasi tetap terbuka saat rilis baru muncul - dialog harus muncul dalam ±1-15 menit tanpa keluar-masuk aplikasi. Ketuk di luar dialog atau tekan Back - dialog harus tetap tampil; `Nanti` menyembunyikannya 24 jam lalu menawarkannya lagi otomatis. Uji juga buka layar `Pembaruan aplikasi` saat sudah ada rilis baru: layar harus otomatis menampilkan `Memeriksa pembaruan…` lalu kartu versi baru tanpa menekan `Periksa sekarang`.
12. Matikan jaringan: semua fitur lokal dan konten harus tetap berjalan.

## Catatan untuk peninjau

- **Konten medis**: 17 artikel (bawaan v2; 1 artikel `Makanan & minuman untuk Bunda menyusui` ditambahkan lewat kanal pembaruan konten) ditulis dengan bahasa sederhana berdasarkan pedoman publik yang dirujuk di tiap artikel dan halaman Tentang. Konten **belum ditinjau bidan/dokter** dan tidak diklaim demikian di aplikasi. Lakukan tinjauan klinis sebelum rilis publik.
- **Ilustrasi**: 10 ilustrasi 2D gaya storybook hangat (v1.0.1) dibuat dengan bantuan Gemini (Nano Banana) mengikuti referensi gaya pengguna; berkas JPG ada di `res/drawable-nodpi/`, sumber resolusi penuh di `design/illustrations/ai/` (tidak di-commit). SVG lama di `design/illustrations/` tidak lagi dipakai aplikasi. Bukan foto dan bukan gambar berlisensi pihak ketiga.
- **Lisensi**: Plus Jakarta Sans (SIL OFL 1.1, berkas lisensi dibundel di aset); pustaka AndroidX/Kotlin/Material Icons (Apache 2.0); ikon vektor khusus di `ui/components/AppIcons.kt`.
- **Keystore & token**: `keystore/susui.jks` dan `local.properties` tidak di-commit (lihat `.gitignore`). Jangan menaruh token GitHub atau kata sandi di file yang dilacak git.
- **Keterbatasan lingkungan**: tidak ada emulator/perangkat, sehingga verifikasi terbatas pada unit test JVM, build lint, dan pemeriksaan statis. Daftar cek manual di atas adalah gerbang rilis.
- **Status verifikasi terakhir (v1.0.8)**: `testDebugUnitTest` 122 tes / 15 suite lulus; `assembleDebug`, `assembleRelease`, dan `lint` sukses; lint 0 error dan 19 peringatan (targetSdk 35 vs 36, versi dependensi lebih baru, saran KTX, folder `mipmap-anydpi-v26`). APK rilis `Susui-v1.0.8.apk` (8.158.294 byte, SHA-256 `132d17ccff8f0298e6417b8ec60a2ba023d92edf2fda50a2d4db595f9f19e49a`) ditandatangani v2 dengan sertifikat `CN=Susui, O=Zoldy, C=ID` (SHA-256 `5bf26d3e…2145`); `apksigner verify` dan `aapt2 dump badging` cocok (`id.zoldy.susui`, 1.0.8, 10800, minSdk 26, targetSdk 35). Rilis GitHub `v1.0.8` (release id 507586767, asset id 989529913, `https://github.com/alphacasss/susui/releases/download/v1.0.8/Susui-v1.0.8.apk`); unduhan ulang SHA-256 cocok, API `releases/latest` → `v1.0.8`, `releases/latest` 302 → `releases/tag/v1.0.8`. Kanal konten tetap v2 (`04f59030…0088`). **Belum diuji di perangkat** (lihat daftar cek manual).
