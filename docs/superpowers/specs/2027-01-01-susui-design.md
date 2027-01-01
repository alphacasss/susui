# Desain: Susui — Pendamping Menyusui & Newborn

Tanggal: 2027-01-01
Proyek: Susui (Android, Kotlin, Jetpack Compose, Room)
Paket: `id.zoldy.susui` · Folder: `C:\Users\zoldy\Documents\Default Project\susui`

## 1. Intent

Susui adalah aplikasi Android berbahasa Indonesia untuk ibu menyusui dan orang tua bayi baru lahir. Aplikasinya menjawab tiga kebutuhan sehari-hari:

1. **Tidak lupa waktu menyusui** — pengingat/alarm yang bisa diatur sesuai ritme ibu, dengan tombol cepat untuk mencatat atau menunda.
2. **Tahu isi catatan** — mencatat sesi menyusui (sisi, waktu, durasi) dan melihat riwayat per hari.
3. **Punya pegangan yang bisa dipercaya** — ensiklopedia menyusui dan newborn berbasis bukti, dengan ilustrasi 2D langkah demi langkah, kapan harus mencari bantuan, dan rujukan yang bisa dilacak.

Semua data pribadi tetap di HP. Tidak ada akun, iklan, atau pelacakan. Internet hanya dipakai untuk fitur opsional: pembaruan konten ensiklopedia dan pembaruan aplikasi.

Pemilik memilih arah visual **A · Hangat & Lembut** (krem, koral, sage, sudut membulat, Plus Jakarta Sans) dan meminta ilustrasi instruksional memakai **gambar 2D**, bukan foto. Pemilik juga meminta menu **Pengaturan** untuk pembaruan otomatis dan opsi lain.

> Catatan proses: sesi brainstorming berjalan dengan pemilik lalu pemilik menulis "mode auto pilot aku afk". Dokumen ini disusun sebagai keputusan final atas nama pemilik untuk hal-hal yang belum sempat dijawab; setiap keputusan yang diambil sendiri ditandai **[panggilan builder]** agar mudah ditinjau saat pemilik kembali.

## 2. Goals

- Empat tab bawah: **Beranda, Riwayat, Pengingat, Ensiklopedia**. Pengaturan dibuka dari ikon gear di Beranda dan Ensiklopedia (bukan tab kelima).
- Pengingat menyusui berbasis `AlarmManager` tepat waktu, dengan interval fleksibel (default 2 j 30 m), jam tenang, putar sisi otomatis, notifikasi dengan aksi **Catat** dan **Tunda 15 mnt**, serta layar alarm saat berbunyi.
- Pencatatan menyusui satu tangan: lembar bawah dengan sisi, waktu (sekarang/pilih), durasi (chip 10/15/20/25/30 + Lainnya), simpan; edit dan hapus dengan **Urungkan**.
- Riwayat dikelompokkan per hari dengan ringkasan jumlah sesi dan total durasi.
- Ensiklopedia berisi **16 panduan inti** (8 menyusui + 8 newborn), dapat dicari, dengan struktur seragam: ringkasan, langkah bernomor + ilustrasi 2D, kotak "yang wajar", kotak oranye "segera cari bantuan", rujukan ilmiah, tanggal tinjauan, dan disclaimer.
- Menu Pengaturan: pembaruan konten otomatis (hanya Wi-Fi opsional), pembaruan aplikasi lewat GitHub Releases, tema (ikuti sistem/terang/gelap), ukuran teks, izin notifikasi & alarm, bantuan baterai, cadangkan/pulihkan (file JSON lokal), hapus semua catatan, Tentang/sumber/lisensi/kebijakan privasi.
- Aplikasi berjalan penuh tanpa internet. Pembaruan gagal tidak pernah merusak data atau konten yang ada.
- Build debug & rilis ditandatangani, unit test JVM untuk logika murni (jadwal, jam tenang, rotasi sisi, parser, versi, cadangan, pembaruan).

## 3. Non-goals / Anti-goals

- **Bukan** aplikasi medis, alat diagnosis, atau pengganti bidan/dokter/rumah sakit. Tidak ada kuesioner gejala atau diagnosis otomatis.
- **Bukan** aplikasi pumping tracker, catat popok, tumbuh kembang grafik, atau jadwal imunisasi (bisa jadi rilis berikutnya).
- Tidak ada akun, login, cloud sync, iklan, analitik, atau SDK pihak ketiga.
- Tidak ada pemasangan APK diam-diam tanpa interaksi pengguna; pembaruan aplikasi selalu lewat dialog dan konfirmasi pemasangan sistem.
- Tidak menyalin teks berhak cipta dari pedoman; konten ditulis ulang dalam bahasa Indonesia sederhana dan merujuk sumber.
- Tidak memakai foto bayi/orang nyata atau gambar hasil AI generatif untuk ilustrasi instruksional.
- Tidak mengunci durasi ke angka kaku; tidak menghakimi pilihan menyusui, susu formula, atau cara mengasuh.

## 4. Constraints

- `minSdk 26`, `compileSdk 36`, `targetSdk 35`, AGP 8.10.1, Gradle 8.11.1, Kotlin 2.1.21, KSP 2.1.21-2.0.1, Compose BOM 2024.10.01, Room 2.7.1, navigation-compose 2.8.4, lifecycle 2.8.7, coroutines 1.9.0 — sama dengan proyek `keuangan-kantor` yang sudah terbukti di mesin ini.
- JDK 17 (`C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot`), Android SDK di `C:\Users\zoldy\AppData\Local\Android\Sdk` (platforms 34 & 36, build-tools 34/35/36). Gradle 8.11.1 sudah ada di cache wrapper.
- Tidak ada emulator/perangkat terhubung. Verifikasi = unit test JVM + `assembleDebug`/`assembleRelease` + inspeksi APK; checklist manual perangkat ditulis di README.
- Pemilik memakai pola auto-update GitHub Releases di `keuangan-kantor` (API `releases/latest`, parsing tag `vX.Y.Z`, unduh APK via `HttpURLConnection`, `FileProvider`, fallback buka rilis di browser, token opsional dari `local.properties`). Susui mengikuti pola yang sama.
- Bahasa aplikasi: Indonesia. Nada: hangat, menenangkan, tidak menghakimi, tidak menggurui.

## 5. Approaches yang dipertimbangkan

### 5.1 Platform & data
1. **Native Kotlin + Jetpack Compose + Room + SharedPreferences (dipilih)** — alarm native paling andal, UI satu bahasa dengan mockup, data lokal penuh, tanpa dependensi jaringan pihak ketiga.
2. Flutter/React Native — lintas platform, tetapi menambah toolchain baru dan tidak perlu karena target hanya Android.
3. PWA — tidak bisa alarm tepat waktu & notifikasi penuh di latar belakang pada banyak perangkat. Ditolak.

### 5.2 Mesin pengingat
1. **`AlarmManager` satu kali + jadwal ulang (dipilih)** — setiap alarm yang berbunyi menjadwalkan alarm berikutnya; menyimpan catatan menghitung ulang dari waktu mulai menyusui. Deterministik, bisa diuji sebagai fungsi murni, tahan reboot lewat `BOOT_COMPLETED`.
2. `WorkManager` periodik — minimum 15 menit dan tidak tepat waktu; buruk untuk alarm. Ditolak.
3. Service latar depan terus-menerus — boros baterai dan notifikasi permanen. Ditolak.

### 5.3 Ensiklopedia & ilustrasi 2D
1. **Konten JSON bawaan aset + ilustrasi 2D orisinal (SVG digambar tangan → PNG resolusi tinggi di `res/drawable-nodpi`) (dipilih)** — tampilan persis seperti mockup, 100% offline, ringan, bisa diperbarui lewat paket konten teks; gambar tetap menyatu dengan aplikasi.
2. WebView memuat halaman HTML — mudah diperbarui, tapi terasa bukan aplikasi native, sulit diakses satu tangan, dan membuka celah konten eksternal. Ditolak.
3. Foto stok berlisensi (Wikimedia) — pemilik meminta gambar 2D; foto orang nyata juga tidak cocok untuk panduan teknis bayi. Ditolak.

### 5.4 Pembaruan otomatis
1. **Dua jalur: (a) paket konten JSON opsional via HTTPS + SHA-256; (b) pembaruan APK lewat GitHub Releases seperti `keuangan-kantor` (dipilih)** — konten bisa diperbarui tanpa rilis aplikasi; aplikasi bisa diperbarui di luar Play Store; keduanya bisa dimatikan dan tidak pernah mengunggah data pengguna.
2. Hanya Play Store — belum ada akun Play Store dan tidak bisa diuji; tidak memenuhi "update otomatis" untuk distribusi sideload pemilik.
3. Hanya konten, tanpa pembaruan aplikasi — tidak menjawab kebutuhan memperbarui aplikasi. Ditolak.

## 6. Design

### 6.1 Sistem visual

**Palet terang** (dari arah A):
- `background` `#FFF7F1` (krem), `surface` `#FFFFFF`, `surfaceVariant`/`soft` `#F9E2D8`, `outline`/`line` `#F0E0D5`
- `primary` `#BE513C` (koral), `onPrimary` `#FFFFFF`, `primaryContainer` `#F9E2D8`, `onPrimaryContainer` `#8F3B29`
- `ink` (onBackground/onSurface) `#342522`, `muted` (onSurfaceVariant) `#8B7167`
- `sage` `#6D8D73`, `sageContainer` `#EAF1E7`, `onSageContainer` `#45664F`
- hero gradien hangat `#B54832 → #DB7555`; latar tips `#F3EBDD`
- `danger` `#B23A2B`, `dangerContainer` `#FCE7E2`; `warning` (kotak oranye) `#8A5A18` di atas `#FBEED8`, border `#F2D9AE`

