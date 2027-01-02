# Fase 1 (v1.0.9): Memo Sesi + Menit Per-Sisi — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Setiap sesi menyusui bisa punya memo opsional dan, bila berasal dari timer, rincian menit kiri/kanan.

**Architecture:** Terapkan `stash@{0}` (split per-sisi: migrasi DB 1→2, `FeedingTimer.sideSplit`, `activeFeedSwitchAt`, total rekap) yang diperluas dengan kolom `note` pada DB v2 yang sama dan `activeFeedFirstSide`; sambungkan split ke semua jalur selesai timer, memo ke form `RecordSheet`, lalu teruskan ketiganya ke CSV dan backup JSON (format tetap 1, field opsional).

**Tech Stack:** Kotlin + Jetpack Compose, Room, SharedPreferences-backed `SettingsStore`, JUnit JVM tests, Gradle.

**Spec:** `docs/superpowers/specs/2027-01-02-fase1-memo-persisi-design.md`

## Global Constraints

- minSdk 26 / compileSdk 36 / targetSdk 35; offline-first; tanpa akun.
- DB version 2, satu migrasi `MIGRATION_1_2` menambah `leftMinutes`, `rightMinutes`, `note` — semua nullable, baris lama tetap null.
- Memo maks 200 karakter, di-trim, kosong = null.
- Split: menit sebelum ganti sisi pertama = `firstSide`, sisanya sisi lain; `left+right == durationMinutes`. `Side.BOTH` sebagai sisi pertama/tanpa ganti yang diketahui -> split null sesuai aturan `sideSplit` di stash.
- Mengubah durasi saat edit catatan menghapus split (null); memo selalu dipertahankan.
- CSV: header lama + `,Menit kiri,Menit kanan,Memo` di akhir, escaping RFC4180 yang sama.
- Backup: `FORMAT` tetap 1; `note`/`leftMinutes`/`rightMinutes` opsional saat decode.

## Review Focus

- Ketukan ganti sisi dari notifikasi/widget/tile tepat sebelum selesai: split tetap menjumlah ke total (di-clamp oleh `sideSplit`).
- Timer yang dimulai dari sisi BOTH: split null, histori tetap seperti sebelumnya.
- Edit durasi catatan lama yang punya split: split hilang, memo tetap, tidak crash.
- File backup lama (tanpa field baru) tetap bisa dipulihkan; file baru dibuka versi lama -> field baru diabaikan parser lama.
- Memo berisi koma, kutip, newline: CSV tetap valid (escaping), backup JSON roundtrip persis.

---

### Task 1: Fondasi data (stash + note + firstSide)

**Files:**
- Apply: `git stash apply 'stash@{0}'` (6 file data; jangan banyak edit di luar perluasan ini)
- Modify: `app/src/main/java/id/zoldy/susui/data/FeedingRecord.kt` — tambah `val note: String? = null`
- Modify: `app/src/main/java/id/zoldy/susui/data/SusuiDatabase.kt` — migrasi 1→2 tambah `ALTER TABLE feeding_records ADD COLUMN note TEXT`
- Modify: `app/src/main/java/id/zoldy/susui/data/SettingsModels.kt` — tambah `val activeFeedFirstSide: Side? = null`
- Modify: `app/src/main/java/id/zoldy/susui/data/SettingsStore.kt` — baca/tulis `activeFeedFirstSide`; `startFeeding` mengisinya dengan sisi awal (null bila BOTH); `clearFeeding` mengosongkannya

**Interfaces:**
- Produces: `FeedingRecord(..., leftMinutes: Int? = null, rightMinutes: Int? = null, note: String? = null)`, `AppSettings.activeFeedFirstSide`, `FeedingTimer.sideSplit(startAt, endAt, firstSide, switchAt): SideSplit?` (dari stash), `WeekRecap.leftMinutes/rightMinutes`.

