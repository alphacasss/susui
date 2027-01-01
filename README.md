# Susui

Pendamping menyusui & perawatan bayi baru lahir untuk Android — pengingat menyusui, catatan sesi, dan ensiklopedia berbasis bukti dengan ilustrasi 2D. Bahasa Indonesia, offline-first, tanpa akun.

- Paket: `id.zoldy.susui`
- Versi: 1.0.1 (versionCode 10100)
- Android: 8.0+ (minSdk 26), targetSdk 35, compileSdk 36
- Teknologi: Kotlin 2.1.21, Jetpack Compose (Material 3), Room 2.7.1 (KSP), AlarmManager, Gradle 8.11.1

## Fitur

- **Beranda** — ringkasan hari ini, pengingat berikutnya, tombol `Catat menyusui`, catatan terakhir, dan pintasan panduan.
- **Catat menyusui** — sisi kiri/kanan/keduanya, waktu mulai (bisa diubah, waktu masa depan > 1 menit digulung ke kemarin), durasi preset 10–30 menit atau `Lainnya` (1–240, opsional). Bisa diedit dan dihapus dengan `Urungkan`.
- **Riwayat** — dikelompokkan per hari dengan ringkasan jumlah sesi, total menit, dan waktu menyusui terakhir.
- **Pengingat** — satu pengatur dengan alarm:
  - Interval 30–360 menit (langkah 15, bawaan **2 jam 30 menit**) dihitung dari waktu mulai sesi terakhir.
  - Sisi berikutnya bergilir otomatis atau dipilih manual.
  - Tunda 15 menit (`Tunda 15 menit`), jam tenang 22.00–05.00, mode getar, pilihan nada.
  - Alarm penuh dengan layar kunci (`USE_FULL_SCREEN_INTENT`) plus notifikasi aksi `Catat` dan `Tunda 15 mnt`.
  - Tes notifikasi alarm langsung dari tab Pengingat atau menu `Notifikasi & alarm` di Pengaturan (bunyi, getar, dan tampilan sesuai pengaturan).
  - Dijadwalkan ulang setelah reboot, pembaruan aplikasi, perubahan waktu/zona waktu, dan saat izin berubah.
- **Ensiklopedia** — 16 panduan (8 Menyusui, 8 Newborn) yang bisa dicari, dengan ilustrasi 2D gaya storybook hangat, langkah bergambar, kartu perbandingan perlekatan, daftar periksa, dan rujukan sumber (AAP, WHO/UNICEF, Kemenkes RI, CDC, ACOG, Cochrane/ABM, WHO IMCI). Panduan pilihan: `cara-menyusui-yang-benar` dan `tidur-aman-abc`. Panduan `tanda-bahaya-newborn` menampilkan kartu darurat `Telepon 119`.
- **Pengaturan** — tema (Sistem/Terang/Gelap), ukuran teks (Normal/Besar/Sangat besar), pembaruan konten otomatis (harian, bisa dibatasi Wi-Fi), pembaruan aplikasi lewat GitHub Releases, menu **Notifikasi & alarm** (izin notifikasi & alarm, pengaturan kanal `Notifikasi alarm` di sistem, `Tes notifikasi alarm`, pintasan pengaturan baterai), cadangkan/pulihkan file JSON lokal, hapus semua catatan, tentang/sumber/lisensi/privasi.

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
- Folder `content-pack/` di repo ini siap diunggah ke cabang `main`. Setiap kali konten berubah: naikkan `version` artikel dan manifest, perbarui `updated`, lalu hitung ulang `sha256`:

```powershell
# dari folder susui
$h = (Get-FileHash content-pack\encyclopedia.json -Algorithm SHA256).Hash.ToLower()
# perbarui "sha256" di content-pack\manifest.json, lalu salin ke aset bawaan:
Copy-Item content-pack\encyclopedia.json app\src\main\assets\content\encyclopedia_v1.json -Force
```

### Aplikasi (APK)