**Palet gelap** (hangat, tidak menyilaukan saat menyusui malam):
- `background` `#17100E`, `surface` `#221815`, `surfaceVariant` `#2E211C`, `outline` `#3D2C25`
- `primary` `#EE8B72`, `onPrimary` `#3A1409`, `primaryContainer` `#48251D`, `onPrimaryContainer` `#FFD9CC`
- `ink` `#F7EAE2`, `muted` `#B9A096`, `sage` `#9DBAA0`, `sageContainer` `#26352A`, `danger` `#FFB4A4`, `dangerContainer` `#4A1F19`, `warning` `#F2D9AE` di atas `#3A2B16`

**Tipografi**: Plus Jakarta Sans (OFL) dibundel sebagai berkas TTF statis (Regular 400, Medium 500, SemiBold 600, Bold 700, ExtraBold 800) di `res/font/`. Judul besar 28–30 sp ExtraBold, judul layar 22 sp ExtraBold, judul kartu 14–16 sp Bold, isi 13–15 sp Medium/Regular, label kecil 11–12 sp SemiBold. **[panggilan builder]** Jika unduhan font gagal, pakai `FontFamily.SansSerif` dengan bobot yang sama dan catat di README.

**Bentuk & spasi**: kartu radius 20–24 dp, baris radius 14–16 dp, chip radius 12–14 dp, tombol utama tinggi 52–56 dp radius 16–18 dp. Target sentuh ≥ 48 dp. Padding layar 18–20 dp. Bayangan sangat lembut (elevasi 1–4 dp dengan ambient hangat).

**Komponen bersama**: kartu statistik, kartu pengingat dengan cincin progres, segmented control (2–3 pilihan), chip filter, switch Material3 dengan warna koral, baris pengaturan (ikon berwarna + judul + subjudul + kontrol), snackbar dengan aksi "Urungkan", bottom sheet, dialog konfirmasi, state kosong dengan ilustrasi ikon.

**Navigasi**: `NavigationBar` bawah dengan 4 item (Beranda, Riwayat, Pengingat, Ensiklopedia). Rute: `home`, `history`, `reminder`, `encyclopedia`, `article/{id}`, `settings`, `about`, `appUpdate`, `alarm`. Bottom bar tersembunyi di `article`, `settings`, `about`, `appUpdate`, `alarm`. Gear di header Beranda & Ensiklopedia → `settings`. Edge-to-edge dengan `enableEdgeToEdge()` dan padding system bar.

### 6.2 Layar & perilaku

#### Beranda (`home`)
- Sapaan sesuai jam: "Selamat pagi/siang/sore/malam, Bunda" + tanggal hari ini dalam bahasa Indonesia ("Kamis, 1 Januari").
- **Kartu pengingat**: label "Pengingat berikutnya" + status chip "Aktif"/"Nonaktif"; cincin progres melingkar berisi sisa waktu hingga pengingat (`mm:ss` bila < 1 jam, `j m` bila ≥ 1 jam, mis. "1 j 42 m"); di bawahnya "pukul 11.23"; persen + "Sejak 08.53" (waktu catatan terakhir, atau "Sejak pengingat aktif") + chip "Interval 2 j 30 m". Cincin = bagian interval yang sudah terlewati sejak waktu mulai catatan terakhir (atau sejak pengingat diaktifkan), di-clamp 0..1. Bila nonaktif: cincin abu, teks "Aktifkan di Pengingat", ketuk → tab Pengingat. Ketuk kartu → tab Pengingat.
- Bila ada izin yang kurang dan pengingat aktif: kartu peringatan lembut di bawah kartu pengingat dengan tombol "Aktifkan" (meminta izin yang kurang: notifikasi di Android 13+, alarm tepat waktu di Android 12+, dan tampilan layar kunci di Android 14+ — lihat 6.4).
- **Tombol utama "Catat menyusui"** lebar penuh, selalu terlihat di paruh atas, membuka `RecordSheet`.
- **Ringkasan hari ini**: tiga statistik: "4x Hari ini" (jumlah sesi hari ini), "65 mnt Total durasi" (jumlah durasi yang tercatat), "08.53 Terakhir" (waktu mulai catatan terakhir hari ini, atau "—").
- **Riwayat hari ini**: maksimal 3 catatan terbaru hari ini; baris: badge sisi (K/R/Kedua), "Sisi kiri · 18 menit", jam mulai; chevron "Semua" → tab Riwayat. Ketuk baris → buka `RecordSheet` mode edit. Kosong: "Belum ada catatan hari ini. Mulai dari sesi pertama.".
- **Tips hari ini**: kartu "dari Ensiklopedia" berisi artikel `featured` bergilir menurut hari (indeks = epochDay mod jumlah artikel unggulan): judul, ringkasan, ilustrasi kecil, "Baca panduan" → `article/{id}`.

#### Pengingat (`reminder`)
- Header "Pengingat" + subjudul "Alarm menyusui & jadwal".
- Baris utama: "Alarm pengingat" + status "Aktif · setiap 2 j 30 m" / "Nonaktif", switch. Saat diaktifkan: minta izin notifikasi bila belum, lalu jadwalkan alarm.
- Kartu "Berikutnya": "Hari ini, 11.23 · sisi kanan" (atau "Besok, 00.15 · sisi kiri", "—" bila nonaktif). Bila alarm tepat waktu tidak diizinkan, ganti kartu dengan peringatan + tombol "Aktifkan alarm tepat waktu".
- **Jadwal**: baris "Interval" dengan stepper `−` / `2 j 30 m` / `+` (langkah 15 menit, rentang 30 menit–6 jam; ketuk nilai → dialog pilih cepat 1 j 30 m, 2 j, 2 j 30 m, 3 j, 4 j). Perubahan langsung menjadwalkan ulang. Catatan kecil: "Dihitung dari waktu mulai menyusui."
- "Putar sisi otomatis" switch + subjudul "Kiri → kanan setelah menyusui". "Sisi berikutnya" menampilkan saran sisi (lihat 6.4). Saat otomatis ON, baris itu hanya informasi (tanpa chevron). Saat OFF, baris bisa diketuk untuk memilih Kiri/Kanan/Keduanya.
- **Nada alarm**: segmented "Lembut" / "Nyaring", switch "Getaran", switch "Jam tenang" + subjudul "Bisukan alarm pukul 22.00–05.00". Saat jam tenang ON, baris jam bisa diketuk → dialog dua pemilih waktu (Mulai/Selesai).
- Chip status izin di bawah: hijau "Izin notifikasi & alarm tepat waktu aktif" bila ketiganya beres; bila ada yang kurang, kartu peringatan berisi tombol "Aktifkan" untuk izin yang kurang (notifikasi dan/atau alarm tepat waktu dan/atau tampilan layar kunci; "tampilan layar kunci" opsional — tanpa itu alarm tetap berbunyi sebagai notifikasi biasa).
- Semua perubahan tersimpan otomatis (tanpa tombol Simpan).

#### Lembar "Catat menyusui" (bottom sheet dari Beranda, Riwayat, notifikasi, atau layar alarm)
- Judul "Catat menyusui" (atau "Ubah catatan"); deskripsi kecil "Pilih sisi dan durasi saat satu tangan menggendong bayi." — cukup judul.
- **Sisi payudara**: segmented Kiri / Kanan / Keduanya; terisi otomatis dengan saran sisi (6.4) saat mode tambah, atau sisi catatan saat mode edit.
- **Waktu**: chip "Sekarang" (aktif bila waktu = sekarang) dan "Pilih waktu" (membuka dialog TimePicker Material3). Aturan: waktu yang dipilih diterapkan ke hari ini; jika hasilnya lebih dari 1 menit di masa depan, dianggap kemarin (untuk catatan malam lewat tengah malam). Saat mode tambah, waktu default = sekarang dan terus berjalan sampai pengguna mengetuk "Pilih waktu" (jika tidak memilih, saat Simpan dipakai waktu saat tombol ditekan).
- **Durasi (menit, opsional)**: chip 10, 15, 20, 25, 30, dan "Lainnya". Mengetuk "Lainnya" menampilkan kolom angka inline (1–240). Mengetuk chip yang sudah aktif membatalkannya. Tanpa durasi pun boleh disimpan (tercatat "durasi tidak dicatat").
- Helper di bawah durasi: "Pengingat berikutnya diatur 2 j 30 m dari waktu mulai menyusui."
- Tombol "Simpan catatan" (aktif selalu). Setelah simpan: tutup sheet, reschedule alarm bila pengingat aktif, snackbar "Catatan tersimpan. Pengingat berikutnya pukul 11.23" (atau "Catatan tersimpan." bila pengingat nonaktif). Mode edit: tombol "Simpan perubahan" + tautan "Hapus catatan" dengan konfirmasi.
- Menutup sheet tanpa menyimpan tidak mengubah apa pun.

