# Desain Fase 1 (v1.0.9): Memo sesi + menit per-sisi

Tanggal: 2027-01-02. Status: menunggu persetujuan.

## Konteks & urutan kerja (disepakati: bertahap per rilis)

- **Fase 1 — v1.0.9 (desain ini):** memo opsional per sesi menyusui (`FeedingRecord.note`) + menyelesaikan pekerjaan "menit per-sisi" yang sudah terparkir di `stash@{0}`.
- **Fase 2 — v1.1.0 (desain terpisah nanti):** Pelacak Popok (basah/kotor waktu), Pumping & stok ASIP (volume, waktu perah, kedaluwarsa, dipakai), Botol (volume & sumber).
- **Fase 3 — v1.2.0 (desain terpisah nanti):** Profil Bayi (nama, tanggal lahir, jenis kelamin, BB/PB lahir), Tumbuh Kembang (grafik berat terhadap usia), checklist Imunisasi acuan IDAI/Kemenkes berdasarkan tanggal lahir.

## Masalah Fase 1

Timer sudah bisa `Ganti sisi`, tetapi hasil sesi hanya menyimpan sisi akhir ("Kedua sisi") dan total menit. Pengguna tidak bisa melihat berapa menit di kiri vs kanan, dan tidak ada tempat menulis catatan bebas (mis. "payudara kiri nyeri", "menyusu sambil tidur").

## Yang dibangun (Fase 1)

1. **DB v2 (belum pernah rilis, jadi satu migrasi):** `feeding_records` tambah `leftMinutes`, `rightMinutes`, `note` (nullable). Migrasi 1→2 dari stash diperluas dengan kolom `note`; baris lama tetap null. Tidak ada migrasi kedua yang perlu dipikirkan pengguna.
2. **Split per-sisi:** stash sudah punya `FeedingTimer.sideSplit`, `activeFeedSwitchAt`, dan total kiri/kanan di `FeedingMath.weekRecap`. Ditambah penyimpanan `activeFeedFirstSide` di `SettingsStore`, lalu **semua jalur selesai timer** (tombol aplikasi, notifikasi, widget, tile) menghitung split saat menyimpan:
   - Semua menit sebelum ganti sisi pertama = sisi pertama; sisanya = sisi lain; kiri+kanan selalu sama dengan total durasi.
   - Batasan jujur: ganti sisi kedua/kesetiaan berikutnya tidak dipisah ulang; menit setelah ganti pertama dijumlahkan ke sisi seberangnya.
   - Sesi manual/tanpa timer: `leftMinutes/rightMinutes = null`.
3. **Memo:** field teks opsional di form catatan (`RecordSheet`, mode baru & edit), maks. 200 karakter, di-trim, kosong = null. Sesi dari timer (notifikasi/widget/tile) tersimpan tanpa memo dan bisa ditambah kemudian lewat edit catatan.
4. **Edit catatan:** memo selalu bisa diubah. Split dipertahankan apa adanya, **kecuali bila durasi diubah saat edit — split dikosongkan** agar angka lama tidak berbohong.
5. **Tampilan:** baris Riwayat menambah baris kedua bila ada: `Kiri 8 mnt · Kanan 7 mnt`, lalu memo (muted, maks. 2 baris). Rekap 7 hari menampilkan total kiri/kanan bila ada data split.
6. **CSV & backup:**
   - CSV: tambah kolom akhir `Menit kiri,Menit kanan,Memo` (dengan escaping yang sama).
   - Backup JSON tetap `format=1`; field `note`, `leftMinutes`, `rightMinutes` opsional saat decode (file lama -> null), dan ikut dipulihkan saat impor.

## Bukan tujuan (Fase 1)

Tidak ada sinkronisasi cloud/akun, tidak ada perubahan jadwal imunisasi, tidak ada interpretasi medis atas split/memo.

## Keputusan builder (bisa dikoreksi)

- Satu migrasi DB v2 untuk ketiganya karena v2 belum rilis.
- Split tidak dihitung ulang dari riwayat ganti sisi yang kompleks; hanya ganti pertama yang jadi batas.
- Mengedit durasi menghapus split, bukan menskaling ulang secara diam-diam.

## Verifikasi

Unit test baru/diupdate: `sideSplit` (tanpa ganti, satu ganti, ganti sebelum mulai/lewat selesai -> di-clamp, mulai dari BOTH -> null, jumlah selalu = total), CSV kolom baru + memo dengan koma/kutip, `BackupCodec` roundtrip file baru dan file lama tanpa field baru, rekap kiri/kanan `FeedingMath`. Lalu siklus penuh `testDebugUnitTest assembleDebug assembleRelease lint`, commit, tag `v1.0.9`, rilis GitHub.