- [ ] **Step 1:** Apply stash; verifikasi `git status` hanya 6 file data dari stash yang berubah.
- [ ] **Step 2:** Tambahkan field/migrasi/key di atas.
- [ ] **Step 3:** Commit `feat: v1.0.9 fondasi data - kolom note, split per-sisi (DB v2)`.

### Task 2: Tes split + rekap (bukti fondasi)

**Files:**
- Test: `app/src/test/java/id/zoldy/susui/data/FeedingTimerTest.kt`, `app/src/test/java/id/zoldy/susui/data/FeedingMathTest.kt`

**Interfaces:**
- Consumes: `FeedingTimer.sideSplit`, `FeedingMath.weekRecap` (dari Task 1).

- [ ] **Step 1:** Tes `sideSplit`: tanpa ganti (semua ke sisi pertama), satu ganti di tengah (pembulatan menit terdekat, jumlah = total), `switchAt <= startAt` (semua ke sisi pertama), `switchAt > endAt` (di-clamp, jumlah = total), `firstSide == BOTH` -> null.
- [ ] **Step 2:** Tes `weekRecap` menjumlah `leftMinutes/rightMinutes` dalam jendela 7 hari; baris tanpa split = 0.
- [ ] **Step 3:** Jalankan `.\gradlew.bat testDebugUnitTest --tests "*FeedingTimerTest*" --tests "*FeedingMathTest*"` — lulus.
- [ ] **Step 4:** Commit `test: sideSplit per-sisi + rekap kiri/kanan`.

### Task 3: Simpan split di semua jalur selesai timer

**Files:**
- Modify: `app/src/main/java/id/zoldy/susui/reminder/TimerActions.kt` (`finish`)
- Modify: `app/src/main/java/id/zoldy/susui/SusuiViewModel.kt` (jalur selesai timer di dalam aplikasi; cari fungsi finish timer yang membuat `FeedingRecord`)
- Modify: `app/src/main/java/id/zoldy/susui/SusuiViewModel.kt` (`saveRecord`) — terima `note: String?`, teruskan ke record; saat edit, bila `durationMinutes` berubah dari record lama maka `leftMinutes/rightMinutes = null`, selain itu pertahankan split lama.

**Interfaces:**
- Consumes: snapshot settings (`activeFeedStart`, `activeFeedFirstSide`, `activeFeedSwitchAt`, `activeFeedSide`, `activeFeedBoth`), `FeedingTimer.sideSplit` + `durationMinutes`.
- Produces: `saveRecord(id: Long?, side: Side, startTime: Long, durationMinutes: Int?, note: String?)`.

- [ ] **Step 1:** Di kedua jalur finish: hitung `end = System.currentTimeMillis()` sekali, `minutes = durationMinutes(start, end)`, `split = snapshot.activeFeedFirstSide?.let { FeedingTimer.sideSplit(start, end, it, snapshot.activeFeedSwitchAt) }`, simpan `leftMinutes = split?.leftMinutes, rightMinutes = split?.rightMinutes, note = null`. Urutan seperti kode lama: baca snapshot -> hitung -> `clearFeeding()` -> simpan.
- [ ] **Step 2:** Ubah `saveRecord` sesuai Interfaces; pemanggil lama diperbarui di Task 4.
- [ ] **Step 3:** Compile: `.\gradlew.bat assembleDebug` — sukses (pemanggil RecordSheet belum diubah boleh gagal compile hanya bila signature berubah; bila begitu, kerjakan Step 1 Task 4 lebih dulu, lalu compile ulang).
- [ ] **Step 4:** Commit `feat: simpan split per-sisi dari timer + memo di saveRecord`.

### Task 4: Form memo + tampilan Riwayat & rekap