#### Riwayat (`history`)
- Header "Riwayat" + "Semua catatan menyusui".
- Daftar dikelompokkan per hari (zona waktu perangkat): header "Hari ini · 4x · 65 mnt", "Kemarin · 3x · 45 mnt", "30 Des 2026 · 5x · 78 mnt" (tahun ditampilkan bila bukan tahun berjalan).
- Baris: badge huruf/ikon sisi (K = kiri, R = kanan, K2 untuk keduanya), "Sisi kiri", "· 18 menit", jam mulai (format 24 jam "08.53", atau "Kemarin 22.10" untuk baris kemarin). Ketuk baris → edit. Tombol ikon tempat sampah di kanan → hapus langsung + snackbar "Catatan dihapus" dengan aksi "Urungkan" (10 detik). 
- Kosong: ikon + "Belum ada catatan" + "Catatan menyusui pertamamu akan muncul di sini." + tombol "Catat menyusui".
- Urutan: waktu mulai terbaru di atas.

#### Ensiklopedia (`encyclopedia`)
- Header "Ensiklopedia" + subjudul "Panduan untuk Bunda & si kecil" + gear → Pengaturan.
- Bilah pencarian (role Search): query dicari lintas domain (tidak tergantung segmen aktif) pada judul, ringkasan, kategori, dan teks bagian; minimal 2 karakter; hasil dikelompokkan per domain dengan label domain. Tanpa hasil: "Belum ada panduan dengan kata itu." + saran kata kunci ("Coba: perlekatan, tidur aman, pompa").
- Segmen **Menyusui | Newborn** (default Menyusui; diingat selama aplikasi terbuka; tidak wajib disimpan permanen). **[panggilan builder]** default segmen disimpan di prefs agar kembali ke tab terakhir.
- **Menyusui**:
  - Kartu panduan pilihan (`featured` pertama domain): ilustrasi 2D, label "PANDUAN PILIHAN", judul, "5 langkah bergambar · 4 mnt baca", "Baca panduan →".
  - "Kategori menyusui" — 4 tile: Perlekatan, Tanda lapar, Suplai ASI, Tanda bahaya. Mengetuk tile memfilter daftar "Mulai dari sini" pada kategori itu (tile aktif bergaris koral; ketuk lagi atau "Semua" untuk batal); judul daftar berubah menjadi nama kategori dan tautan kanan menjadi "Semua".
  - "Mulai dari sini" — daftar semua 8 artikel (atau hasil filter): ikon kategori berwarna, judul, "5 langkah · 3 mnt baca" / "Fakta jurnal · 3 mnt baca".
- **Newborn**:
  - "Topik newborn" — grid 2×2: Tidur aman, Menenangkan, Perawatan, Tanda bahaya dengan jumlah panduan di kategori itu.
  - "Panduan newborn" — daftar 8 artikel.
  - Kartu "Tanda bahaya newborn — Kenali yang tidak boleh ditunggu" (latar `dangerContainer`) selalu di bawah daftar → artikel `tanda-bahaya-newborn`.
- Offline total; konten dari repositori (aset bawaan atau paket terpasang). Bila paket konten baru terpasang, UI langsung memakai artikel baru.

#### Artikel (`article/{id}`)
- Top bar: kembali, label domain, ikon bagikan (membagikan judul + ringkasan + "Dari aplikasi Susui" lewat `ACTION_SEND` teks).
- Kicker kategori, judul, "Ditinjau 1 Jan 2027 · 4 mnt baca".
- Ilustrasi hero 2D (bila artikel punya `illustration`).
- Paragraf pembuka (ringkasan).
- Bagian-bagian sesuai tipe di konten:
  - `paragraph` — paragraf biasa.
  - `steps` — langkah bernomor (judul + teks); langkah bisa membawa `visual`: `latch_compare` (dua panel SALAH/BENAR), `illustration` (gambar 2D), atau `none`.
  - `cards` — kartu huruf A/B/C (tidur aman) atau kartu kategori.
  - `dos` — daftar "LAKUKAN" (sage) / "HINDARI" (merah muda).
  - `reassure` — kotak "Yang wajar" (krem/sage) untuk menenangkan kekhawatiran.
  - `warning` — kotak oranye "Segera cari bantuan".
  - `checklist` — daftar centang visual (opsional per artikel, tanpa input pengguna).
- Baris sumber di akhir: ringkasan "Sumber: AAP 2022 · WHO · Kemenkes RI"; tautan "Lihat rujukan" membuka daftar sumber lengkap (label, kutipan, tautan web yang bisa diketuk ke browser). Daftar sumber ikut di bagian bawah halaman setelah diperluas (default ringkas agar layar tenang) — **[panggilan builder]** "Lihat rujukan" memperluas daftar di tempat (bukan layar baru).
- Disclaimer pendek di akhir: "Halaman ini untuk pengetahuan, bukan pengganti nasihat tenaga kesehatan."
- Artikel `tanda-bahaya-newborn` adalah halaman rujukan cepat: hero kartu merah "Jangan menunggu sampai besok", daftar 7 tanda bahaya, tombol "Telepon 119" (membuka dialer `tel:119`, tanpa menelepon otomatis) dan "Buka panduan lengkap" (tidak ada untuk artikel ini; cukup daftar + telepon). Isi konten memakai tipe `cards`/`dos`/`warning`; tombol telepon adalah bagian khusus artikel (`emergency: true`) di UI.

#### Pengaturan (`settings`)
Top bar kembali + judul "Pengaturan". Dikelompokkan:
1. **Kartu identitas**: "Data di perangkat ini — Tanpa akun · tersimpan lokal" (ikon perisai, centang sage).
2. **PEMBARUAN**:
   - "Pembaruan konten otomatis" switch + subjudul "Ensiklopedia & sumber · saat online".
   - Sub-baris "Hanya lewat Wi-Fi" switch (redup/nonaktif bila otomatis OFF).
   - "Perbarui konten sekarang" — subjudul "Konten v1 · 1 Jan 2027 · bawaan"/"diperbarui 2 Feb 2027"; tombol "Perbarui" (menjadi "Memeriksa…" selama proses; hasil snackbar: "Konten sudah versi terbaru", "Konten diperbarui ke v2", "Belum dapat terhubung. Konten yang ada tetap dipakai", atau "Pembaruan konten belum diatur" bila URL kosong).
   - "Pembaruan aplikasi" — "Versi 1.0.0 · GitHub Releases" → layar `appUpdate`.
3. **TAMPILAN**: "Tema" (dialog pilihan: Ikuti sistem / Terang / Gelap), "Ukuran teks" (dialog: Kecil 0.9× / Normal 1.0× / Besar 1.15× / Sangat besar 1.3×; mengalikan `fontScale` sistem sehingga aksesibilitas tetap jalan).
4. **PENGINGAT**: "Notifikasi & alarm" (status "Aktif · alarm tepat waktu" / "Izin belum lengkap"; mengetuk meminta izin yang kurang atau membuka pengaturan notifikasi aplikasi bila sudah aktif), "Baterai & alarm latar belakang" (membuka daftar pengaturan baterai/optimasi baterai untuk aplikasi ini; bila intent tidak tersedia → detail aplikasi).
5. **DATA**: "Cadangkan & pulihkan" — subjudul "File di HP ini, tanpa cloud" → bottom sheet/dialog dengan dua aksi: "Cadangkan ke file" (`ACTION_CREATE_DOCUMENT`, nama `susui-cadangan-YYYY-MM-DD.json`) dan "Pulihkan dari file" (`ACTION_OPEN_DOCUMENT` JSON; konfirmasi "Ganti semua catatan dengan isi file cadangan?"); hasil snackbar ("Cadangan tersimpan · 42 catatan", "42 catatan dipulihkan", "File cadangan tidak dikenali"). "Hapus semua catatan" (merah) → dialog konfirmasi ("Hapus semua catatan menyusui? Tindakan ini tidak bisa diurungkan." Batal / Hapus) → kosongkan tabel, jadwalkan ulang pengingat (tanpa catatan → dari sekarang), snackbar "Semua catatan dihapus".
6. **TENTANG**: "Tentang, sumber & lisensi" + "v1.0.0" → layar `about`.
7. Catatan kaki: "Internet hanya dipakai untuk mengambil pembaruan konten dan aplikasi. Tanpa akun, iklan, atau pelacakan."

#### Layar "Pembaruan aplikasi" (`appUpdate`)
- Kartu versi: "Susui v1.0.0" + versiCode, status pemeriksaan terakhir.
- Switch "Periksa otomatis" (default ON; sekali per 24 jam saat aplikasi dibuka; hanya saat ada internet).
- Tombol "Periksa sekarang": memanggil GitHub `releases/latest` untuk repo `BuildConfig.UPDATE_REPO` (default `alphacasss/susui`, bisa diubah lewat `local.properties`). Status: "Memeriksa…", "Kamu memakai versi terbaru", "Versi baru tersedia: v1.1.0" + catatan rilis + tombol "Unduh & pasang" / "Buka di GitHub", atau "Tidak dapat memeriksa pembaruan" / "Kanal pembaruan belum diatur".
- Alur dialog otomatis: saat baru versi ditemukan (tidak dalam masa tunda 24 jam per versi): dialog "Versi baru tersedia" dengan catatan rilis, aksi "Unduh & pasang", "Nanti", "Buka di GitHub". Unduh ke `cacheDir/update.apk` (progress indikator), verifikasi magic bytes `PK`, lalu `FileProvider` + `ACTION_VIEW` paket APK; bila izin sumber tidak dikenal belum ada → buka `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` + pesan "Izinkan pemasangan dari sumber ini, lalu tekan Unduh & pasang lagi."; bila gagal → tawarkan "Buka di GitHub".
- Tanpa token: repo publik bisa diakses tanpa header Authorization. Bila `github.token` diisi (repo privat) → header `Authorization: Bearer` untuk api.github.com dan URL aset, redirect ditangani manual agar token tidak terkirim ke CDN.