- Sumber: GitHub Releases repo `alphacasss/susui` (`BuildConfig.UPDATE_REPO`). Rilis diambil dari `releases/latest`.
- Tag rilis wajib `vX.Y.Z` (contoh `v1.1.0`). `versionCode` dihitung dari tag: `major × 10000 + minor × 100 + patch` (v1.1.0 → 10100). Versi dianggap lebih baru hanya jika `versionCode` tag > `versionCode` terpasang.
- Aset rilis wajib bernama `Susui-v*.apk` (contoh `Susui-v1.1.0.apk`). Catatan rilis di badan rilis ditampilkan di dialog pembaruan.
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
  data/         Room, SettingsStore, BackupCodec, FeedingMath, SusuiFormat
  reminder/     ReminderPolicy, ReminderCoordinator, ReminderScheduler, AlarmReceiver, BootReceiver, NotificationHelper
  encyclopedia/ EncyclopediaModels, EncyclopediaParser, EncyclopediaRepository, EncyclopediaSearch, ContentUpdateManager
  update/       Version, ReleaseParser, UpdatePolicy, AppUpdateManager
  ui/           SusuiRoot, theme, components, home, record, history, reminder, alarm, encyclopedia, settings
app/src/main/assets/content/encyclopedia_v1.json    konten bawaan (16 artikel)
app/src/main/assets/licenses/OFL-PlusJakartaSans.txt
app/src/main/res/drawable-nodpi/                    10 ilustrasi JPG (960×600 / 1056×512; latch 480×328), tepi menyatu dengan latar krem
content-pack/                                       manifest.json + encyclopedia.json untuk kanal pembaruan konten
design/illustrations/                               sumber SVG ilustrasi lama
design/illustrations/ai/                            sumber JPG resolusi penuh dari Gemini (lokal, di-.gitignore)
docs/superpowers/                                   spesifikasi & rencana implementasi
```

## Pengujian

- **Unit test JVM** (tanpa perangkat): `ReminderPolicyTest`, `BackupCodecTest`, `FeedingMathTest`, `EncyclopediaParserTest`, `EncyclopediaSearchTest`, `BundledContentTest`, `ContentManifestTest`, `ContentUpdateEngineTest`, `VersionTest`, `ReleaseParserTest`, `UpdatePolicyTest`, `RecordTimeRulesTest`.
- **Belum diuji di perangkat/emulator**: lingkungan build ini tidak memiliki emulator atau perangkat Android. Karena itu alur berikut wajib dicek manual sebelum rilis publik.

### Daftar cek manual di perangkat

1. Pasang APK, buka aplikasi, pastikan Beranda tampil tanpa crash dan tanpa ikon rusak.
2. `Catat menyusui`: simpan sesi (sisi, waktu, durasi preset dan `Lainnya`), edit, hapus, lalu `Urungkan` dari snackbar.
3. Pengingat: aktifkan, izinkan notifikasi + alarm tepat waktu. Set `interval` 30 menit, catat sesi, pastikan alarm berbunyi pada waktu mulai + interval; coba `Tunda 15 menit` dari notifikasi dan dari layar alarm.
4. Kunci layar, tunggu alarm: layar alarm penuh muncul (izin `USE_FULL_SCREEN_INTENT`), tombol `Sudah menyusu`, `Tunda 15 menit`, dan `Catat` bekerja.
5. Jam tenang: aktifkan 22.00–05.00, pastikan alarm di dalam rentang memakai mode senyap/getar.
6. Reboot perangkat, pastikan pengingat dijadwalkan ulang. Ubah zona waktu/jam, pastikan jadwal menyesuaikan.
7. Ensiklopedia: cari kata (mis. `perlekatan`, `tidur aman`), buka artikel, ganti segmen Menyusui/Newborn, filter kategori, buka `tanda-bahaya-newborn`, tekan `Telepon 119` (harus membuka dialer), buka `Lihat rujukan` dan tautan sumber, bagikan panduan.
8. Pengaturan: ganti tema dan ukuran teks, pastikan seluruh layar mengikuti. Matikan ketuk `Izin notifikasi & alarm` untuk melihat kartu peringatan izin. Di menu `Notifikasi & alarm`, buka `Notifikasi alarm` (harus membuka halaman kanal alarm di pengaturan sistem) dan tekan `Kirim` pada `Tes notifikasi alarm` (notifikasi contoh harus muncul dengan bunyi/getar sesuai nada & getaran; juga tersedia di tab Pengingat).
9. Cadangkan ke file, hapus semua catatan, pulihkan dari file, pastikan jumlah catatan kembali. Coba file JSON rusak: harus muncul `File cadangan tidak dikenali` tanpa menghapus data.
10. Pembaruan konten: tekan `Perbarui konten sekarang` (butuh jaringan). Bila server belum tersedia, harus muncul pesan gagal dan konten lama tetap tampil. Untuk menguji pembaruan berhasil, unggah `content-pack/` ke repo lalu naikkan `version`.
11. Pembaruan aplikasi: tekan `Periksa sekarang`. Bila rilis belum ada, harus muncul pesan bahwa versi terbaru sudah dipakai atau gagal terhubung. Setelah rilis GitHub tersedia, uji `Unduh & pasang`, dialog izin pemasangan, dan `Buka di GitHub`.
12. Matikan jaringan: semua fitur lokal dan konten harus tetap berjalan.

## Catatan untuk peninjau

- **Konten medis**: 16 artikel ditulis dengan bahasa sederhana berdasarkan pedoman publik yang dirujuk di tiap artikel dan halaman Tentang. Konten **belum ditinjau bidan/dokter** dan tidak diklaim demikian di aplikasi. Lakukan tinjauan klinis sebelum rilis publik.
- **Ilustrasi**: 10 ilustrasi 2D gaya storybook hangat (v1.0.1) dibuat dengan bantuan Gemini (Nano Banana) mengikuti referensi gaya pengguna; berkas JPG ada di `res/drawable-nodpi/`, sumber resolusi penuh di `design/illustrations/ai/` (tidak di-commit). SVG lama di `design/illustrations/` tidak lagi dipakai aplikasi. Bukan foto dan bukan gambar berlisensi pihak ketiga.
- **Lisensi**: Plus Jakarta Sans (SIL OFL 1.1, berkas lisensi dibundel di aset); pustaka AndroidX/Kotlin/Material Icons (Apache 2.0); ikon vektor khusus di `ui/components/AppIcons.kt`.
- **Keystore & token**: `keystore/susui.jks` dan `local.properties` tidak di-commit (lihat `.gitignore`). Jangan menaruh token GitHub atau kata sandi di file yang dilacak git.
- **Keterbatasan lingkungan**: tidak ada emulator/perangkat, sehingga verifikasi terbatas pada unit test JVM, build lint, dan pemeriksaan statis. Daftar cek manual di atas adalah gerbang rilis.
- **Status verifikasi terakhir (v1.0.1)**: `testDebugUnitTest` 92 tes / 12 suite lulus; `assembleDebug`, `assembleRelease`, dan `lint` sukses; lint 0 error dan 19 peringatan (targetSdk 35 vs 36, versi dependensi lebih baru, saran KTX, folder `mipmap-anydpi-v26`). APK rilis `Susui-v1.0.1.apk` (8.082.370 byte, SHA-256 `e3c0fff6…9a7c`) ditandatangani v2 dengan sertifikat `CN=Susui, O=Zoldy, C=ID` (SHA-256 `5bf26d3e…2145`); `apksigner verify` dan `aapt2 dump badging` cocok (`id.zoldy.susui`, 1.0.1, 10100, minSdk 26, targetSdk 35), 10 ilustrasi JPG ikut terbundel. **Belum diuji di perangkat** (lihat daftar cek manual).