**Files:**
- Modify: `app/src/main/java/id/zoldy/susui/ui/record/RecordSheet.kt` — state `noteText` (awal dari `record?.note`), `OutlinedTextField` "Memo (opsional)" maks 200 char dengan counter, kirim `noteText.trim().takeIf { it.isNotEmpty() }` ke `saveRecord`, reset saat sheet dibuka untuk target baru.
- Modify: `app/src/main/java/id/zoldy/susui/ui/components/RecordRow.kt` — bila split ada & salah satu > 0 tampilkan `Kiri x mnt · Kanan y mnt`; bila `note` ada tampilkan baris memo muted maks 2 baris.
- Modify: `app/src/main/java/id/zoldy/susui/ui/history/HistoryScreen.kt` — di kartu rekap 7 hari, bila `leftMinutes + rightMinutes > 0` tampilkan `Kiri x mnt · Kanan y mnt`.

**Interfaces:**
- Consumes: `saveRecord(..., note)` dari Task 3; field record dari Task 1; `WeekRecap.leftMinutes/rightMinutes`.

- [ ] **Step 1:** Implementasikan tiga perubahan UI di atas; jangan ubah perilaku zona waktu/preset durasi yang ada.
- [ ] **Step 2:** `.\gradlew.bat assembleDebug` — sukses.
- [ ] **Step 3:** Commit `feat: memo di form catatan, menit per-sisi di Riwayat & rekap`.

### Task 5: CSV + backup membawa field baru

**Files:**
- Modify: `app/src/main/java/id/zoldy/susui/data/FeedingCsv.kt` — `HEADER = "Tanggal,Waktu mulai,Sisi,Durasi (menit),Waktu selesai,Menit kiri,Menit kanan,Memo"`; baris menambah tiga kolom (escaping untuk memo).
- Modify: `app/src/main/java/id/zoldy/susui/data/BackupCodec.kt` — `BackupRecord(..., leftMinutes: Int?, rightMinutes: Int?, note: String?)`; encode menulis field opsional (hanya bila non-null); decode membaca bila ada (validasi 0..240; note string, trim, maks 200 -> di luar itu `BackupFormatException`).
- Modify: `app/src/main/java/id/zoldy/susui/SusuiViewModel.kt` (`importBackup`) — petakan field baru ke `FeedingRecord`.
- Test: `app/src/test/java/id/zoldy/susui/data/FeedingCsvTest.kt`, `app/src/test/java/id/zoldy/susui/data/BackupCodecTest.kt`

- [ ] **Step 1:** Tes CSV: header baru, baris tanpa split/memo punya 3 kolom kosong, memo dengan koma/kutip ter-escape benar.
- [ ] **Step 2:** Tes backup: roundtrip dengan field baru; decode JSON lama tanpa field baru -> null; nilai kiri/kanan di luar 0..240 -> `BackupFormatException`.
- [ ] **Step 3:** Implementasikan perubahan di atas.
- [ ] **Step 4:** Jalankan kedua suite test — lulus. Commit `feat: CSV & backup membawa memo + menit per-sisi`.

### Task 6: Rilis v1.0.9

**Files:**
- Modify: `app/build.gradle.kts` -> `versionCode = 10900`, `versionName = "1.0.9"`
- Modify: `README.md` (versi, fitur memo/per-sisi, status verifikasi setelah rilis), release notes + skrip publish di folder temp opencode seperti rilis sebelumnya.

- [ ] **Step 1:** `.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease lint --console=plain` di background; verifikasi jumlah tes, lint 0 error, `apksigner verify --print-certs`, `aapt2 dump badging` (1.0.9/10900).
- [ ] **Step 2:** Salin APK ke `Susui-v1.0.9.apk`, commit `feat: v1.0.9 - memo sesi + menit per-sisi`, tag `v1.0.9`, push `main` + tag.
- [ ] **Step 3:** Jalankan skrip publish; verifikasi unduhan ulang SHA-256 cocok, API `releases/latest` -> v1.0.9, redirect 302 -> `tag/v1.0.9`; commit docs status verifikasi, push.
- [ ] **Step 4:** Drop stash yang sudah diterapkan (`git stash drop 'stash@{0}'`) hanya setelah Task 1 ter-commit.