#### Tentang (`about`)
- Judul & versi, deskripsi singkat aplikasi.
- "Prinsip": data lokal, tanpa akun, tanpa iklan, tidak menghakimi.
- "Sumber ensiklopedia": daftar rujukan inti (AAP, WHO/UNICEF, Kemenkes RI, CDC, ACOG, Cochrane/ABM, WHO IMCI) dengan tautan.
- "Lisensi & kredit": Plus Jakarta Sans (SIL Open Font License 1.1); ilustrasi 2D: dibuat khusus untuk Susui; teks ensiklopedia: ditulis ulang dari pedoman publik, bukan salinan.
- "Kebijakan privasi" (teks dalam aplikasi): data catatan & pengaturan disimpan di perangkat; tidak diunggah; internet hanya untuk pembaruan konten/aplikasi opsional; tidak ada akun, iklan, analitik, atau pelacakan; cadangan hanya ke file yang dipilih pengguna; izin yang diminta dan alasannya.
- "Lisensi sumber terbuka": daftar dependensi utama (AndroidX, Kotlin, Compose, Room, kotlinx.coroutines) dengan lisensi Apache 2.0.
- "Versi": nama + versionCode + tanggal build? (versi saja).

#### Layar alarm (`alarm`)
- Dibuka saat notifikasi disentuh atau full-screen intent (layar terkunci) atau tombol "Catat" dari notifikasi.
- Latar gradien hangat gelap/terang sesuai tema; jam besar sekarang (mis. "11.23"), tanggal ("Jumat, 1 Januari"), kicker "Susui · Pengingat menyusui · sekarang", judul "Waktunya menyusui, Bunda", teks "Sudah 2 j 30 m sejak catatan terakhir. Sisi kanan berikutnya." (tanpa catatan: "Sudah waktunya menyusui lagi. Sisi kiri berikutnya."), tombol utama "Catat" (buka `RecordSheet` di atas layar alarm; setelah simpan kembali ke Beranda) dan tombol sekunder "Tunda 15 mnt" (jadwalkan alarm tunda, kembali ke Beranda). Kembali → Beranda. Saat layar alarm dibuka, notifikasi pengingat dibatalkan.
- Alarm yang berbunyi saat aplikasi terbuka di layar lain memakai full-screen intent notifikasi (Android menampilkan heads-up) — tidak memaksa pindah layar kecuali perangkat terkunci. Di dalam jam tenang, layar tidak dibangunkan otomatis; pengguna membuka layar alarm dengan mengetuk notifikasi.

### 6.3 Model data & Room

`FeedingRecord` (tabel `feeding_records`):
| Kolom | Tipe | Keterangan |
|---|---|---|
| `id` | Long, PK autoGenerate | |
| `startTime` | Long (epoch millis) | waktu **mulai** menyusui; dasar hitung pengingat berikutnya |
| `side` | String/enum `LEFT`, `RIGHT`, `BOTH` | disimpan sebagai nama enum |
| `durationMinutes` | Int? | null = tidak dicatat; 1..240 |
| `createdAt` | Long | waktu catatan dibuat (untuk stabilkan urutan) |

DAO (`FeedingDao`): `observeAll(): Flow<List<FeedingRecord>>` (urut `startTime DESC, id DESC`), `getAllOnce()`, `insert(record): Long`, `update(record)`, `delete(record)`, `deleteAll()`, `insertAll(list)`. Database `SusuiDatabase` versi 1 (tanpa migrasi; ekspor skema Room aktif untuk masa depan).

**SharedPreferences `susui_prefs`** (dibungkus `SettingsStore` dengan `StateFlow`):
- `reminderEnabled` (default `true`), `intervalMinutes` (150), `autoSwitchSide` (true), `nextSideManual` ("LEFT"), `soundTone` ("SOFT"/"BRIGHT"), `vibrationEnabled` (true), `quietHoursEnabled` (true), `quietStartMinute` (1320), `quietEndMinute` (300), `nextReminderAt` (Long?, jadwal utama), `snoozeAt` (Long?), `reminderAnchor` (waktu pengingat diaktifkan pertama / terakhir diubah dari nonaktif → aktif).
- `themeMode` ("SYSTEM"/"LIGHT"/"DARK"), `textScale` ("SMALL"/"NORMAL"/"LARGE"/"XL"), `encyclopediaDomain` ("BREASTFEEDING"/"NEWBORN").
- `contentAutoUpdate` (true), `contentWifiOnly` (true), `contentVersion` (0 = ikut bawaan), `contentUpdated` (String?), `contentLastChecked` (Long).
- `appAutoUpdate` (true), `appLastChecked` (Long), `appSnooze_<versionCode>` (Long), `appLastSeenVersion`.
- `update_prefs` (terpisah, seperti keuangan-kantor) untuk cache & snooze pembaruan aplikasi — boleh digabung ke `susui_prefs`; **[panggilan builder]** digabung agar satu tempat.

### 6.4 Pengingat: aturan jadwal, alarm, notifikasi

**Fungsi murni (`ReminderPolicy.kt`)** — semua diuji di JVM:
- `computeNextReminder(lastFeedingStart: Long?, now: Long, intervalMinutes: Int): Long`:
  `candidate = (lastFeedingStart ?: now) + intervalMs`; hasil = `candidate` jika `candidate > now`, selain itu `now + intervalMs`.
- `suggestNextSide(autoSwitch: Boolean, manualSide: Side, latestSide: Side?): Side`:
  bila `autoSwitch`: `latestSide == null → LEFT`; `LEFT → RIGHT`; `RIGHT → LEFT`; `BOTH → BOTH`. Selain itu `manualSide`.
- `oppositeSide(side)`.
- `isInQuietHours(nowMinuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean`: menangani rentang melewati tengah malam (22.00–05.00) dan rentang biasa; `start == end` dianggap tidak pernah tenang.
- `countdownText(remainingMs: Long)`: `< 1 jam → "mm:ss"`, `≥ 1 jam → "j m"` (dibulatkan ke bawah per menit; contoh 1 j 42 m). `formatTime(epochMillis)` → "11.23" (24 jam, titik pemisah). `formatDateId(epochMillis)` → "Kamis, 1 Januari" / "Jumat, 1 Januari 2027" bila beda tahun. `dayLabel` → "Hari ini" / "Kemarin" / "30 Des 2026".
- `progressTowardNext(startedAt: Long, nextAt: Long, now: Long): Float` → `((now - startedAt) / (nextAt - startedAt)).coerceIn(0, 1)`; 0 bila durasi ≤ 0.
- `elapsedText(since: Long, now: Long)` → "Sudah 2 j 30 m sejak catatan terakhir." (dibulatkan ke bawah ke menit; < 1 menit → "Baru saja").
- `resolveRecordTime(now, pickedHour, pickedMinute, zone)` → hari ini pada jam terpilih; bila > now + 60 detik → dikurangi 24 jam.

**Penjadwalan (`ReminderScheduler`)**:
- Dua alarm: utama (requestCode 1001) dan tunda (requestCode 1002). `scheduleNext(triggerAt)`, `scheduleSnooze(triggerAt = now + 15 menit)`, `cancelAll()`.
- Bila `AlarmManager.canScheduleExactAlarms()` (API 31+) → `setExactAndAllowWhileIdle(RTC_WAKEUP, triggerAt, pi)`; selain itu `setAndAllowWhileIdle`. Bila `triggerAt <= now` → pakai `now + 3_000` ms.
- **Kapan dihitung ulang**:
  - Pengingat diaktifkan → `anchor = now` (bila sebelumnya nonaktif), `nextReminderAt = computeNextReminder(lastFeedingStart, now, interval)`, simpan, batalkan tunda yang tertunda, jadwalkan.
  - Pengingat dinonaktifkan → batalkan semua alarm (utama & tunda), `nextReminderAt = null`, `snoozeAt = null`.
  - Catatan disimpan/diedit/dihapus (pengingat aktif) → `nextReminderAt = computeNextReminder(latestFeedingStart, now, interval)`; batalkan alarm tunda yang tertunda (`snoozeAt = null`) dan alarm utama lama; jadwalkan yang baru. Bila catatan yang diedit/dihapus bukan yang terbaru, jadwal tetap dihitung ulang dari catatan terbaru.
  - Interval diubah (pengingat aktif) → `nextReminderAt = computeNextReminder(latestFeedingStart, now, intervalBaru)`; batalkan tunda yang tertunda; jadwalkan ulang.
  - Alarm utama berbunyi (`AlarmReceiver`, action `FIRE_MAIN`): batalkan alarm tunda yang masih tertunda (`snoozeAt = null`) agar tidak ada dua bunyi beruntun; tampilkan notifikasi `notifId = 2001`; hitung `nextReminderAt = computeNextReminder(latestFeedingStart, now, interval)` (bila belum ada catatan baru, ini menjadi `now + interval`), simpan, jadwalkan alarm utama berikutnya. Notifikasi tetap di layar kunci sampai dicatat/ditunda/dibatalkan.
  - Aksi notifikasi **Tunda 15 mnt** (`SNOOZE_MAIN`, dari notifikasi utama maupun notifikasi tunda): batalkan notifikasi, `snoozeAt = now + 15 menit`, jadwalkan alarm tunda. Alarm utama yang sudah terjadwal tidak bergeser. Menekan Tunda lagi setelah notifikasi tunda berbunyi menjadwalkan tunda baru 15 menit kemudian.
  - Alarm tunda berbunyi (`FIRE_SNOOZE`): tampilkan notifikasi pengingat lagi dengan judul "Tunda selesai — waktunya menyusui, Bunda" dan teks yang sama; `snoozeAt = null`; alarm utama tidak disentuh.
  - **Invarian tunda**: hanya ada paling banyak satu alarm tunda; alarm tunda selalu dibatalkan saat alarm utama berbunyi, saat catatan disimpan/diedit/dihapus, saat interval diubah, atau saat pengingat dinonaktifkan. Dengan begitu pengguna tidak pernah menerima notifikasi utama lalu notifikasi "Tunda selesai" tanpa menekan Tunda lagi.
  - Aksi notifikasi **Catat**: `PendingIntent` ke `MainActivity` dengan extra `open_record=true` (membuka Beranda + sheet pencatatan, sisi disarankan); aplikasi membatalkan notifikasi saat dibuka. Bila aplikasi dibuka lewat layar alarm, sama.
  - Semua aksi notifikasi memakai `PendingIntent.getActivity/getBroadcast` dengan `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`.
- **Boot & waktu**: `BootReceiver` mendengarkan `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`? (tidak perlu), `MY_PACKAGE_REPLACED`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`. Bila pengingat aktif dan `nextReminderAt` ada: bila di masa depan → jadwalkan; bila sudah lewat → jadwalkan `now + 15 detik` dan simpan. Bila tunda ada di masa depan → jadwalkan ulang.
- **Zona waktu**: semua waktu disimpan sebagai epoch millis; label jam diformat dengan zona perangkat saat ditampilkan.

**Notifikasi (`NotificationHelper`)**:
- Kanal per kombinasi aktif: `reminder_<soft|bright>_<vibrate|silent>` dan `reminder_quiet`. Saat pengaturan nada/getaran berubah, kanal pengingat lama dihapus dan dibuat ulang (kanal Android tidak bisa diubah setelah dibuat).
  - Lembut: `RingtoneManager.getDefaultUri(TYPE_NOTIFICATION)`; Nyaring: `RingtoneManager.getDefaultUri(TYPE_ALARM)`; `AudioAttributes` USAGE_ALARM / CONTENT_TYPE_SONIFICATION; getaran pola `[0, 400, 250, 400]`.
  - Kanal tenang: IMPORTANCE_HIGH, tanpa suara & getaran (`setSound(null, null)`, `enableVibration(false)`).
- Notifikasi: judul "Waktunya menyusui, Bunda", teks "Sudah 2 j 30 m sejak catatan terakhir. Sisi kanan berikutnya." (atau "Sudah waktunya menyusui lagi. Sisi kiri berikutnya."), smallIcon vektor tetes/heart, `category = CATEGORY_ALARM`, `priority = HIGH`, `visibility = PUBLIC`, `setAutoCancel(true)`, aksi "Catat" dan "Tunda 15 mnt". Notifikasi tunda memakai judul "Tunda selesai — waktunya menyusui, Bunda".
- **Jam tenang vs layar kunci** — alarm di dalam jam tenang tidak membangunkan layar: pakai kanal tenang + `setSilent(true)`, **tanpa** `setFullScreenIntent`, tanpa wake lock, tanpa suara/getaran; notifikasi tetap HIGH sehingga muncul sebagai heads-up senyap dan bisa diketuk untuk membuka layar alarm. Di luar jam tenang: `setFullScreenIntent(alarmIntent, true)` (bila diizinkan) dan wake lock singkat (≤ 10 detik) di `AlarmReceiver` agar notifikasi selesai diposkan sebelum perangkat tidur. Bila izin tampilan layar kunci tidak ada, notifikasi berbunyi biasa dengan suara/getaran dan muncul sebagai heads-up.
- Membuka layar alarm / menekan Catat membatalkan notifikasi (`NotificationManagerCompat.cancel(2001)`).

**Izin**:
- `POST_NOTIFICATIONS` (API 33+): diminta saat pengingat pertama kali diaktifkan, saat pertama kali membuka tab Pengingat dengan pengingat aktif, atau lewat tombol "Aktifkan". Bila ditolak, kartu peringatan tetap tampil dengan tombol membuka pengaturan notifikasi aplikasi.
- `SCHEDULE_EXACT_ALARM` (API 31+): deklarasi di manifest; tombol "Aktifkan alarm tepat waktu" membuka `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (`package:...`); saat kembali (ON_RESUME) status diperiksa dan alarm dijadwalkan ulang dengan `setExactAndAllowWhileIdle`.
- `USE_FULL_SCREEN_INTENT` (API 29+, dideklarasi di manifest): di Android 14+ tidak diberikan otomatis untuk pemasangan baru. Bila `NotificationManager.canUseFullScreenIntent()` bernilai false (API 34+), kartu peringatan menampilkan "Tampilan layar kunci belum aktif" + tombol "Aktifkan" yang membuka `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` (`package:...`); status diperiksa ulang di ON_RESUME. Ini opsional: tanpa izin ini alarm tetap berbunyi dan tampil sebagai notifikasi/heads-up, hanya tidak otomatis membuka layar alarm saat terkunci.
- Tidak meminta `IGNORE_BATTERY_OPTIMIZATION` langsung; baris "Baterai & alarm latar belakang" menjelaskan dan membuka `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (daftar) atau detail aplikasi.

### 6.5 Ensiklopedia: model konten, artikel, dan pencarian

**Berkas**: `app/src/main/assets/content/encyclopedia_v1.json` (bawaan). Skema:
```json
{
  "schema": 1,
  "version": 1,
  "updated": "2027-01-01",
  "articles": [{
    "id": "cara-menyusui-yang-benar",
    "domain": "breastfeeding",
    "category": "Perlekatan",
    "title": "Cara menyusui yang benar",
    "summary": "…",
    "readMinutes": 4,
    "reviewed": "2027-01-01",
    "featured": true,
    "illustration": "ill_menyusui",
    "emergency": false,
    "searchTerms": ["perlekatan", "latch", "posisi"],
    "sections": [
      {"type": "paragraph", "text": "…"},
      {"type": "steps", "items": [{"title": "…", "text": "…", "visual": "latch_compare"}]},
      {"type": "cards", "letters": true, "items": [{"label": "A", "title": "Sendiri", "text": "…"}]},
      {"type": "dos", "items": [{"kind": "do", "label": "LAKUKAN", "text": "…"}]},
      {"type": "reassure", "title": "Yang wajar", "items": ["…"]},
      {"type": "warning", "title": "Segera cari bantuan", "text": "…"}
    ],
    "sources": [{"label": "AAP 2022", "detail": "Meek JY, Noble L. … Pediatrics. 2022;150(1):e2022057988.", "url": "https://doi.org/10.1542/peds.2022-057988"}]
  }]
}
```
Aturan validasi (`EncyclopediaParser`): `schema == 1`, `version ≥ 1`, `updated` non-kosong, `articles` ≥ 1, id unik `[a-z0-9-]+`, `domain ∈ {breastfeeding, newborn}`, `category` non-kosong, `title`/`summary` non-kosong, `readMinutes ≥ 1`, tiap bagian punya tipe yang dikenal dan isi tidak kosong, `sources` ≥ 1. Parser melempar `ContentValidationException` dengan alasan; pemanggil mempertahankan konten lama. Tipe tak dikenal diabaikan (toleransi maju) asalkan artikel tetap valid.

**Kategori**:
- Menyusui → **Perlekatan** (2), **Tanda lapar** (2), **Suplai ASI** (3), **Tanda bahaya** (1).
- Newborn → **Tidur aman** (1), **Menenangkan** (1), **Perawatan** (4), **Tanda bahaya** (2).

**16 artikel inti**:

| # | id | Domain / Kategori | Judul | Visual |
|---|---|---|---|---|
| 1 | `cara-menyusui-yang-benar` | Menyusui / Perlekatan ★ | Cara menyusui yang benar | hero `ill_menyusui`, step `latch_compare` |
| 2 | `posisi-menyusui-yang-nyaman` | Menyusui / Perlekatan | Posisi menyusui yang nyaman | hero `ill_posisi` |
| 3 | `berapa-sering-dan-berapa-lama` | Menyusui / Tanda lapar | Berapa sering & berapa lama? | hero `ill_menyusui` (kecil) atau tanpa hero; **[panggilan builder]** tanpa hero, kartu angka |
| 4 | `tanda-bayi-lapar-dan-kenyang` | Menyusui / Tanda lapar | Tanda bayi lapar dan kenyang | hero `ill_hunger` |
| 5 | `apakah-asi-saya-cukup` | Menyusui / Suplai ASI | Apakah ASI saya cukup? | tanpa hero |
| 6 | `pompa-menyimpan-asi` | Menyusui / Suplai ASI | Pompa & menyimpan ASI | hero `ill_pump` |
| 7 | `menyusui-malam-dan-kembali-bekerja` | Menyusui / Suplai ASI | Menyusui malam & kembali bekerja | tanpa hero |
| 8 | `payudara-penuh-puting-lecet-mastitis` | Menyusui / Tanda bahaya | Payudara penuh, puting lecet, mastitis | tanpa hero |
| 9 | `tidur-aman-abc` | Newborn / Tidur aman ★ | Tidur aman untuk si kecil | hero `ill_sleep` |
| 10 | `cara-menenangkan-bayi-menangis` | Newborn / Menenangkan | Cara menenangkan bayi menangis | hero `ill_soothe` |
| 11 | `perawatan-tali-pusat` | Newborn / Perawatan | Perawatan tali pusat | hero `ill_cord` |
| 12 | `gumoh-cegukan-menyendawakan` | Newborn / Perawatan | Gumoh, cegukan & menyendawakan | tanpa hero |
| 13 | `tummy-time-tumbuh-kembang` | Newborn / Perawatan | Tummy time & tumbuh kembang | hero `ill_tummy` |
| 14 | `kuning-pada-bayi-baru-lahir` | Newborn / Perawatan | Kuning pada bayi baru lahir | tanpa hero |
| 15 | `tanda-bahaya-newborn` | Newborn / Tanda bahaya (quick ref) | Kapan harus segera ke fasilitas kesehatan? | tanpa hero, kartu merah, tombol Telepon 119 |
| 16 | `kesehatan-mental-bunda` | Newborn / Tanda bahaya | Baby blues atau depresi? Kapan Bunda perlu bantuan | tanpa hero |

★ = `featured`.

**Isi ilmiah kunci** (dipakai saat menulis JSON; semua sumber diverifikasi):
- Perlekatan (WHO/UNICEF): posisi nyaman & sejajar, hidung berhadapan dengan puting, tunggu mulut terbuka lebar, dekatkan bayi cepat, dagu menempel, bibir bawah keluar, areola bawah lebih banyak masuk, hisapan dalam berirama + terdengar menelan, tidak nyeri; lepaskan dengan jari di sudut mulut bila nyeri.
- Frekuensi & durasi (AAP 2022; de Carvalho dkk. 1983; Kent dkk. 2006; Kemenkes): 8–12 kali/24 jam sesuai permintaan; de Carvalho: minggu 0–2 rata-rata 9,8 ± 2,5 kali/24 jam (162 ± 50 menit total ≈ 16,5 menit/sesi), usia 1 bulan 7,2 ± 1,3 kali/24 jam (158 ± 63 menit ≈ 22 menit/sesi); Kent: 11 ± 3 kali/24 jam (rentang 6–18); tidak ada angka 15–18 menit yang baku; bayi menyusu sesuai tanda lapar, malam hari wajar.
- Tanda lapar: awal (rooting/menoleh mencari, tangan ke mulut, menghisap jari, gerak gelisah) vs terlambat (menangis). Kenyang: melepas sendiri, tangan rileks, tenang/tidur; bukan patokan: payudara terasa kosong, ukuran payudara, output pompa.
- Cukup ASI: setelah hari ke-5 biasanya ≥ 6 popok basah/24 jam, feses (sering di minggu awal, bisa jarang setelah 6 minggu), kenaikan berat sesuai kurva, terdengar menelan, menyusu 8–12+/24 jam; konsultasi bila popok berkurang, bayi sangat ngantuk, atau kenaikan berat tidak sesuai.
- Mastitis/payudara: bengkak (engorgement) di hari 2–5, pijat lembut, kompres hangat sebelum menyusu, tangan, tetap menyusui; puting lecet → perbaiki perlekatan, oles ASI, hindari sabun keras; mastitis = benjolan/nyeri/merah + demam ≥ 38°C DAN gejala flu → segera ke dokter (tetap boleh menyusui, sering-sering mengosongkan); abses bila tidak membaik; ABM Protocol #36 (2022) insight: spektrum mastitis, hindari pijatan keras berlebihan.
- Pompa & penyimpanan (CDC): ASI perah segar — suhu ruang ≤ 25°C hingga 4 jam; kulkas (≤ 4°C) hingga 4 hari; freezer (−18°C atau lebih dingin) ± 6 bulan (hingga 12 bulan masih dapat diterima); jangan microwave; hangatkan dengan air hangat; bekukan ASI yang tidak dipakai dalam 4 hari; ASI yang sudah dicairkan gunakan dalam 24 jam (di kulkas) dan jangan dibekukan lagi; beri label tanggal.
- Menyusui malam & bekerja: menyusui malam membantu suplai (prolaktin), cluster feeding saat growth spurt (2–3 minggu, 6 minggu, 3 bulan, 6 bulan), tidur aman tetap: bangun untuk menyusui, jangan tidur bersebelahan di sofa/rebana atau tempat tidur dengan bayi (risiko SIDS/tertimpa), ASI perah saat bekerja (pompa tiap 3 jam), pemberian dengan cangkir/botol secara paced feeding, 8–12 kali/24 jam tetap dijaga; kulkas kantor, cooler bag.
- Tidur aman (AAP 2022): setiap tidur telentang di permukaan datar, kencang, tidak miring; sendiri (berbagi kamar, bukan tempat tidur; tempat tidur di kamar yang sama idealnya ≥ 6 bulan); kosong (tanpa bantal, selimut longgar, bumper, mainan, posisi miring, baby nest, bouncer); ASI memberi perlindungan; hindari asap rokok, alkohol, obat sedasi, suhu berlebih, penutup kepala; swaddle sampai mencoba berguling; tummy time saat bangun & diawasi; hindari dudukan miring untuk tidur; pacifier boleh.
- Menangis (AAP; Period of PURPLE Crying): bayi normal bisa menangis lama, memuncak sekitar 6–8 minggu, berkurang di 3–4 bulan; kadang tidak ada penyebab jelas; menenangkan: skin-to-skin, gendong/detak jantung, goyang lembut, suara "shhh", swaddle, cek lapar/popok/kelelahan, sendawakan; jangan pernah mengguncang bayi (risiko kerusakan otak fatal); bila Bunda kewalahan, letakkan bayi dengan aman di tempat tidur lalu menepi beberapa menit abstrak; minta bantuan.
- Tali pusat (WHO 2013/2022; Kemenkes): jaga bersih & kering; tidak perlu obat/bedak/ramuan; lipat popok di bawah puntung; mandi spons sampai lepas (biasanya 1–3 minggu); lepas sendiri jangan ditarik; ke dokter bila merah, bengkak, berbau busuk, bernanah, atau bayi demam.
- Gumoh/cegukan (AAP): gumoh wajar (sedikit, setelah menyusu, tanpa kesakitan, berat naik); sendawakan posisi tegak, jangan beri makan berlebihan, hindari aktivitas intensif setelah makan, tidur tetap telentang (tidak miring); waspada: muntah hijau/kuning pekat, menyembur, berdarah, berat tidak naik, menolak minum, dehidrasi, sulit bernapas; cegukan normal.
- Tummy time (AAP HealthyChildren): sejak hari pertama, saat bangun dan diawasi, mulai 2–3 sesi singkat 3–5 menit, tingkatkan sampai 20–30 menit/hari terbagi; jangan pernah tidur tengkurap; tonggak umum 0–6 bulan (mengangkat kepala saat tengkurap 2 bln, tersenyum sosial 2 bln, meraih 4 bln, berguling 4–6 bln, duduk dibantu 6 bln) dengan catatan variasi; hindari layar untuk bayi < 2 tahun (WHO: < 1 tahun tidak disarankan layar).
- Kuning (AAP 2022): ikterus fisiologis muncul setelah 24 jam, memuncak hari 3–5, membaik 1–2 minggu; kuning dalam 24 jam pertama = gawat/ke dokter segera; tanda kuning berat: menyebar ke telapak tangan/kaki, kuning di seluruh tubuh, bayi sulit bangun/lemas/tidak mau menyusu, demam, feses pucat dan urine gelap; sering menyusu membantu; jangan dijemur tanpa panduan? (menjemur tidak menggantikan fototerapi; sinar matahari tidak disarankan sebagai terapi) — sampaikan "janganandalkan menjemur".
- Tanda bahaya newborn (WHO IMCI; Kemenkes): tidak mau menyusu, sulit dibangunkan, napas cepat (>60×/menit) atau sesak/tarikan dinding dada, kejang, kuning < 24 jam atau makin berat, tali pusat merah/bernanah/berbau, hipotermia/hipertermia, muntah terus-menerus, tidak BAK 24 jam? (tambahkan di artikel), diare berdarah; segera ke fasilitas kesehatan; telepon 119.
- Kesehatan mental Bunda (ACOG CPG No. 4 2023): baby blues (muncul 2–3 hari, berkurang < 2 minggu), depresi postpartum (sedih/menangis, cemas berlebihan, sulit tidur walau bayi tidur, kehilangan minat, merasa bersalah/tidak mampu, > 2 minggu atau mengganggu fungsi), psikosis postpartum (kebingungan, delusi, halusinasi — darurat), pikiran menyakiti diri/bayi = segera cari bantuan; dukungan pasangan/keluarga, konseling/terapi, obat menyusui dapat dipertimbangkan dengan dokter; cuci mata: bukan kegagalan Bunda.
- Setiap artikel: "Sumber" 2–4 rujukan, tanggal tinjauan 2027-01-01, disclaimer. Tidak menulis "ditinjau dokter" karena belum ada peninjau klinis; di README dicatat bahwa konten perlu ditinjau bidan/dokter sebelum rilis publik.

**Pencarian** (`EncyclopediaSearch`): case-insensitive, tokenisasi kata kunci (dipisah spasi, minimal satu kata cocok untuk setiap kata kunci) pada `title + summary + category + searchTerms + semua teks bagian`; skor: cocok judul 3, ringkasan/kategori/istilah 2, isi 1; urutkan skor lalu judul. Kosong → artikel `featured` semua domain? Tidak: hasil pencarian kosong menampilkan saran.

**Ilustrasi 2D**: 8 ilustrasi orisinal berpalet cream–coral–sage (gaya flat, garis lembut, karakter ibu & bayi yang sama seperti mockup) digambar sebagai SVG 240×150 (latch panel 120×82) lalu dirender ke PNG 4× (960×600; panel 480×328) dengan latar transparan dan disimpan di `res/drawable-nodpi/`: `ill_menyusui`, `ill_posisi`, `ill_hunger`, `ill_pump`, `ill_sleep`, `ill_soothe`, `ill_cord`, `ill_tummy`, `latch_salah`, `latch_benar`. Sumber SVG disimpan di `susui/design/illustrations/` untuk regenerasi. Di Compose, gambar ditampilkan dengan `Image(painterResource(...), contentDescription = ..., modifier = … , contentScale = ContentScale.Fit)`; ilus akan diskalakan ke lebar kartu. Latar kartu gradien krem/soft coral ditangani Compose, bukan bagian PNG.

**Layar artikel khusus**:
- `tanda-bahaya-newborn`: blok "hero" merah (bukan PNG): judul "Jangan menunggu sampai besok", teks, daftar 7 tanda bahaya (dari `sections`), catatan "bukan alat diagnosis", tombol "Telepon 119" (`Intent.ACTION_DIAL`, `tel:119`), sumber.
- `berapa-sering-dan-berapa-lama`: blok "angka" (kartu statistik dari bagian `cards` tanpa huruf).

### 6.6 Pembaruan konten

- `ContentUpdater` (kelas murni dengan injeksi `httpGet: (String) -> HttpResult`, `clock`, dan `install: (bytes) -> Unit` untuk pengujian; implementasi Android memakai `HttpURLConnection`).
- URL dasar: `BuildConfig.CONTENT_BASE_URL` = `https://raw.githubusercontent.com/<UPDATE_REPO>/main/content-pack/` — default mengikuti repo `alphacasss/susui`. Dapat diubah lewat `local.properties` (`susui.content.baseUrl`). Kosong → fitur pembaruan konten nonaktif dan UI menampilkan "Pembaruan konten belum diatur".
- Berkas: `manifest.json` → `{"schema":1,"version":2,"updated":"2027-02-01","file":"encyclopedia.json","sha256":"<64 hex>"}`; `encyclopedia.json` → paket dengan skema yang sama seperti aset bawaan.
- Algoritma `checkAndUpdate(installedVersion, force, allowMetered, isMetered, wifiOnly)`:
  1. Bila tidak `force` dan `now - lastChecked < 24 jam` → lewati (kecuali `force`).
  2. Bila `wifiOnly && isMetered && !force` → lewati.
  3. Ambil manifest (timeout 10 dtk); gagal → hasil `Unreachable`, konten lama tetap.
  4. Bila `manifest.version <= installedVersion` → `UpToDate`.
  5. Ambil `file`; verifikasi panjang & `sha256` (`MessageDigest`); parse + validasi via `EncyclopediaParser`; bila gagal → `Invalid`, konten lama tetap.
  6. Tulis atomik: `filesDir/content/encyclopedia.json.tmp` → `renameTo(encyclopedia.json)`; simpan versi & tanggal di prefs; hasil `Updated(version, updated)`.
- `EncyclopediaRepository`: memilih sumber aktif = berkas terpasang di `filesDir/content/encyclopedia.json` bila valid dan `version`-nya lebih tinggi dari aset bawaan; selain itu aset `assets/content/encyclopedia_v1.json`. Menyimpan `StateFlow<EncyclopediaContent>`.
- Pemicu otomatis: coroutine di `MainActivity`/ViewModel saat aplikasi dibuka (sekali per proses) bila `contentAutoUpdate` ON, memakai `ConnectivityManager` (butuh `ACCESS_NETWORK_STATE`) untuk cek jaringan meteran; senyap saat gagal. Hasil manual ditampilkan sebagai snackbar di Pengaturan.

### 6.7 Pembaruan aplikasi

Mengikuti pola `keuangan-kantor` (lihat `docs/superpowers/specs/2026-12-08-icon-splash-autoupdate-design.md` di proyek itu):
- `Version.parseVersionCode(tag)` → `major*10000 + minor*100 + patch`; `isNewer(latest, current)`.
- `ReleaseParser.parse(json)` → `ReleaseInfo(tagName, versionCode, apkUrl, releaseUrl, notes)`; memilih aset `Susui-v*.apk`; memakai `url` (API) lalu fallback `browser_download_url`.
- `AppUpdateChecker(repo, token)`: GET `https://api.github.com/repos/<repo>/releases/latest`, header `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2022-11-28`, opsional `Authorization: Bearer <token>`; repo kosong → `Configured=false`; HTTP gagal → null.
- `ApkDownload.downloadTo(...)`: redirect manual maks 5, token hanya di permintaan pertama (tidak ke CDN), `Accept: application/octet-stream`, timeout 15/30 dtk, progress 0–100, verifikasi magic `PK` & panjang.
- `ApkInstaller`: simpan ke `cacheDir/update.apk`, `FileProvider` authority `${applicationId}.fileprovider` dengan `res/xml/file_paths.xml` (`cache-path`), `ACTION_VIEW` + `application/vnd.android.package-archive` + `FLAG_GRANT_READ_URI_PERMISSION`; bila `canRequestPackageInstalls()` false → buka `ACTION_MANAGE_UNKNOWN_APP_SOURCES`; gagal → fallback browser `releaseUrl`.
- `AppUpdatePolicy` (murni): cache 24 jam, snooze 24 jam per versionCode, aksi dialog `[Unduh & pasang, Nanti, Buka di GitHub]`, menutup dialog tidak menunda, fallback browser bila izin/intent gagal.
- `UpdateViewModel` di UI: `available`, `status`, `progress`, `message`, `autoCheck`; dipanggil saat app start (auto, bila ON) dan dari layar `appUpdate`.
- Pengaturan `BuildConfig` di `app/build.gradle.kts`: `UPDATE_REPO` (`susui.update.repo`, default `alphacasss/susui`), `GITHUB_TOKEN` (`github.token`, default kosong), `CONTENT_BASE_URL` (`susui.content.baseUrl`, default `https://raw.githubusercontent.com/$UPDATE_REPO/main/content-pack/`). Nilai dari `local.properties` di-escape untuk string Java.

### 6.8 Pengaturan lain

- **Tema**: `SYSTEM`/`LIGHT`/`DARK` → `SusuiTheme` memilih palet terang/gelap; status bar mengikuti (edge-to-edge, ikon gelap/terang).
- **Ukuran teks**: skala 0.9/1.0/1.15/1.3 dikalikan ke `fontScale` sistem via `CompositionLocalProvider(LocalDensity provides Density(density, fontScale = systemFontScale * scale))`.
- **Cadangkan & pulihkan** (`BackupCodec` murni):
  ```json
  {"app":"susui","format":1,"exportedAt":"2027-01-01T08:00:00Z","records":[{"startTime":1767229200000,"side":"LEFT","durationMinutes":18}]}
  ```
  Validasi: `app == "susui"`, `format == 1`, `records` array, tiap item `startTime > 0`, `side ∈ {LEFT, RIGHT, BOTH}`, `durationMinutes` null atau 1..240. Impor mengganti seluruh catatan; setelah impor, jadwalkan ulang pengingat. Ekspor memakai `ActivityResultContracts.CreateDocument("application/json")`; impor memakai `OpenDocument`; baca/tulis via `ContentResolver` di `Dispatchers.IO`. Kesalahan ditampilkan sebagai snackbar.
- **Hapus semua catatan**: konfirmasi → `deleteAll()` → reschedule pengingat (anchor = now) → snackbar.
- **Tentang**: teks statis di `AboutScreen` + tautan sumber; versi dari `BuildConfig.VERSION_NAME`.

### 6.9 Privasi & izin

Manifest:
- `INTERNET`, `ACCESS_NETWORK_STATE` — pembaruan konten/aplikasi opsional.
- `POST_NOTIFICATIONS` — notifikasi pengingat (API 33+).
- `SCHEDULE_EXACT_ALARM` — alarm pengingat tepat waktu (API 31+).
- `USE_FULL_SCREEN_INTENT` — membuka layar alarm saat perangkat terkunci (opsional; pengguna dapat mengizinkan di Android 14+).
- `RECEIVE_BOOT_COMPLETED` — menjadwalkan ulang setelah perangkat menyala.
- `VIBRATE`, `WAKE_LOCK` — getaran; wake lock singkat di `AlarmReceiver` (≤ 10 detik, hanya di luar jam tenang) agar notifikasi selesai diposkan.
- `REQUEST_INSTALL_PACKAGES` — pemasangan APK pembaruan oleh pengguna.
- `android:allowBackup="false"`, `android:fullBackupContent="false"` (tanpa cadangan cloud otomatis), `android:usesCleartextTraffic="false"` (hanya HTTPS).

### 6.10 Arsitektur kode

```
susui/
├─ app/build.gradle.kts, src/main/AndroidManifest.xml
├─ src/main/assets/content/encyclopedia_v1.json
├─ src/main/assets/licenses/OFL-PlusJakartaSans.txt
├─ src/main/res/font/, res/drawable-nodpi/ill_*.png, res/mipmap-anydpi-v26/, res/values/
├─ src/main/java/id/zoldy/susui/
│  ├─ SusuiApplication.kt        (container manual: db, repo, settings, encyclopedia, updater, scheduler)
│  ├─ MainActivity.kt            (edge-to-edge, intent extras: open_record / open_alarm)
│  ├─ data/  FeedingRecord.kt, FeedingDao.kt, SusuiDatabase.kt, FeedingRepository.kt, SettingsStore.kt, BackupCodec.kt
│  ├─ reminder/ ReminderPolicy.kt, ReminderScheduler.kt, ReminderCoordinator.kt, AlarmReceiver.kt, BootReceiver.kt, NotificationHelper.kt
│  ├─ encyclopedia/ EncyclopediaModels.kt, EncyclopediaParser.kt, EncyclopediaSearch.kt, EncyclopediaRepository.kt, ContentUpdater.kt, ContentManifest.kt
│  ├─ update/ Version.kt, ReleaseInfo.kt, ReleaseParser.kt, AppUpdateChecker.kt, UpdatePolicy.kt, ApkDownload.kt, ApkInstaller.kt
│  └─ ui/ theme/, components/, home/, history/, reminder/, record/, encyclopedia/, settings/, alarm/, AppViewModel.kt, SusuiNav.kt
├─ src/test/java/id/zoldy/susui/ …Test.kt
├─ design/illustrations/*.svg     (sumber ilustrasi 2D)
├─ content-pack/                  (manifest.json + encyclopedia.json untuk pembaruan konten)
├─ docs/superpowers/specs/, docs/superpowers/plans/
├─ README.md
└─ gradle/, gradlew, settings.gradle.kts, build.gradle.kts, gradle.properties, local.properties (tidak di-commit)
```

- **DI manual** (`AppContainer` di `SusuiApplication`), tanpa Hilt.
- **ViewModel**: `SusuiViewModel` tunggal (AndroidViewModel) memegang `StateFlow` UI: `records`, `todaySummary`, `nextReminder`, `settings`, `content`, `updateState`, `snackbar`; aksi: `saveRecord`, `deleteRecord`, `undoDelete`, `setReminderEnabled`, `setInterval`, `setNextSide`, `setTheme`, `setTextScale`, `setQuietHours`, `setTone`, `setVibration`, `checkContentUpdate`, `checkAppUpdate`, `downloadUpdate`, `snoozeUpdate`, `backup`, `restore`, `deleteAll`, `snoozeReminder` (dari layar alarm), `dismissAlarm`. Alasan satu ViewModel: semua layar berbagi sumber state yang sama (catatan ↔ jadwal ↔ pengaturan) dan aplikasi kecil; dipecah per layar hanya bila perlu.
- **ReminderCoordinator** menjembatani perubahan (catatan/pengaturan) ke `ReminderScheduler` dan `SettingsStore.nextReminderAt`; fungsi murni di `ReminderPolicy` yang menentukan hasil.
- **Threading**: Room & I/O di `Dispatchers.IO`; semua state di `StateFlow`; UI mengumpulkan dengan `collectAsStateWithLifecycle`.

### 6.11 Penanganan error & state kosong

- Tidak ada jaringan → pembaruan gagal senyap (otomatis) atau snackbar jelas (manual); konten lama tetap.
- Konten terpasang rusak → repository jatuh ke aset bawaan.
- Alarm tidak tepat waktu karena izin → kartu peringatan di Beranda & Pengingat; alarm tetap dijadwalkan secara tidak tepat waktu (tetap berbunyi, hanya bisa bergeser).
- Catatan tidak bisa disimpan? Room insert di `Dispatchers.IO` dengan `runCatching` → snackbar "Gagal menyimpan catatan".
- Berkas cadangan tidak valid → snackbar, data lama tidak disentuh.
- Pencarian tanpa hasil, riwayat kosong, pengingat nonaktif, konten belum diperbarui → teks state kosong yang hangat (lihat 6.2).

## 7. Yang diserahkan ke builder

- Penulisan akhir 16 artikel (bahasa Indonesia sederhana, 250–550 kata per artikel) dengan struktur bagian di atas dan 2–4 sumber per artikel; tanggal tinjauan `2027-01-01`.
- Desain gambar 2D untuk 8 ilustrasi + 2 panel perlekatan (SVG → PNG 4×) dalam palet cream–coral–sage; boleh memakai ulang ilustrasi mockup (`ill-menyusui`, `ill-sleep`) sebagai titik awal.
- Warna/ukuran persis komponen (selama mengikuti palet & huruf di 6.1), durasi animasi transisi kecil (sheet & layar alarm), ikon vektor (Material Icons Core yang tersedia + beberapa path kustom).
- Ikon launcher adaptif: latar koral `#BE513C`, foreground putih berbentuk hati/drop ibu-bayi.
- Kalimat copy minor (snackbar, dialog) yang tidak disebut di atas.
- Pembagian berkas persis di dalam folder yang disebut 6.10.
- Skema `content-pack/` di root repo mengikuti 6.6 agar dapat langsung diunggah ke GitHub.

## 8. Rencana verifikasi

**Unit test JVM** (`./gradlew testDebugUnitTest`):
- `ReminderPolicyTest` — `computeNextReminder` (tanpa catatan, catatan baru, catatan lama, kandidat == now), `suggestNextSide` (semua kombinasi), `isInQuietHours` (22–05, 00–05, 12–14, start==end), format waktu/countdown/tanggal Indonesia, `progressTowardNext`, `elapsedText`, `resolveRecordTime` (jam lampau, jam depan → kemarin).
- `EncyclopediaParserTest` — aset bawaan valid, 16 artikel, 8 per domain, tiap kategori punya artikel, id unik, semua sumber ≥ 1, tipe bagian dikenal; input rusak ditolak dengan alasan.
- `EncyclopediaSearchTest` — cari "perlekatan", "tidur aman", "pompa", case-insensitive, beberapa kata, tanpa hasil.
- `BackupCodecTest` — roundtrip, format salah ditolak, side tidak dikenal ditolak, durasi di luar 1..240 ditolak.
- `VersionTest`, `ReleaseParserTest` (JSON contoh dengan aset `Susui-v1.1.0.apk`), `UpdatePolicyTest`.
- `ContentUpdaterTest` — up-to-date, update valid (checksum cocok → terpasang), checksum salah → ditolak, JSON rusak → ditolak, manifest gagal → `Unreachable`, jendela 24 jam, Wi-Fi-only.
- `ReminderNotificationTextTest` — teks notifikasi & layar alarm dari state (ada catatan / tanpa catatan, sisi berikutnya).
- `ReminderDecisionTest` — keputusan murni untuk alarm: di dalam jam tenang → `Silent` (tanpa full-screen/wake lock), di luar jam tenang → `Loud`; alarm utama berbunyi saat tunda tertunda → tunda dibatalkan; aksi tunda → jadwal tunda `now + 15 mnt`; catatan disimpan → tunda dibatalkan.

**Build**:
- `./gradlew assembleDebug` dan `assembleRelease` sukses; `./gradlew lint` tanpa error fatal (warning wajar).
- APK rilis ditandatangani keystore `keystore/susui.jks` (dibuat baru; password di `local.properties`), disalin ke `Susui-v1.0.0.apk`.

**Checklist manual perangkat** (ditulis di README; tidak dapat dijalankan tanpa perangkat):
1. Pasang APK, buka: Beranda tampil, tidak crash; minta izin notifikasi saat pengingat diaktifkan.
2. Catat menyusui (Kiri, durasi 15) → riwayat & ringkasan berubah; pengingat berikutnya = waktu mulai + interval.
3. Alarm berbunyi (layar hidup & terkunci) → notifikasi + layar alarm; "Catat" membuka sheet; "Tunda 15 mnt" menunda.
4. Reboot perangkat → alarm dijadwalkan ulang.
5. Jam tenang → alarm senyap.
6. Ensiklopedia: cari, filter kategori, buka artikel, perluas rujukan, Telepon 119 membuka dialer.
7. Pengaturan: tema gelap, ukuran teks, cadangkan → hapus semua → pulihkan.
8. Pembaruan: dengan repo/rilis uji → dialog versi baru → unduh → pemasang sistem.

## 9. Risiko & mitigasi

| Risiko | Mitigasi |
|---|---|
| Alarm tidak tepat waktu di perangkat OEM (Xiaomi/Oppo/dll.) | Panduan "Baterai & alarm latar belakang" di Pengaturan + peringatan izin; alarm tetap dijadwalkan. |
| Repository GitHub `alphacasss/susui` belum ada → pembaruan 404 | Diperlakukan sebagai "tidak dapat memeriksa"; tidak pernah crash; README menjelaskan cara mengaktifkan. |
| Konten kesehatan keliru | Ditulis dari pedoman resmi terverifikasi, daftar sumber di tiap artikel, tanggal tinjauan, disclaimer, tanpa klaim diagnosis; README menandai perlunya tinjauan bidan/dokter sebelum rilis publik. |
| Kanal notifikasi tidak bisa diubah setelah dibuat | Kanal per nada/getaran dihapus & dibuat ulang saat pengaturan berubah. |
| Font tidak dapat diunduh | Fallback `FontFamily.SansSerif`; dicatat di README. |
| Data hilang saat update aplikasi | Data di Room & SharedPreferences tidak disentuh oleh updater; migrasi Room disiapkan untuk versi skema berikutnya. |
