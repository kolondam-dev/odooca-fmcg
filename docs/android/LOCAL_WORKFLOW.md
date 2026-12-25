# Handoff bersama — Odooca Field Android

Mandat pemilik 19 November 2026. GitHub `kolondam-dev/odooca-fmcg` adalah sumber bersama untuk pertukaran baseline dan commit. ANDROID - LEAD DEV, ANDROID - DESIGN dan ANDROID - DEV menjalankan pekerjaan pada checkout Codex Cloud masing-masing. Instruksi ini menggantikan handoff bundle antarchat.

| Ref | Fungsi |
|---|---|
| `agen/android-baseline-Codex-Mobile-Native` | Branch baseline bersama. Commit integrasi spesifikasi yang dipatok: `9c1ee23099ae4a5c4758972ddac842d03bcdc552`. Tip branch memuat handoff dan arahan Lead yang berlaku. |
| `39172de900668263676577d843a095bf90065ec2` | SHA main acuan saat baseline disiapkan. |
| `75b39a890eb6dbd6446e31cca452ffa0518c71fb` | Baseline lokal sebelumnya, dipertahankan sebagai ancestor. |
| `agen/android-design-Codex-Mobile-Native` | Branch hasil Design. |
| `agen/android-dev-Codex-Mobile-Native` | Branch hasil Dev. |

## Aktifkan checkout tim

Periksa status dan branch lokal sebelum melakukan perubahan. Dari checkout repo Cloud sendiri:

```bash
git status --short --branch
git fetch origin refs/heads/agen/android-baseline-Codex-Mobile-Native:refs/remotes/origin/agen/android-baseline-Codex-Mobile-Native
git merge-base --is-ancestor 9c1ee23099ae4a5c4758972ddac842d03bcdc552 origin/agen/android-baseline-Codex-Mobile-Native
git show -s --format='%H %s' origin/agen/android-baseline-Codex-Mobile-Native
```

Buat branch kerja tim dari tip baseline yang sudah diperiksa. Contoh Dev: `git switch --no-track -c agen/android-dev-Codex-Mobile-Native origin/agen/android-baseline-Codex-Mobile-Native`. Design memakai nama branch Design di tabel. Jika branch sudah ada lokal atau remote, periksa riwayat dan lanjutkan branch tersebut. Merge baseline bila diperlukan dan selesaikan konflik tanpa membuang pekerjaan. Ikuti `AGENTS.md`, `docs/AGENT_PROTOCOL.md`, `docs/DEVELOPMENT.md`, `docs/HANDOFF.md`, dan [CI selection](../CI_SELECTION.md).

## Arahan Lead untuk kedua tim

Dokumen ini adalah rujukan operasional tetap untuk kedua task. Lead mencatat perubahan strategi, workflow, baseline atau acceptance di sini sebelum meminta tim mengikutinya. Briefing menyebut keputusan, alasan, SHA acuan dan tindakan terpisah untuk Design dan Dev, termasuk bila salah satu scope dapat berjalan seperti sebelumnya. Instruksi pemilik terbaru tetap berlaku. Hasil diskusi antar-agent dan checkpoint disimpan di repo sehingga pemilik dapat berfokus pada keputusan produk dan otorisasi.

Setiap tim mengambil ref baseline bersama pada awal atau saat melanjutkan sesi, sebelum mulai paket baru, dan sebelum menyerahkan checkpoint. Baca file dari ref remote-tracking yang baru di-fetch tanpa mengganti branch kerja:

```bash
git fetch origin refs/heads/agen/android-baseline-Codex-Mobile-Native:refs/remotes/origin/agen/android-baseline-Codex-Mobile-Native
git show origin/agen/android-baseline-Codex-Mobile-Native:docs/android/LOCAL_WORKFLOW.md
```

Catat SHA arahan yang dibaca dalam checkpoint branch tim. Jika perubahan menyentuh pekerjaan aktif, bandingkan base/head, pertahankan commit dan perubahan lokal, lalu selaraskan di checkpoint sebelum memperluas pekerjaan yang terdampak. Laporkan konflik, gap kontrak atau akses beserta SHA di handoff branch tim. Pekerjaan yang independen dapat diteruskan. Lead membaca kedua branch saat review, memberi arahan lanjutan di GitHub, dan memeriksa delta masing-masing.

## Keputusan Lead · 2026-12-25T16:47:47+07:00 · freeze v1 diterima, buka migrasi A10 saja

[Checkpoint Dev](https://github.com/kolondam-dev/odooca-fmcg/commit/d86ae1f6cea19d08e9fa543a4bd971cb9574a65c) berparent 97001cf314798de1dd34da70a3f77e9f9deb016a, author dan committer fkolondam. Hanya 1.json, HANDOFF dan log. Dev melaporkan dua ekspor KSP bersih identik. Lead membaca langsung blob 1e306ed245aa0c13782c4368c79cce0bfd2c79ad, 7190 byte, SHA-256 dcf229ba9785f4626e33e60c5b49229a8fb6c97e5a04602db4ee44e0fa214544. Versi 1, identityHash c48a7f13faa937640e4535d083f33c6c. SQL snapshot, outlet, outbox dan setup Room berhasil pada SQLite sementara, integrity_check ok. [BU] Migrasi Room aktual dan pemulihan perangkat.

### Satu tugas Dev · struktur penyimpanan draf dan bukti upgrade

Basis wajib d86ae1f6cea19d08e9fa543a4bd971cb9574a65c di agen/android-dev-Codex-Mobile-Native. Verifikasi tip dan aturan repo. Ikuti kontrak opsi A di bawah. Checkpoint ini berhenti setelah A10 dan isolasi DAO, sebelum writer foto, repository pemulihan, UI atau Submit.

- Batasi perubahan ke android/core/data pada db (OdoocaDatabase, dua entitas baru, DAO dan migrasi), schemas/.../2.json, tes migrasi file-backed dan konfigurasi test modul hanya bila perlu. Sertakan HANDOFF dan log. Pertahankan 1.json persis. Room v2 menambah draf dengan kunci ownerId + draftId dan percobaan tulis foto dengan FK komposit, writeId dan path privat unik. Simpan scope, revisi, status dan metadata sesuai opsi A. Relasi READY per slot harus terikat ke draf dan owner yang sama, tanpa cascade delete. Batasi baca dan mutasi pada owner dan draf. Tolak perubahan dengan revisi usang.
- Daftarkan Migration(1,2) eksplisit di OdoocaDatabase.create. Tambah hanya tabel dan indeks baru. Uji upgrade melalui builder produksi dengan DB v1 asli dari 1.json yang dipin. Gunakan data sintetis dua owner, snapshot, outlet, pasangan evidence dan command pending serta receipt. Buktikan user_version 1 lalu 2, schema hasil upgrade sesuai ekspor v2 dan instalasi baru, seluruh kolom serta relasi lama identik, file dan hash tetap utuh, dua tabel baru kosong. Uji kelanjutan antrean sesuai owner dan urutan melalui transport palsu terpisah tanpa kirim nyata. Jangan mengarang draf v1.
- Setelah upgrade, simpan draf A dan B dengan draftId sama. Tutup dan buka kembali. Uji baca serta mutasi silang, FK salah, revisi usang dan isolasi READY. Tidak ada enqueue akibat migrasi atau pembacaan. Pertahankan file lama tanpa adopsi otomatis. Uji integritas DB dan foreign_key_check. Dilarang fallback destruktif, reset, cleanup, TTL atau perubahan protokol.
- Pertahankan AndroidManifest.xml blob 51943dfe3f2bdd330a5bb398d4535047c4ed3e16 dengan allowBackup dan fullBackupContent false. data_extraction_rules.xml blob fe61eb717cdd80547e154e273ea5e82d6a7f02f5 mengecualikan root, file, database, sharedpref dan external pada cloud-backup serta device-transfer. Verifikasi juga manifest hasil build. Jangan ubah app atau aturan transfer.
- Dampak tes TAMBAH. Laporkan SHA kandidat, diff, hash kedua schema, XML A10 dan regresi 3 VisitStorage + 9 OutboxSession tanpa skip/error/gagal, hasil ANDROID_GATE_BASE=d86ae1f6cea19d08e9fa543a4bd971cb9574a65c bash android/tools/integration_gate.sh --gradle dan batas [BU]. Gunakan author fkolondam, verifikasi parent dan update non-force. Hentikan bila memerlukan perubahan di luar batas. Lead meninjau sebelum tahap selanjutnya. A01/A02/A06/A11 lengkap dan S4 tetap [BU]. S2 cleanup HOLD.

## Keputusan Lead · 2026-12-25T15:20:56+07:00 · pemulihan draf aktif sebelum Submit

Franky menyetujui opsi A pada 25 Desember 2026 pukul 15.18 WIB. Draf aktif dan foto yang selesai disimpan wajib pulih setelah aplikasi dihentikan paksa, hanya untuk pemilik yang sama. Mandat ini menggantikan tugas cleanup S2 sebelumnya. S1 diterima khusus draft #224. S2 cleanup HOLD. S3 migrasi dan S4 penghentian proses menunggu bukti. DEC-03 terpisah. #217 HOLD. #224 dan #225 tetap draft.

### Arsitektur dan urutan Dev

Dev tunggal di agen/android-dev-Codex-Mobile-Native, basis 97001cf314798de1dd34da70a3f77e9f9deb016a. Verifikasi tip, aturan repo dan baseline ini sebelum menulis. Lead meninjau tiap checkpoint. Bila tip bergeser, cocokkan ulang sebelum lanjut. Gunakan fkolondam, HANDOFF dan log sesuai protokol. Jangan membawa riwayat draft lain.

1. **Bekukan v1 dahulu.** OdoocaDatabase.kt blob 5a38605e240a94bcec14d87e744440064f090fce berisi Snapshot, Outlet dan Outbox, version 1, exportSchema aktif. Konfigurasi KSP core/data blob 9391b9c7ef35177eaaf880ee6745c50c85d872e3. Pada basis asli bersih, dari android jalankan ./gradlew :core:data:kspDebugKotlin dengan toolchain terkunci. Simpan keluaran asli core/data/schemas/com.kolondam.odooca.field.data.db.OdoocaDatabase/1.json dalam commit Dev tersendiri beserta asal SHA, versi, identityHash, SHA-256 dan hasil reproduksi bersih. Pastikan tiga tabel sesuai dan file dilacak. Jika ekspor tidak tersedia atau berbeda, STOP sebelum v2. Jangan mengarang JSON, mengambil schema cabang lain atau memicu CI manual.
2. **Room v2 aditif untuk kebutuhan pemulihan.** Sesudah pin v1 terverifikasi, tambahkan tabel draf kunjungan dan tabel percobaan tulis foto di database yang sama. Draf memakai kunci (ownerId, draftId), identitas server dan perusahaan, outlet, gudang bila relevan, hari bisnis WITA, versi snapshot dan referensi penugasan, data formulir minimum serta revisi. Foto terikat ke draf lewat FK komposit tanpa cascade delete, captureUuid, slot lokal, writeId unik per percobaan, status, metadata capture yang diperlukan, path relatif privat unik, ukuran dan SHA-256. Simpan referensi versi READY aktif per slot secara atomik. Slot tidak menetapkan binding backend. Jangan simpan token atau identitas sensitif di nama file/log.
3. **Migrasi eksplisit 1→2.** Daftarkan Migration(1,2) pada builder produksi OdoocaDatabase.create dan gunakan jalur yang sama pada tes. Hanya CREATE tabel baru dan indeks sesuai schema Room. Ekspor dan lacak 2.json, pastikan 1.json tidak berubah. Tanpa DROP/reset, fallback destruktif, perubahan tabel lama atau rekonstruksi draf v1 di memori. Media lama tanpa bukti kepemilikan tetap LEGACY_UNKNOWN, tidak diadopsi otomatis.
4. **Penyimpanan lokal.** Catat WRITING sebelum menulis file unik di area privat persisten di luar cache dan backup. Tulis ke file sementara, sinkronkan dan tutup, rename atomik pada volume yang sama, periksa ukuran dan hash. Transaksi Room mengikat READY dan revisi draf hanya jika owner, generasi sesi dan revisi masih cocok. Akui tersimpan setelah commit. Retake gagal mempertahankan versi READY sebelumnya. Kondisi terputus atau ambigu tidak boleh dipromosikan, ditimpa atau dihapus. Jangan menerima path arbitrer, symlink atau path yang keluar dari direktori privat.
5. **Restore terpisah dari Submit.** Ambil owner dari sesi tervalidasi. Batasi semua query, preview dan akses file pada owner serta scope yang sesuai. Batalkan hasil async dan kosongkan preview saat 401, logout atau ganti akun. Validasi ulang sesi, hash dan scope sebelum menampilkan. Perubahan hari WITA, outlet, company, assignment atau snapshot memblokir Submit sampai validasi dan revisi eksplisit yang sah. Jangan menggeser tanggal, memindahkan draf, enqueue atau mengirim saat restore. Gunakan aturan validasi server yang sudah ada. Jika tidak ada bukti otorisasi, tahan akses terkait.

### Batas perubahan dan acceptance

Batas awal android/core/data pada db, DAO, migrasi, repository draf, penyimpanan privat, schema dan tes terkait. Perubahan build modul hanya untuk fixture migrasi bila memang diperlukan. Uji melalui entry point penyimpanan yang sebenarnya. Bila pengaitan UI, sesi, izin atau backup memerlukan perubahan di luar batas, laporkan titik sambung ke Lead dahulu. Tidak ada worker baru, perubahan pengiriman, kontrak backend, desain, TTL, cleanup atau purge. PREPARED dengan UUID/waktu/payload/dependensi tetap, QUEUED atomik bersama outbox dan replay persis adalah tahap lanjutan. Jangan membuka Submit dari draf pulih sebelum pengamanan tersebut terbukti.

- A01 dan A02. Simulasikan interupsi saat WRITING, setelah rename dan sebelum commit. Tidak ada READY palsu. Sesudah commit, hentikan paksa aplikasi sesungguhnya, buka lagi tanpa clear data dan buktikan owner A memulihkan draf serta byte dan hash identik. File hilang atau rusak memblokir penggunaan. Reopen JVM dilaporkan terpisah dari S4 nyata.
- A06. A → 401 → B → A termasuk pergantian sesi saat pembacaan. B tidak bisa melihat preview, membuka atau mengirim draf A meski tahu ID. A kembali pada scope cocok dapat memulihkan. Uji hari berikutnya dan assignment dicabut. Nol enqueue baru dan nol pengiriman draf sebelum Submit eksplisit. Sesudah Submit dan restart hanya satu pasangan evidence → command. Bukti akhir ini tetap [BU] sampai tahap Submit terintegrasi.
- A10 dan A11. Buat DB v1 dari schema asli dengan dua owner, snapshot, outlet, evidence, antrean pending dan receipt. Buka melalui migrasi resmi, validasi schema v2 dan bandingkan seluruh nilai, hash, UUID, path, dependensi, payload, status dan receipt. Pastikan antrean dapat dilanjutkan sesuai owner dan urutan. Tabel baru kosong, file legacy tetap utuh tanpa preview lintas akun. Buka ulang v2 dan verifikasi draf baru.
- Serahkan SHA, diff, gate dari basis Dev, XML dan bukti sebelum/sesudah termasuk penghitung kirim, API perangkat dan batas pengujian. Hanya data sintetis. Dampak tes TAMBAH. [BU] Ekspor v1, implementasi, migrasi, pemulihan dan perangkat sampai bukti tersedia. Hentikan perubahan yang memerlukan keputusan bisnis atau operasi destruktif.

## Keputusan Lead · 2026-12-25T13:46:19+07:00 · S1 diterima untuk draft #224, Dev lanjut S2 terbatas

Keputusan ini menggantikan status konflik dan instruksi menunggu pada de5fdbe. [Draft #224](https://github.com/kolondam-dev/odooca-fmcg/pull/224) tetap terbuka. [CI Android](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51741449101) lulus pada checkout 1dc91452b50ef3f24e0ecdba45208b53fc4c631d, parent pertama main d8ebcfbccc900f52eaec9ba647f8d40567e93537, kedua head 6d44b6050c54467da560a00ecd48808e92151a86. Impact, guards, domain, data, build dan gate lulus. Emulator, B09 dan POCO dilewati.

[Job data](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51741449101/job/159953148334) dan [XML](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51741449101/artifacts/17831556744) cocok dengan SHA-256 ZIP a0dc6f216d148352eb0c92f6f00c8bf2fa7d15cc2b419e6c0a9c3138dfd50460. VisitStorageIntegrationTest 3/3 dan OutboxSessionIntegrationTest 6/6, nol skip, error dan gagal. Blob 30913762580bf33ac34feaead30c7a0cd231ed9d. Kasus fullOnCommandRollsBackEvidenceAndRetryPersistsSameIntentExactlyOnce lulus. Injeksi SQLiteFullException sintetis memeriksa transaksi aktif dan evidence sebelum command. Payload percobaan wajib terisi dan identik setelah retry. Rollback, reopen, foto di disk, satu pasangan dan kontrol owner lain lulus. Draf di memori. [BU] Disk penuh fisik, perangkat, process death S4 dan gate Dev 3+9 terpisah. Tanpa persetujuan merge.

### Dev tunggal · S2 media privat, satu skenario orphan

1. Pada agen/android-dev-Codex-Mobile-Native dari 97001cf314798de1dd34da70a3f77e9f9deb016a, mulai baca-saja. Verifikasi tip, aturan repo, baseline ini, kesamaan blob S1 dan jalur aktual tulis file, commit metadata, referensi lintas owner serta cleanup. Periksa tes yang sudah ada. Bila tip bergeser, mekanisme cleanup belum ada atau bukti orphan tidak tegas, laporkan gap dan matriks ke Lead sebelum mengubah runtime.
2. Jika ada jalur aman, tambah hanya tes pada entry point yang ada di direktori privat sintetis. Simulasikan interupsi setelah file ditulis sebelum metadata commit. Jalankan cleanup dua kali. Hanya orphan yang terbukti boleh hilang di putaran pertama. Putaran kedua tanpa perubahan. Bandingkan byte dan referensi kedua owner untuk file sedang ditulis, draf, evidence pending, lineage koreksi, receipt yang diperlukan dan status ambigu. Pertahankan semuanya. Tanpa penghapusan data nyata, TTL, keputusan DEC-03, perubahan skema, S3/S4 atau pekerjaan badge.
3. Serahkan matriks lifecycle, diff unik, SHA, log dan HANDOFF, hasil sebelum/sesudah serta XML melalui ANDROID_GATE_BASE=97001cf314798de1dd34da70a3f77e9f9deb016a bash android/tools/integration_gate.sh --gradle pada kandidat Dev. Tandai [BU] bila runner belum tersedia. Lead menilai bukti dan integrasi. Jangan ubah #224, #217, #225 atau Design. Tidak ada dispatch manual.

## Keputusan Lead Android · 2026-12-25T13:38:39+07:00

Catatan ini memperbarui status 1dab075. Mandat S1 dan QA offline tetap terbatas.

- Lead menerbitkan hanya delta VisitStorageIntegrationTest.kt dari Dev 97001cf314798de1dd34da70a3f77e9f9deb016a pada [draft #224](https://github.com/kolondam-dev/odooca-fmcg/pull/224), parent 7c9855f0ef260827844c9d4cde6471c995c42e32 → ead8cff5929ac10255394952dcbd026d810a6974. Blob 30913762580bf33ac34feaead30c7a0cd231ed9d. GitHub melaporkan konflik dengan main d8ebcfbccc900f52eaec9ba647f8d40567e93537. HANDOFF dan log berubah di kedua sisi. Pertahankan semua entri saat sinkronisasi disetujui.
- [BU] CI baru. Catat head, base, checkout dan XML tanpa skip, error atau gagal. Target #224 3 VisitStorageIntegrationTest + 6 OutboxSessionIntegrationTest. Pada Dev dari c616b2aa94ac3455900fc07167773c529a8eaee1 perlu 3 + 9 dan gate Gradle terpisah. Bukti 8/8 lama belum mencakup injeksi. Dev menunggu review Lead tanpa mengulang S1 atau memulai S2.
- S1 menguji SQLiteFullException sintetis setelah evidence dalam transaksi aktif, sebelum insert command. Wajib buktikan injeksi tercapai, rollback setelah reopen, foto di disk dan antrean owner lain utuh, retry UUID dan byte payload identik, satu pasangan terkait. Draf di memori cukup untuk S1. Disk penuh fisik dan pemulihan proses [BU]. Pemulihan draf setelah process death masuk S4.
- Design ef604a573b1288bd6de220667a8e49ad95931e79 → 243e44384c21b940595f6debbf3788970f8bd4a2. Kandidat historis adfd070 tetap terpisah. Inventaris offline 22/22 diterima. Clipping aktual, playback, perangkat dan Figma native [BU]. Jangan menambah navigasi 36 ke 35. Native HOLD.
- #221 selesai di main. #217 tetap HOLD. #225 terpisah, data 429. Pertahankan SDK main dan dependensi domain badge saat integrasi diizinkan.

## Prioritas Lead Android — 25 Desember 2026 · instruksi aktif setelah ee863e0

Lead tunggal menerima handover Dot ee863e0. Dot tidak menjalankan implementasi paralel. Instruksi ini mengatur urutan kerja. Acceptance S1–S4 dari 24b44e6 dan keputusan visual di bawah tetap berlaku.

**Checkpoint bersama.** Saat mulai, masing-masing tim fetch baseline dan catat ACK di HANDOFF serta log branch tim dengan SHA instruksi ini, base, tip aktual, scope dan blocker. Mulai slice tanpa menunggu tim lain. Kirim checkpoint saat slice selesai atau segera saat terblokir, sebelum pindah slice. Sertakan rentang commit, HEAD kode yang diuji, planner, gate, dampak tes, bukti tersanitasi dan [BU]. Laporkan pergeseran tip sebelum menerapkan delta. Lead memeriksa ref remote, diff dan bukti sebelum integrasi. Pertahankan kedua riwayat HANDOFF dan log. Hanya Lead mengelola branch PR. Tanpa PR duplikat, merge, deploy atau dispatch manual.

### Dev — tuntaskan S1 saja pada branch Dev dari c616b2a

1. Bandingkan #224 (7c9855f) terhadap cdb47cd dan working tree Dev. Merge base Dev dan #224 adalah 6773215, kandidat 24 commit di depan dan 6 di belakang Dev. Satu-satunya delta kode #224 terhadap cdb47cd adalah VisitStorageIntegrationTest.kt. Jika belum ada, ambil hanya berkas tes itu dari 7c9855f setelah memeriksa API Room dan OutboxRepository. Pertahankan kedua tes persis bila kompatibel, catat asal dan setiap adaptasi. Jalankan ulang pada Dev. Jangan salin log, seluruh branch atau perubahan badge.
2. TAMBAH tes Room file-backed untuk kegagalan tulis setelah evidence sebelum command, termasuk simulasi storage penuh yang deterministik. Buktikan injeksi tercapai, rollback setelah reopen, draf/foto dan antrean owner lain utuh, tanpa sukses semu. Pulihkan ruang dan ulangi intent dengan UUID dan byte payload identik. Harus tersisa satu pasangan terkait tanpa duplikasi. Laporkan simulasi terpisah dari disk penuh fisik. Koreksi implementasi lokal minimal bila tes membuktikan cacat.
3. Pisahkan commit adopsi tes dari delta S1. Gunakan gate --gradle dengan base Dev sesuai instruksi di bawah. Sertakan XML kedua tes asal dan kasus baru, regresi 03A serta hasil sebelum/sesudah. Lead membandingkan dengan #224 dan hanya membawa delta unik ke PR itu setelah dependensi 03A direview. S2 → S3 → S4 tetap antre sesuai acceptance, tanpa TTL baru.

### Design — DES-02/D01, QA pilot offline dari ef604a5

Design memegang migrasi Figma. Rekonsiliasi Screens B 244c32f terhadap referensi Penpot beku. Serahkan satu checkpoint pemetaan foundations → master/instance ProductCard → screen 35/36, termasuk token, overrides, prototype, inset/status bar, daftar selisih dan bukti yang masih hilang. Uji matriks enam varian badge approved, B default, nol/besar/unknown, 320/360 dp dan font 200%. Bedakan hasil offline, rencana TalkBack dan readback aktual. Jangan menebak node atau mengubah visual.

Branch Design dan #225 bertemu di 92da15d, kandidat 432 commit di depan dan 7 di belakang Design. Gunakan d808329 sebagai referensi Compose saja. Jangan impor kode ke Design. Saat rate limit berlaku, tahan penulisan Figma. Setelah akses pulih verifikasi file, versi dan master existing lebih dulu. Pilot native memerlukan bukti bindings, screenshot/diff per state dan navigasi. Migrasi 76 screen menunggu review pilot. Mock tidak memenuhi acceptance native.

### Review Lead dan urutan integrasi

- Main 1d7cf194126065b2ae15ad72abb542adf8d74876 maju dua commit dari merge base ketiga PR cdb47cd. Delta hanya android/gradle/libs.versions.toml (#222). Lead memeriksa ulang kompatibilitas dan gate setelah sinkronisasi kandidat. Hasil CI berikut berlaku pada checkout masing-masing.
- #217 5d44c4d DRAFT/HOLD. PWA Browser merah pada 8591f8d, belum ada verdict Supervisor atas 1a248cc. Full regression kandidat akhir wajib. Jangan membawa Storage atau badge.
- #224 7c9855f, tujuh workflow lulus. Log data b0e0293c6468e681b05f570fddc926648fe7c4a6 dan XML 17814037975 diperiksa, 8/8. Rollback duplicate command dan reopen valid terbukti. S1 parsial, storage penuh dan retry belum terbukti. S2–S4 terbuka.
- #225 d808329, checkout data/domain/build d2b4b562bb89fe00c1d713e44d4f65f938b1229b. XML 17814422091 diperiksa, 76/76 termasuk empat StockQuantityTest. Build lulus. Data gagal sebelum tes karena HTTP 429 nativeruntime-dist-compat 1.0.20, gate merah. Lead menahan retry sampai akses dependency dan mandat runner jelas. Pertahankan pin dan oracle. Wajib XML Gradle untuk dua StockCatalogTest dan gate hijau. Runtime ProductCard menunggu target native dan mapping Design. Tidak ada tugas badge paralel untuk Dev.
- Optional emulator, perangkat dan B09 kedua kandidat SKIP. Pisahkan #215, #221, DEC-03 dan kontrak binding/replay dua evidence B02/B09. Visual dua slot wajib tetap berlaku. Harga mengikuti Odoo. Perubahan visual baru kembali ke Franky.

### Arahan aktif — DEV-03B Storage DIBUKA · 25 Desember 2026

**Android Dev boleh langsung implementasi, menguji, commit dan push checkpoint** di `agen/android-dev-Codex-Mobile-Native` dari `c616b2aa94ac3455900fc07167773c529a8eaee1`. Fetch baseline untuk membaca instruksi. Pertahankan riwayat Dev dan periksa perubahan jika tip bergerak. Acuan spesifikasi [DEV_SPEC](https://github.com/kolondam-dev/odooca-fmcg/blob/5d44c4d/docs/android/DEV_SPEC.md) dan [N3/R05](https://github.com/kolondam-dev/odooca-fmcg/blob/5d44c4d/docs/android/ARCHITECTURE.md). SHA integrasi 5d44c4d adalah acuan baca. Gunakan base Dev di atas untuk menghitung delta Storage.

Pekerjaan berjalan paralel dengan investigasi PWA. PR #217 DEV-03A tetap draft/HOLD di 5d44c4d. Jangan memasukkan Storage ke #217. Lead menangani integrasi terpisah setelah verdict DEV-03A dan penyegaran main. Jika ada temuan 03A, laporkan ke Lead agar perbaikannya terisolasi. Tanpa perubahan PWA, backend, kontrak API atau aktivasi produksi.

**Acceptance dan dampak tes TAMBAH**

| ID | Skenario dan bukti minimum | Syarat lulus |
|---|---|---|
| S1 | Room, injeksi gagal tulis di tengah enqueue dan simulasi storage penuh. Ulangi setelah ruang tersedia. | Command dan dependency tersimpan bersama atau seluruh transaksi dibatalkan. Tidak ada antrean parsial atau sukses semu. Draf dapat dipulihkan dan retry intent yang sama menghasilkan satu command dengan UUID serta byte payload tetap. |
| S2 | Media privat, simulasi crash antara penulisan file dan commit metadata. Jalankan cleanup dua kali dengan orphan sintetis dan kontrol aktif lintas akun. | Orphan terverifikasi dibersihkan secara idempoten. File yang masih ditulis, draf, evidence pending, lineage koreksi dan receipt yang masih diperlukan tetap utuh. Status ambigu dipertahankan. Catat matriks lifecycle. DEC-03 terbuka, tanpa TTL produksi. |
| S3 | Uji jalur migrasi Room yang didukung dengan basis data versi lama berisi dua owner, draf, evidence, antrean pending dan receipt. Catat versi dan perbandingan sebelum/sesudah. | Upgrade tanpa penghapusan data. Owner, relasi, hash, UUID, payload, status dan receipt valid. Antrean dapat dilanjutkan sesuai owner dan urutan evidence sebelum command. Jangan menaikkan versi hanya demi tes. |
| S4 | Uji buka ulang penyimpanan dan recovery setelah proses mati sebelum serta sesudah commit. Lampirkan bukti emulator dengan SHA/API dan hasil tiap fase. | Sebelum commit tidak ada pekerjaan parsial. Sesudah commit pekerjaan pulih satu kali tanpa duplikasi atau akses lintas akun. Bedakan simulasi JVM dari penghentian proses nyata. |

**Urutan kerja dan penyerahan**

1. Mulai S1 di `core/data`, lanjutkan S2–S4. Pisahkan commit per perubahan yang dapat direview. Pertahankan regresi DEV-03A untuk 401, overlap worker, pergantian akun dan replay.
2. Pada HEAD bersih yang sudah di-commit, jalankan `ANDROID_GATE_BASE=c616b2aa94ac3455900fc07167773c529a8eaee1 bash android/tools/integration_gate.sh --gradle`. Laporkan planner, suite, jumlah tes, lint, build dan validasi kontrak. Jika toolchain terbatas, jalankan gate tanpa Gradle dan tandai sisanya [BU] untuk runner Lead.
3. Push checkpoint beserta `docs/HANDOFF.md` dan log agen. Sertakan base/head, scope, dampak tes, matriks S1–S4, bukti sintetis tersanitasi, blocker dan [BU]. Checkpoint parsial boleh dikirim untuk review. Acceptance akhir menunggu bukti lengkap dan gate kandidat integrasi. Lead mengatur runner jika diperlukan. Gunakan fixture disposable bila melibatkan Odoo.
4. Design tetap DES-02/D01 dari ef604a5 sesuai arahan 25 Desember di bawah. Tidak ada dependensi visual untuk memulai S1.

### Handover koordinasi Android — 25 Desember 2026

Tambahan checkpoint untuk Lead Dev, Android Dev/Code, dan Android Design. Arahan pembukaan DEV-03B di `24b44e6fc5ee2c37b93c9ba518f8b152eb9431e3` serta acceptance S1–S4 di atas tetap berlaku. Tujuan handover: lanjutkan pekerjaan yang sudah ada tanpa mengulang implementasi, melalui branch tim masing-masing. Tidak mengubah main, PR #217, kontrak backend atau mandat merge/deploy. Ketiga tim membaca kembali tip baseline sebelum bekerja dan mencatat SHA arahan yang diterima.

#### ANDROID — LEAD DEV (owner koordinasi track)

- Baseline main saat kandidat dibuat: `cdb47cd82c312df591967b5efef4f211fbe9a92e`. Periksa ulang main, tip baseline, Dev, Design, serta ancestry kandidat. Pisahkan keputusan produk/contract dari implementasi. Lead membagi slice, dependency, base/head, acceptance, test impact dan penanggung jawab; mengarahkan Dev dan Design lewat ref ini; menerima checkpoint, melakukan review integrasi dan mengelola status/PR. Jangan menganggap handover sebagai approval merge.
- [PR #217](https://github.com/kolondam-dev/odooca-fmcg/pull/217) DEV-03A tetap DRAFT/HOLD, HEAD `5d44c4dfcca5c5fdb18cf9f01183cdeb2027a2f6`; PWA merah adalah blocker track PWA. Bukti historis API 35 pada `1a248cc` perlu verdict Supervisor bila digunakan lintas SHA. Jangan masukkan Storage atau badge ke #217.
- Terima dua draft yang sudah dibuka secara terpisah dari main (belum merged): [#224 DEV-03B](https://github.com/kolondam-dev/odooca-fmcg/pull/224), HEAD `7c9855f0ef260827844c9d4cde6471c995c42e32`, branch `agen/android-dev03b-storage-checkpoint-dot`; [#225 StockQuantityBadge](https://github.com/kolondam-dev/odooca-fmcg/pull/225), HEAD `d8083297c86e561e9df10f2d59e3da3498017124`, branch `agen/android-stockbadge-dot`. Jangan membuat ulang atau menyatukan kedua PR secara otomatis. Petakan delta terhadap branch Dev/Design, terapkan checkpoint melalui jalur integrasi yang ditetapkan Lead; pertahankan seluruh entri docs/HANDOFF.md dan log agen.
- **#224:** [CI Android](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51698394456) lulus pada checkout merge `b0e0293c6468e681b05f570fddc926648fe7c4a6` (impact/guards/domain/data/build/gate). [XML data](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51698394456/artifacts/17814037975): 8/8, termasuk dua tes Room baru. S1 baru sebagian; S2–S4 belum tertutup. 
- **#225:** [CI Android](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51698647284) checkout merge `d2b4b562bb89fe00c1d713e44d4f65f938b1229b`. Build, guards, domain lulus; [domain XML](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51698647284/artifacts/17814422091) 76/76 termasuk 4 StockQuantityTest. [Data job](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/51698647284/job/159814540581) berhenti saat resolusi Robolectric nativeruntime-dist-compat 1.0.20 dari Maven Central (HTTP 429), bukan assertion test. Data/gate FAIL; dua StockCatalogTest pernah lulus langsung pada Kotlin/JUnit lokal, belum dibuktikan oleh Gradle CI. Jangan melemahkan test/pin atau mengubah code untuk menutupi kegagalan infra. Lead tentukan retry pada SHA yang sama setelah ketersediaan dependency dan otorisasi runner dikonfirmasi. Optional B09/emulator/perangkat fisik pada kedua run SKIP, bukan PASS.
- Lead mengunci urutan integrasi dan gated acceptance. PR #215 masih bukti APK acceptance yang ditunda; #221 isu compileSdk terpisah. Jangan menabrak scope atau memicu workflow manual tanpa mandat yang sesuai. DEC-03 retensi, binding dua evidence dan gap server tetap keputusan Lead/maintainer/pemilik, bukan keputusan visual.
- Minta acknowledgement pada branch tim masing-masing, lalu terbitkan rencana slice dan dependensi di baseline ini. Tetapkan berikutnya satu slice kecil per agent serta syarat penutupan; laporkan SHA, bukti, blocker dan keputusan owner.

#### ANDROID — DEV/CODE (implementasi dan bukti)

- Awali dari branch Dev `agen/android-dev-Codex-Mobile-Native` pada `c616b2aa94ac3455900fc07167773c529a8eaee1` atau tip baru tervalidasi. Baca S1–S4 di atas; reconcile #224 dengan Dev branch sebelum mengadopsi dua tesnya. Jangan cherry-pick buta, duplikasi, atau membuat PR ketiga yang tumpang tindih.
- Pada #224, `VisitStorageIntegrationTest` membuktikan `duplicateCommandRollsBackNewEvidenceAndPreservesOtherOwnerAfterReopen` dan `validCheckInPersistsBothLinkedRowsAndOriginalPhotoAfterReopen` melalui Room file-backed. Lanjutkan S1 storage penuh/injeksi kegagalan tulis, recovery intent sama; S2 orphan/lifecycle idempoten dan data aktif lintas owner; S3 migrasi versi didukung dengan antrean pending; S4 process death nyata sebelum/sesudah commit. Jangan menetapkan TTL produksi atau mengubah DB version hanya demi tes. Bukti JVM berbeda dari emulator dan Odoo disposable. Checkpoint parsial per S1–S4 dengan gate, planner, artefak dan [BU].
- Pada #225, reusable Compose badge dan mapper telah ada; A/B/C x 2/3 tier, B default, presentasi dipilih per instance (bukan auto-switch). Nol eksplisit berbeda dari unknown; tier yang tersedia tetap tampil saat 0. Gunakan rasio SKU dan stok server sesudah reservasi dalam ekuivalen karton; pack sama dengan carton bukan distinct inner. Jangan membuat data stok/rasio palsu. API/backend tidak diubah; belum ada native ProductCard yang bisa dipasang sebagai integration target. Tunggu Lead dan Design untuk target screen, contoh konteks, token, kontrak, 320/360 dp, 200% font dan TalkBack. Tindak lanjut CI sesuai Lead, tanpa perubahan pin/tes karena 429.
- Preserve DEV-03A owner/generation, UUID, byte payload, receipt dan retry invariants. Cek gap kontrak bersama Lead dan backend maintainer (dua foto, pricing, stock, receipt, status) sebelum perubahan. No Railway/produksi. Commit/push hanya sesuai mandat branch tim dan checkpoint.

#### ANDROID — DESIGN (DES-02/D01, Figma migration)

- Strategi baru: **Figma menjadi target library native dan Penpot menjadi referensi beku untuk fidelity**. Lanjutkan DES-02/D01 dari `ef604a573b1288bd6de220667a8e49ad95931e79` dan rekonsiliasi Screens B `244c32f`, master/instances, serta perubahan terakhir. Jangan restart dari library historis. Detail akses, tautan file, source export, migration kit dan ledger disimpan privat untuk Design; cari brief handover Dot di akun pemilik. Tidak ada publikasi library, reset, pergantian akun, atau upgrade paket tanpa persetujuan.
- **Keputusan visual yang telah disetujui:** StockQuantityBadge menggantikan simbol lama dengan tiga presentasi A (compact), B (labeled, default), C (strip), masing-masing 2/3 tier. Pemilihan instance eksplisit; ikon semantik largest/inner/smallest, nilai dan label editable, nol tampil jika tier berlaku, unknown tetap terpisah. Native master dan enam variant sudah diverifikasi; pertahankan master tunggal dan archive, jangan rebuild. PR #225 seam Compose belum merupakan acceptance screen.
- Migrasi bertahap: validasi akses file existing dan budget request, foundations dan alias/styles, master dependency graph dan ProductCard, dua pilot screen 35/36 + prototype, visual/structural readback dan mapping Compose; setelah pilot valid, baru batch screen lain dan prototype. Staged kit telah diuji dengan mock saja; bukan klaim execute/readback Figma. Jangan membuat duplikat, detach massal, meratakan screen menjadi gambar, atau menebak IDs. Rate limit saat verifikasi: HOLD untuk penulisan sampai readback bisa dilakukan. Saat akses terbatas, kerjakan inventory, mapping dan QA offline saja.
- Acceptance desain: preserve geometri, tipografi, warna, spacing, layout asli, variables/styles, components/variants, instances/overrides, vector, clipping/transform, navigation/overlays, flow starts. Setiap perbedaan visual atau perilaku ditandai HOLD, enhancement hanya setelah approval pemilik. Uji ProductCard dengan jumlah nol/besar/unknown, label SKU, layar sempit dan font scale; jangan diam-diam auto-switch variant. Prioritaskan state D01 login, snapshot, sesi/account, lokasi, dua foto, queue/recovery/receipt; jangan menyatakan status resmi tanpa server proof. Inset/status bar, overflow dan state domain dibuktikan terhadap referensi; perbaikan desain diusulkan, bukan perubahan kontrak.
- Serahkan checkpoint native Figma ke Lead: node/versi, source-to-target map, screenshot/diff per state, native bindings dan prototype readback, daftar HOLD/approved changes, acceptance Compose dan blocker. Catat SHA checkpoint docs Design di branch Design. Setelah D01 direview, Lead mengarahkan D02–D06 sesuai DESIGN_SPEC dan capability backend.

### Riwayat arahan awal

- **Design:** Lanjutkan DES-00/DES-01 setelah fetch baseline. Pertahankan audit token dan D01-r0. Selesaikan matriks serta mapping yang dapat diverifikasi sambil menunggu tautan Figma. PJP opsi C dan carry-over eksplisit masuk rancangan. Serahkan hasil di branch Design.
- **Dev:** Lanjutkan DEV-01A setelah fetch baseline dan siapkan DEV-01B sesuai bukti yang tersedia. Pekerjaan emulator dapat berjalan paralel dengan Design. Gunakan versi desain yang sudah direview ketika mulai implementasi visual D01. Serahkan hasil di branch Dev dan laporkan bukti per API.
- **Lead:** Review dua checkpoint dari branch GitHub masing-masing. Saat strategi atau workflow berubah, perbarui arahan kedua tim di dokumen ini dan pastikan ref remote menunjuk ke revisi yang sudah diverifikasi. Keputusan produk dan otorisasi tetap diminta dari pemilik sesuai cakupan.

### Review Lead — DES-00/DES-01 D01-r1

**Diterima sebagai checkpoint dokumentasi** pada Design HEAD `37d97ebbff83fdc1a8dcc9edd98bbd9943482b45`, parent arahan `92da15d` dan main acuan `39172de`. [Checkpoint D01-r1](https://github.com/kolondam-dev/odooca-fmcg/blob/37d97ebbff83fdc1a8dcc9edd98bbd9943482b45/docs/android/DES01_D01_CHECKPOINT.md) siap menjadi referensi untuk perencanaan UI dan tes. Lead menjalankan ulang gate statis pada SHA penuh, memeriksa 22 ID unik dan trace/link, serta menghitung ulang pasangan kontras. **Dampak test: CUKUP** untuk perubahan dokumentasi ini. Penerimaan visual, perangkat dan runtime Odoo tetap di milestone masing-masing.

- **Design:** lanjutkan bagian DES-02 yang bisa diverifikasi, termasuk varian komponen, fokus, status receipt dan target uji 48 dp. Pertahankan status 0/62 frame diperiksa sampai file sumber/library dan area review Figma ditetapkan. Navy, label dan format jam rencana tetap untuk review pemilik. Waktu kejadian tetap `HH.mm.ss` WITA.
- **Dev:** lanjutkan DEV-01A/01B tanpa menunggu Figma. Pakai D01-r1 untuk memetakan tes, dengan scope smoke tetap berjalan pada layar yang tersedia. Implementasi visual D01 memakai frame/versi yang diterima. Saat mengerjakan D01-05c/d, gunakan counterexample receipt 2xx dengan UUID cocok dan status yang tidak dikenal. Source saat ini memetakan status di luar `accepted`/`needs_approval` ke `REJECTED`. UI hanya boleh menampilkan penolakan resmi untuk receipt `rejected` yang valid. Arahkan status tak dikenal ke state kendala protokol/review, dan uji pembedaan dengan receipt bisnis valid, 403 tanpa receipt, dan respons yang gagal diparse. Scope tes repository/API dan Compose masuk slice D01 terkait, terpisah dari smoke emulator.
- **Dependensi:** jalur resmi PJP opsi C, carry-over, absensi dan AR tetap bergantung pada B03/B04/B07. Persetujuan checkpoint ini memberi jalur lanjut desain dan perencanaan tes. Perubahan kode, freeze desain dan integrasi membutuhkan bukti sesuai gate masing-masing.

### Review Lead — DEV-01

**HOLD untuk acceptance runtime** pada Dev HEAD `dcad2156ee918a264aa93c71f63835306c25069a`. [Diff checkpoint](https://github.com/kolondam-dev/odooca-fmcg/compare/92da15d...dcad2156ee918a264aa93c71f63835306c25069a). Lead menjalankan gate statis pada SHA tersebut, Bash syntax dan uji host laporan instrumentation untuk hasil absen, lulus dan duplikat. Hasil gate: Ruff, 14 manifest, 29 tes kontrak CI dan token lulus. Planner memilih full regression, 11 suite, karena workflow dan tes control plane berubah. Build APK dan tes Kotlin yang dilaporkan Dev merujuk sumber `9d51fb8`. Gate Gradle penuh serta bukti API 24/35 belum tersedia.

**Dampak test: TAMBAH.** Gate lama membuktikan build, lint, domain dan data. Kelas baru perlu bukti yang membedakan APK terpasang dari aplikasi benar-benar mencapai Login setelah cold start dan mampu menjalankan flow awal. Pertahankan emulator opt-in dan required context yang ada. Jalankan smoke API 24/35 dahulu pada SHA kandidat, lalu UI instrumentation bila smoke lulus di keduanya. Lampirkan hasil KVM, image revision, SHA, hash APK, boot/install, Login dan laporan UI. Android required gate dan full regression harus dibuktikan sesuai planner pada kandidat integrasi terkini.

- **Dev:** pertahankan scope DEV-01 dan commit yang ada. Belum ada run GitHub untuk checkpoint saat ditinjau. Dispatch oleh Lead lewat GH CLI menerima `Forbidden` saat akses endpoint workflow; akses melalui Cloud Desktop juga belum tersedia. Bukti lokal tidak menutup acceptance emulator. DEV-02A dan perluasan visual D01 tetap di luar checkpoint.
- **Design:** lanjutkan DES-02 dan pekerjaan yang independen dari emulator. Ref Design kini `6abeef3a7c3a8ecb232854efbd4e6e948308b78d` dengan parent dan tree identik dengan checkpoint `37d97eb`; perubahan metadata tidak mengubah verdict DES-00/DES-01. File/library Figma dan penerimaan visual tetap terbuka.

### Arahan Lead — toolchain main setelah PR #173

Main acuan untuk **kandidat integrasi DEV-01 berikutnya** adalah `127287a`, yang memuat [PR #173](https://github.com/kolondam-dev/odooca-fmcg/pull/173): AGP 9.5.1, Gradle 9.9.1, Kotlin 2.4.21 dan compileSdk 37. `targetSdk` tetap 35. Pemasangan SDK di workflow memakai paket `platforms;android-37.0`. API emulator 24/35 tetap menjadi matriks acceptance runtime.

- **Dev:** pertahankan checkpoint `dcad2156ee918a264aa93c71f63835306c25069a` sebagai bukti historis. Sinkronkan kandidat DEV-01 terhadap main ini dan selaraskan workflow, SDK install dan pin wrapper dalam skrip serta tes dengan toolchain yang sudah di-merge. Pertahankan emulator opt-in, required gate, dan acceptance per API. Catat SHA kandidat dan hasil pemeriksaan; DEV-02A masih di luar scope. Gate lokal menggunakan SHA main baru. Acceptance runtime tetap HOLD dan full regression berjalan pada SHA integrasi.
- **Design:** checkpoint draft DES-02-r0 pada `0f2739c7904fc4674b0e66ec83f78aefba2f60b0` sudah terlihat. Lanjut review visual dan dokumentasikan keputusan Figma. Upgrade toolchain tidak menghentikan alur ini. Approval visual dan inventaris frame sumber tetap mengikuti review pemilik.
- **Akses Actions:** pada pemeriksaan Lead, whitelist `api.github.com` belum efektif pada instance yang sedang berjalan dan koneksi HTTPS ditolak proxy dengan 403. Lead memverifikasi jaringan dan akses Actions setelah pengaturan instance aktif.

### Review Lead — DEV-01 pada toolchain PR #173

**HOLD untuk runtime** pada kandidat `7bcd5aab839092b96de862be1b2b045fb0ceab2f`, `refs/heads/agen/android-dev-Codex-Mobile-Native`. Parent kandidat adalah checkpoint Dev `dcad215` dan main `69c6e053a02870fa28ee4d8e45bfebbda125e588`. [Definisi workflow pada SHA kandidat](https://github.com/kolondam-dev/odooca-fmcg/blob/7bcd5aab839092b96de862be1b2b045fb0ceab2f/.github/workflows/android.yml). Lead menjalankan gate statis pada SHA penuh: Ruff, 14 manifest, 30 tes kontrak CI, Bash syntax dan token lulus; semua job Android yang dimiliki main identik pada kandidat. Job tambahan hanya smoke opt-in API 24/35. Planner memilih full regression (11 suite).

**Dampak test: TAMBAH.** Instalasi yang berhasil dapat terjadi tanpa tampilnya Login. Matriks harus membuktikan boot, instalasi, cold start dan Login pada kedua API serta menyimpan bukti SHA, hash APK dan image. Instrumentation menyusul setelah dua smoke lulus. Gate statis dan build lokal belum membuktikan runtime atau lint/Robolectric yang tertahan mirror Maven.

Untuk Lead yang memiliki akses Actions, verifikasi identitas berizin `Actions: write`, status workflow aktif, dan ref Dev menunjuk SHA di atas sebelum dispatch. `main` memiliki `android.yml` tetapi belum memuat input emulator, jadi gunakan **ref workflow branch Dev** dan pin checkout ke SHA kandidat. Jalankan Android dengan `force_all=true`, `emulator_smoke=true`, `emulator_ui=false`. Setelah kedua API lulus, ulangi dengan `emulator_ui=true`. Verifikasi `android-gate` pada run Android dan jalankan `full-regression.yml` dengan input `ref` SHA yang sama, `purpose=audit`. Full Regression Gate tidak memanggil suite Android, sehingga bukti Android harus diverifikasi tersendiri. Catat run ID, SHA checkout dan hasil per job; status penerimaan hanya berubah setelah bukti sah. Sesi Lead ini masih menerima 403 dari proxy pada `api.github.com`; akses metadata Lead lain belum membuktikan izin dispatch. Belum ada dispatch yang terverifikasi dari sesi ini.

- **Dev:** checkpoint sudah diterima untuk penjadwalan pengujian. Pertahankan SHA dan scope DEV-01 selama penerimaan. DEV-02A dan perluasan visual D01 menunggu checkpoint berikutnya.
- **Design:** lanjutkan DES-02 dan review desain secara paralel. Referensi Penpot dan dua foto check-in tetap di jalur desain; pekerjaan kontrak bukti dan implementasi visual berada di luar DEV-01.

### Arahan Lead — integrasi DEV-01A/01B

- **Lead:** Integrasikan checkpoint Dev `7bcd5aab839092b96de862be1b2b045fb0ceab2f` dengan main `69c6e053a02870fa28ee4d8e45bfebbda125e588` pada `agen/android-integration-dev-01-Codex-Mobile-Native`. [Draft PR #177](https://github.com/kolondam-dev/odooca-fmcg/pull/177) memakai SHA integrasi `27d74284c86d536836be369cd383417c094bb3fb`. Gate statis Lead lulus dan planner memilih 11 suite. PR memicu CI wajib. Lead memeriksa hasil pada SHA PR. Smoke dan instrumentation API 24/35 tetap bukti acceptance terpisah. **Dampak test TAMBAH** sesuai review DEV-01. Runtime tetap HOLD.
- **Dev:** Handoff diterima dan Lead mengambil alih integrasi. Pertahankan checkpoint; tindak lanjut implementasi menunggu temuan yang spesifik dari CI atau pengujian runtime. DEV-02A dan implementasi visual D01 berada di luar PR ini.
- **Design:** Lanjutkan review DES-02-r1 pada checkpoint `46788ad0b0fdded5f8c0c1107e7058ac6ffcf1d0` dan catat versi/node serta hasil review visual. Dua foto check-in tetap memerlukan review binding B02/B09 dengan Lead dan maintainer. Pekerjaan DES-02 berjalan paralel; checkpoint desain belum masuk PR DEV-01.

### Tindak lanjut CI — PR #177

- **Dev:** Tindak lanjuti kegagalan [domain-tests](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/44857861509/job/136704210173) pada kandidat Lead `27d7428`. Gradle melaporkan `:core:domain:test FROM-CACHE`, lalu validator gagal karena `contract-samples/check_in.json` hilang. Task saat ini memasok lokasi lewat `contract.out` tanpa mendeklarasikan direktori sampel sebagai output. Buktikan reproduksi cache hit pada checkout bersih dan bahwa tiga sampel dipulihkan serta validator OpenAPI lulus setelah perbaikan. Pertahankan assertion, gate dan scope. Serahkan SHA perbaikan di branch Dev dengan bukti cold run dan cache hit.
- **Design:** Lanjutkan DES-02-r1 sesuai arahan di atas. Temuan Gradle tidak mengubah checkpoint desain.
- **Lead:** PR tetap draft. Data tests lulus, build dilewati, dan android-gate gagal karena domain-tests. Lead mengintegrasikan SHA perbaikan dan memeriksa ulang CI. Bukti emulator tetap HOLD.

### Review Lead — perbaikan cache domain PR #177

- **Lead:** Perbaikan Dev `f23ea50204d13f018bc40872c01ce3b4d5bf288e` terintegrasi pada `a74613c5d3295a5fc706c57de393328fe4e7f2e9`. Gate statis lulus dan planner memilih 11 suite. **Dampak test CUKUP** untuk delta cache: bukti Dev mencakup reproduksi sampel hilang, cold run dan pemulihan ketiga sampel identik dari cache lintas checkout. [CI PR #177](https://github.com/kolondam-dev/odooca-fmcg/pull/177/checks) memverifikasi SHA integrasi. Runtime API 24/35 tetap HOLD.
- **Hasil CI Android:** [Run 44873451351](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/44873451351) lulus untuk domain dan validator OpenAPI, data, lint/build serta required android-gate. Pemeriksaan lintas suite PR dan bukti emulator masih terbuka.
- **Dev:** Tindak lanjut cache selesai. Lanjutkan hanya jika ada temuan baru.
- **Design:** Lanjutkan review DES-02-r1 dan catat hasil di branch Design.

### Tindak lanjut Lead — smoke API 24/35 pada PR #177

- **Lead:** Dispatch GitHub berhasil pada `a74613c5d3295a5fc706c57de393328fe4e7f2e9`. [Run 44881381326](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/44881381326) membuktikan akses KVM dan instalasi SDK pada kedua runner. Kedua job berhenti sebelum boot: `sdkmanager` memasang platform-tools 37.0.3 sedangkan skrip mensyaratkan 37.0.1. Artefak diagnostik tersedia untuk API 24 dan 35. Runtime HOLD; instrumentation menyusul setelah kedua smoke lulus.
- **Dev:** Selaraskan provisioning dan pin toolchain. Periksa juga revisi emulator dan image kedua API yang belum dicapai pemeriksaan. Pertahankan validasi revisi dan bukti per tahap, lalu serahkan SHA dan hasil verifikasi.
- **Design:** Lanjutkan DES-02-r1 secara paralel.

### Arahan Lead — PR #177 siap direview

[PR #177](https://github.com/kolondam-dev/odooca-fmcg/pull/177) sudah siap direview pada `fef6f3edd7fe1d31d79d5da108271cd96e8fe1d4`, tersinkron dengan main `16b909e416eb42d89ac3269d261d2d78581ad230`. Gate statis lulus; CI pada SHA baru perlu diperiksa.

- **Dev:** Provisioning `4e832de` terintegrasi. [Smoke c9585c8](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/44986280681) lulus API 24; API 35 berhenti pada resolusi dependency Gradle setelah provisioning. Lead menilai ulang pada SHA terbaru sebelum meminta perubahan implementasi.
- **Design:** Lanjutkan review DES-02-r1.
- **Lead:** Runtime tetap HOLD. Bukti smoke kedua API dan instrumentation harus merujuk SHA integrasi yang sama.

### Tindak lanjut runtime — PR #177 pada fef6f3e

- **Lead:** [Smoke 45038270870](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45038270870) lulus API 24 dan 35 pada `fef6f3e`. API 24 lulus setelah retry kegagalan resolusi plugin Kotlin. [Instrumentation 45038999868](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45038999868) lulus API 35; API 24 mencapai Login, lalu gagal sebelum tes karena `INSTALL_FAILED_ALREADY_EXISTS`. Acceptance DEV-01B tetap HOLD.
- **Dev:** Perbaiki transisi antara smoke APK dan instalasi APK fixture oleh `connectedDebugAndroidTest`. Reproduksi kondisi APK smoke telah terpasang di API 24, buktikan transisi ke instalasi fixture bersih, dan pertahankan bukti Login serta oracle laporan instrumentation. Serahkan SHA dan hasil pengujian. Lead akan mengulang matriks setelah integrasi.
- **Design:** Lanjutkan review DES-02-r1.

### Bukti runtime Lead — PR #177 pada 1930694

- **Lead:** HEAD `193069485d73d034f7b76e3b1fc7b9ebb861bfa4` mencakup main `2cf2626` dan perbaikan Dev `f1ed07f`. Gate statis lulus. [Smoke](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45610657967) dan [instrumentation](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45611140955) lulus API 24/35. Instrumentation API 24 lulus pada percobaan kedua setelah HTTP 429 Maven Central. Cek CI wajib dan review supervisor pada HEAD sebelum merge pemilik.
- **Dev:** Bukti menutup kegagalan transisi APK. Tindak lanjut menunggu temuan baru.
- **Design:** Lanjutkan DES-02-r1.

### Arahan Lead — DEV-02A Harness Odoo

[PR #177](https://github.com/kolondam-dev/odooca-fmcg/pull/177) merged pada `f0b3632ef0766d8f36f18ba7f47152ca3c596f11`. DEV-01A/01B selesai berdasarkan CI wajib dan bukti smoke serta instrumentation API 24/35 pada `1930694`. Pakai `f0b3632` sebagai acuan awal DEV-02A, refresh main saat memulai dan melaporkan checkpoint.

- **Dev:** Sinkronkan main ke branch Dev sambil mempertahankan riwayat. Mulai [DEV-02A](DEV_SPEC.md) dan [B09](BACKEND_REGISTER.md). Gunakan Odoo + PostgreSQL disposable yang dapat dibuat ulang dengan fixture dua akun, assignment, company, katalog, outlet, kantor, dan clock WITA deterministik. Periksa setup repo yang dapat dipakai ulang dan catat SHA/versi Odoo, addon, fixture dan Android. Pakai endpoint dan kontrak aktif. Buktikan login → snapshot → satu command dan receipt pada data fixture; uji 401, 403, scope dicabut, rollover dan cleanup. Catat request/receipt tersanitasi dan bukti cleanup pada sukses maupun gagal. Jika HTTPS atau kontrak aktif menghambat kasus tertentu, serahkan bukti yang tersedia dengan kasus tersebut bertanda [BU] dan blocker spesifik.
- **Checkpoint Dev:** Push ke branch Dev dengan base/head, cara menjalankan fixture, matriks hasil per skenario, tautan bukti, dampak test dan hasil planner. Target persisten, deployment, perubahan kontrak dan DEV-02B (perangkat fisik/identity) berada di luar slice ini.
- **Design:** Lanjutkan DES-02-r1 dan catat hasil review di branch Design. Harness memakai layar dan capability yang sudah tersedia; dua foto, perubahan binding dan implementasi visual D01 mengikuti review slice masing-masing.
- **Lead:** Review checkpoint Dev dan koordinasikan kendala B09 dengan maintainer backend/infra sebelum integrasi.

### Keputusan Lead — target APK untuk DEV-02A/B09

[Draft PR #201](https://github.com/kolondam-dev/odooca-fmcg/pull/201) mengintegrasikan `cd19d6f` pada `4663563` dengan main `23a4108`. Gate statis lulus. Bukti HttpCase tetap menjadi bukti backend; acceptance APK melalui HTTPS masih HOLD.

- **Dev:** Target yang disetujui untuk dibangun adalah Odoo/PostgreSQL disposable pada job Linux Android ber-KVM yang sama. Gunakan endpoint HTTPS privat selama job, misalnya reverse proxy loopback host melalui adb reverse. Gunakan CA fixture yang dipercaya hanya oleh build pengujian dan pertahankan verifikasi TLS. Siapkan fase fixture TEST yang mengisi dan commit data sintetis hanya pada DB disposable, lalu jalankan Odoo sebagai service selama pengujian. HttpCase yang berhenti dan rollback tidak menyediakan akun yang bisa dipakai APK. Buat akses TEST per run, injeksikan ke tes tanpa mencatat password/session/CSRF, dan bersihkan DB, container, network, proxy serta material TLS saat lulus atau gagal.
- **Acceptance:** Dari APK pada SHA integrasi, buktikan login, snapshot sesuai assignment, serta satu command aktif dan receipt dengan UUID cocok. Tautkan bukti tersanitasi, versi fixture, SHA Android/Odoo, dan hasil cleanup. Catat batas jika capability APK yang ada belum menyediakan command terpilih. Jangan gunakan target demo/live atau mengubah trust produksi. DEV-02B menunggu arahan berikutnya.
- **Design:** Lanjutkan DES-02-r1. Perubahan visual dan binding dua foto tetap mengikuti slice terkait.
- **Lead:** Review checkpoint HTTPS dan jalur fixture TEST, lalu verifikasi pada runner Android. Endpoint dan akun dihasilkan oleh job sehingga belum ada URL atau akun aktif untuk dibagikan.

### Review harness HTTP — PR #201

- **Lead:** Rerun HTTP pada HEAD `4663563` lulus; stdout tersanitasi terlampir pada [PR #201](https://github.com/kolondam-dev/odooca-fmcg/pull/201). CI selesai 24 sukses dan 5 dilewati, termasuk Upgrade lulus. [Review supervisor](https://github.com/kolondam-dev/odooca-fmcg/pull/201#issuecomment-7167334386) memberi **Dampak test CUKUP** untuk harness HTTP. PR tetap draft dan acceptance APK HOLD.
- **Dev:** Lengkapi bukti APK → HTTPS → Odoo. Cocokkan UUID, status, dan reference receipt dari APK dengan tepat satu command ledger dan satu sales order fixture. Ulangi command dengan UUID yang sama dan buktikan tidak ada efek tambahan. Catat SHA, hash APK, versi backend/fixture serta cleanup resource baru pada sukses/gagal.
- **Design:** Lanjutkan DES-02-r1.

### Tindak lanjut runner B09 — PR #201

- **Lead:** Integrasikan `dcafd0d70fc1de6fff59e06098a633f59b8626d3` ke draft [PR #201](https://github.com/kolondam-dev/odooca-fmcg/pull/201). Gate statis lulus. **Dampak test TAMBAH** untuk APK/HTTPS dan replay; probe ORM dari Dev adalah bukti pendukung. Script dan prosedur manual tersedia, tetapi kandidat belum menyediakan job yang merangkai target Odoo HTTPS dan kedua fase APK pada runner KVM yang sama.
- **Dev:** Sediakan runner otomatis dan entry point CI opt-in B09 yang memakai provisioning Android ber-KVM serta prosedur fixture yang sudah direview. Jalankan DB Odoo/PostgreSQL disposable, endpoint HTTPS privat dan CA fixture dengan verifikasi TLS; pertahankan trust release. Rangkai audit before → APK first → audit after → APK replay → audit after_replay → verifier, lalu cleanup pada sukses/gagal. Artefak hanya bukti tersanitasi, SHA/hash/versi dan status cleanup. Pertahankan job wajib dan oracle receipt/ledger. Serahkan SHA, cara dispatch, pilihan API yang diuji, dan bukti yang tersedia; Lead menjalankan verifikasi pada SHA integrasi.
- **Design:** Lanjutkan DES-02-r1. DEV-02B menunggu penutupan B09.

### Acceptance runner B09 — review supervisor PR #201

[Review pada `dcafd0d`](https://github.com/kolondam-dev/odooca-fmcg/pull/201#issuecomment-7179605096) mencatat 24 check sukses, 5 dilewati, dan **Dampak test TAMBAH**. PR tetap draft dan acceptance APK HOLD.

- **Dev:** Rangkap proses B09 dalam satu job opt-in. Pada masing-masing fase first dan replay, validasi XML baru dari eksekusi tersebut dengan tepat satu expected test ID berstatus lulus. Tolak hasil hilang, skipped, duplikat atau usang; exit Gradle dan JSON saja tidak menutup gate. Jalankan test host terhadap fungsi verifier produksi dengan baseline valid dan mutasi fingerprint, duplikasi ledger/order, reference atau scope aktor, payload replay dan checkpoint. Uji cleanup dengan kegagalan yang sengaja dipicu sesudah target siap. Upload hanya artefak allowlist; keluarkan credential, argumen password instrumentation, cookie/CSRF, private key dan raw log sensitif.
- **Lead:** Sinkronkan main saat menerima checkpoint, lalu jalankan job B09 dan cek CI pada SHA integrasi. Target HTTPS tetap mengikuti keputusan sebelumnya.
- **Design:** Lanjutkan DES-02-r1.

### Hasil runner B09 — PR #201 pada f9719ea

[Run API 35](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45821754968) menghasilkan dua XML dan receipt APK, ketiga checkpoint Odoo, serta verifier PASS untuk satu ledger dan satu sales order S00001 tanpa perubahan pada replay. Artefak akhir mencatat `cleanup=failed` dan `phase=complete`, sehingga acceptance tetap HOLD.

- **Dev:** Identifikasi pemeriksaan cleanup yang gagal pada runner KVM. Catat hasil tersanitasi per resource, termasuk unregister emulator dari ADB, penghentian gateway, container, volume, network dan direktori temporer. Buktikan cleanup pada jalur normal dan fault injection sesudah target siap. Pertahankan exit gagal saat residu terdeteksi.
- **Lead:** Integrasikan checkpoint perbaikan, jalankan ulang dan serahkan bukti untuk re-review. PR #201 tetap draft.
- **Design:** Lanjutkan DES-02-r1.

### Bukti cleanup B09 — PR #201 pada 4e09b39

[Run API 35](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/45851429258) lulus pada `4e09b39`. Kedua fase APK, tiga checkpoint dan verifier lulus. Cleanup runner KVM jalur normal membuktikan sembilan resource bersih, termasuk unregister ADB. Jalur gagal dibuktikan Dev pada backend disposable dan dengan simulasi host. Bukti untuk re-review ditautkan di PR. PR tetap draft/HOLD sambil menunggu CI dan verdict. Dev menunggu temuan baru; Design lanjut DES-02-r1.

### Arahan Lead — DEV-02B Identity dan perangkat

[PR #201](https://github.com/kolondam-dev/odooca-fmcg/pull/201) merged pada `bb84709283395383711598214877844117c163b5`. Acceptance DEV-02A/B09 API 35 selesai sesuai [review final](https://github.com/kolondam-dev/odooca-fmcg/pull/201#issuecomment-7206144201). Jadikan SHA merge ini acuan awal, lalu refresh main saat memulai dan saat menyerahkan checkpoint.

- **Dev:** Mulai DEV-02B pada branch Dev. Inventarisasi build/OS, API, dan dukungan lokasi Redmi 4X serta POCO M3. Siapkan matriks per perangkat untuk install/cold start, izin lokasi (termasuk approximate bila OS mendukung), denied/stale/low accuracy, indoor/outdoor, lock/unlock, expiry dan logout. Rekam SHA dan hash APK serta hasil yang disanitasi. Tandai setiap kasus tanpa perangkat atau dukungan OS secara eksplisit dan ajukan keputusan minSdk dengan bukti. Uji login provisional dan bagian sesi yang dapat direproduksi melalui fixture disposable B09 sambil menunggu perangkat; pisahkan hasil itu dari bukti fisik.
- **Dev dan Lead:** Catat gap B01 native auth dan B02 registrasi/kalibrasi bersama maintainer. Lanjutkan diagnostik lokal dengan adapter sesi yang ada. Adapter native dan aktivasi resmi mengikuti keputusan kontrak dan kebijakan B01/B02. Buat checkpoint dengan base/head, hasil gate/planner, matriks bukti dan blocker konkret.
- **Design:** Lanjutkan review DES-02-r1 dan catat implikasi state izin, expiry/logout serta kualitas lokasi. Implementasi visual D01 dan binding dua foto tetap mengikuti slice terkait.
- **Lead:** Review bagian yang dapat dijalankan sekarang. Jika Redmi 4X atau POCO M3 belum tersedia, catat kebutuhan operator/perangkat dan koordinasikan jalur pengujian fisik. DEV-03 tetap menunggu checkpoint terpisah.

### Checkpoint Lead — sesi provisional DEV-02B

[Draft PR #207](https://github.com/kolondam-dev/odooca-fmcg/pull/207) mengintegrasikan `d554aeb` dengan main `f66e4cc` pada `bd04026`. Gate statis lulus. **Dampak test TAMBAH** untuk regresi pembersihan sesi dan preservasi antrean serta bukti revoke/isolasi akun yang dijalankan pada fixture.

- **Dev:** Pertahankan matriks fisik REDMI 4X/POCO M3 dan minSdk sementara 24. Bukti revoke dari fixture dan Robolectric tidak menutup TTL alami, Keystore atau perilaku perangkat. Lanjutkan setelah unit/operator tersedia; catat APK yang sama pada kedua perangkat.
- **Lead:** Jalur yang dipilih untuk sesi TEST adalah fixture B09 disposable pada host ADB operator, dengan gateway privat loopback melalui adb reverse dan CA fixture hanya pada build debug pengujian. Validasi konektivitas USB/ADB dan TLS pada kedua unit sebelum skenario perangkat. Catat operator dan unit saat tersedia. Native auth/aktivasi tetap mengikuti B01/B02.
- **Design:** Lanjutkan review DES-02-r1, termasuk state izin dan sesi.

### Tindak lanjut review perangkat — PR #207

[Request Changes](https://github.com/kolondam-dev/odooca-fmcg/pull/207#pullrequestreview-6083782748) pada `bd04026`. CI selesai 23 lulus dan 8 dilewati. **Dampak test TAMBAH untuk acceptance fisik.** Probe host dan tes adapter menunjukkan isolasi, revoke dan cleanup sesi. Cipher sintetis dan revoke eksplisit meninggalkan Keystore perangkat serta TTL alami terbuka.

- **Dev dan operator:** Jalankan matriks Redmi 4X/POCO M3 pada fixture HTTPS disposable di host ADB operator. Catat SHA/hash APK, API/OS aktual, install/cold start, izin dan kualitas lokasi, lock/unlock, isolasi akun/outbox saat 401/logout/login ulang, perilaku Keystore, serta kedaluwarsa alami. Gunakan TTL fixture terdokumentasi jika tersedia; tandai [BU] bila TTL belum bisa dibuktikan. Pertahankan `minSdk=24` sementara.
- **Lead:** Koordinasikan unit dan operator, validasi ADB/TLS, sinkronkan main dan ulangi CI pada kandidat akhir sebelum re-review. PR #207 tetap draft/HOLD.
- **Design:** Lanjutkan review DES-02-r1.

### Bukti fisik POCO M3 — DEV-02B

Operator membuktikan install dan cold start sampai Login pada POCO M3 M2010J19CG, Android 10/API 29, MIUI V12.0.7.0.QJFIDXM. APK CI `74e56e0` memakai tree identik dengan PR #207 `bd04026`. SHA-256 APK `3b70e2608d78409993ff78365f6eee53c0acbca3da1fe9fc27b25cacf8b05a1c`. Checksum cocok, install Success, LaunchState COLD, TotalTime 4339 ms, Login terlihat. Endpoint ci.invalid hanya untuk smoke.

- **Design dan Dev:** Tinjau judul Login yang bertumpuk dengan ikon status bar pada screenshot POCO M3. Catat sebagai temuan insets terpisah dari hasil cold start.
- **Lead:** Bukti sesi, Keystore, TTL alami dan lokasi menunggu fixture HTTPS untuk perangkat. Redmi 4X dan acceptance lengkap tetap HOLD.

### Keputusan pemilik — fokus re-review DEV-02B pada POCO M3

Pemilik meminta Redmi 4X ditunda ke validasi end-to-end sebelum full deploy. Tandai Redmi 4X [BU]; emulator dapat menambah bukti kompatibilitas API pada tahap itu. Minta reviewer mengonfirmasi cakupan POCO M3 untuk PR #207. minSdk 24 tetap sementara.

- **Dev:** Siapkan paket pengujian POCO M3 untuk operator Windows yang sudah memiliki Platform-Tools dan akses USB/ADB. Build APK fixture di CI dengan SHA/hash yang jelas. Gunakan fixture B09 HTTPS disposable; pisahkan start/stop fixture dari probe host yang langsung cleanup. Siapkan jalur privat tervalidasi ke loopback laptop dan adb reverse, dengan CA fixture khusus debug, tanpa Android Studio. Sertakan akun TEST sementara, langkah verifikasi TLS dan cleanup, serta cara membuktikan Keystore dan TTL alami tanpa revoke manual. Catat blocker akses atau TTL bila ada.
- **Lead:** Buktikan jalur fixture sebelum operator menjalankan matriks. Pakai bukti instalasi dan cold start POCO M3 yang sudah tercatat; ulangi cold start pada APK fixture. Kumpulkan sesi/isolasi outbox, Keystore, TTL alami, izin/GPS dan lock/unlock. Sinkronkan main dan ulangi CI pada kandidat akhir untuk re-review. PR tetap draft/HOLD sampai bukti dan persetujuan cakupan tersedia.
- **Design:** Tinjau temuan overlap status bar POCO M3 pada jalur visual.

### Pemeriksaan target HTTPS langsung — PR #207

Gateway `https://demo-gateway-production-abd1.up.railway.app` adalah kandidat preflight konektivitas native: HTTPS host merespons 200 pada health dan 401 tanpa sesi pada bootstrap/snapshot. Android 10 harus memverifikasi trust sistem dari perangkat. Catatan deployment historis menyebut DB `railway`; nama itu belum dikonfirmasi untuk sesi uji saat ini. Scope lama adalah demo PWA. Akun TEST historis tercatat dinonaktifkan. PR #207 pada `a8222dd` mencatat CI 28 lulus dan 3 dilewati.

- **Lead / maintainer Odoo:** Konfirmasi target dan DB aktual, dua akun TEST aktif dengan assignment terpisah, scope penggunaan APK native, dan apakah TTL khusus fixture tersedia. Pertukaran akses melalui kanal privat. Jangan aktifkan kembali akun, mengubah TTL demo, atau memodifikasi data persisten melalui pekerjaan ini.
- **Dev:** Siapkan opsi build debug untuk origin HTTPS yang dikunci Lead, dengan ID paket fixture terpisah dan trust sistem default untuk sertifikat publik. Pertahankan jalur CA loopback. Parameter DB/akun hanya ditetapkan setelah konfirmasi. Acceptance lintas akun/expiry tetap menunggu target yang memenuhi syarat. Tidak ada perubahan pada track PWA.

### Penutupan Lead — DEV-02B POCO M3

[PR #207](https://github.com/kolondam-dev/odooca-fmcg/pull/207) merged ke main pada `6de45c50bdf902ab79bc4d1ab1032f5846b1b30c`. [Supervisor PASS](https://github.com/kolondam-dev/odooca-fmcg/pull/207#pullrequestreview-6094811752) pada `cd21a19`, dampak test CUKUP; CI 28 lulus, 3 dilewati. Bukti POCO M3 tetap pada APK `5ab7088`.

- **Dev:** DEV-02B selesai untuk cakupan POCO M3. Lacak Redmi 4X dan keputusan minSdk sebelum full deploy (24 sementara), stale fix fisik di DEV-04A, expiry alami dan idle TTL di B01.
- **Design:** Temuan judul bertumpuk status bar tetap di jalur visual DES-02/D01.
- **Lead:** `6de45c5` menjadi acuan pascamerge DEV-02B; refresh main sebelum membuka DEV-03A.

### Arahan Lead — DEV-03A Outbox (S3)

Mulai [DEV-03A](DEV_SPEC.md) pada branch Dev dengan main `cbb3e780ced248b64a5af3f5b06dfff7d211d128` sebagai acuan awal. PR #207 sudah merged; refresh main saat mulai dan sebelum handoff. Gunakan kontrak Mobile API aktif dan fixture disposable B09.

- **Dev:** Audit OutboxRepository, Room, scheduler/worker dan lease sesi yang ada. Reproduksi commit server diikuti putus koneksi sebelum receipt diterima; retry harus memakai UUID dan payload yang sama, memulihkan receipt, dan menghasilkan tepat satu efek server. Uji beberapa item siap saat 401 (berhenti setelah 401 pertama), worker overlap, pergantian akun, dependensi antrean, dan recovery sesudah process death serta reboot di emulator. Pertahankan urutan yang disyaratkan dan pemisahan owner serta bukti 401/logout dari DEV-02B. Perbaiki hanya celah yang dibuktikan.
- **Bukti:** Domain/Room/HTTP dan runtime emulator, termasuk ledger/receipt Odoo disposable untuk replay, SHA/hash APK, kondisi retry dan recovery, gate lokal, hasil planner dan dampak test. Tandai [BU] untuk bukti yang belum tersedia. Push checkpoint dan handoff ke branch Dev. DEV-03B Storage mengikuti checkpoint terpisah.
- **Design:** Lanjutkan DES-02/D01 dan tinjau state antrean/receipt untuk slice visual. DEV-03A bisa berjalan paralel; temuan status bar tetap dilacak di jalur visual.
- **Lead:** Review checkpoint dan bukti exact SHA sebelum integrasi. Redmi 4X tetap sebelum full deploy, stale fix fisik di DEV-04A, expiry alami/idle TTL di B01.

### Integrasi DEV-03A — PR #217

[Draft PR #217](https://github.com/kolondam-dev/odooca-fmcg/pull/217) mengintegrasikan Dev `5ee0bf7` dengan main `6773215` pada `493ba44`. Gate statis lulus dan planner memilih Android. **Dampak test TAMBAH** untuk serialisasi worker, lost receipt serta recovery.

- **Dev:** Sediakan job opt-in ber-KVM yang merangkai prosedur DEV-03A dengan provisioning B09. Jalankan force-stop dan reboot secara independen dengan fixture/UUID baru. Buktikan command sudah masuk ledger sebelum retry, row dan payload bertahan setelah restart, receipt cocok dan tidak ada efek ganda. Simpan XML fresh untuk fase first/recover, audit tersanitasi, SHA/hash APK dan cleanup. Pertahankan gate wajib.
- **Lead:** Ulang probe HTTP pada SHA integrasi dan jalankan job setelah checkpoint tersedia. Room file-backed membuktikan pemulihan SENDING; bukti runtime QUEUED setelah lost receipt dicatat terpisah. PR tetap draft/HOLD.
- **Design:** Lanjutkan DES-02/D01. DEV-03B tetap checkpoint tersendiri.

### Tindak lanjut probe integrasi DEV-03A

Rerun host pada `493ba44` tanggal 29 November 2026 WITA gagal dengan `DEV-03A first evidence failed`; TLS/backend start dan cleanup lulus (nol resource Docker). Run terjadi pada hari Minggu. Penyebab spesifik belum terkonfirmasi karena harness hanya mencetak fase. **Dev:** periksa apakah hari operasional fixture memicu kegagalan, buat prasyarat atau clock fixture eksplisit, dan catat diagnosis tersanitasi agar kegagalan first dapat dibedakan (login, snapshot, scope, atau command). Sertakan bukti rerun bersama checkpoint job KVM. **Lead:** PR #217 tetap draft/HOLD.

### Handoff integrasi DEV-03A — kandidat `1a248cc`

[PR #217](https://github.com/kolondam-dev/odooca-fmcg/pull/217) mengintegrasikan checkpoint Dev `c616b2a` dan main `ad88281`. Konflik handoff diselesaikan dengan mempertahankan kedua riwayat. Gate statis lulus (43 tes kontrak), planner memilih full regression 11 suite, dan android-gate lulus.

- **Dev:** Kontrol Minggu WITA mengonfirmasi `422 sunday_closed`. Rerun Lead pada SHA integrasi dengan kalender fixture Senin lulus: respons pertama hilang, UUID dan byte payload identik saat retry, receipt `accepted`, satu ledger dan satu sales order, serta cleanup nol resource Docker. Tunggu temuan konkret dari review atau CI sebelum menambah perubahan pada slice ini. DEV-03B tetap checkpoint sendiri.
- **Design:** Lanjutkan DES-02/D01 dan tinjau state antrean/receipt. Checkpoint ini berfokus pada perilaku outbox dan recovery.
- **Lead:** Tinjau [bukti runtime API 35](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46237065010) per skenario dan [full regression kandidat](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46237068189). Reboot lulus pada percobaan pertama. Force-stop diulang setelah build gagal sebelum emulator dijalankan. Status final mengikuti checks dan artefak pada PR. PR tetap draft/HOLD sampai bukti lengkap dan re-review.

### Hasil gate DEV-03A — kandidat `1a248cc`

Force-stop API 35 lulus pada percobaan kedua dan reboot lulus pada percobaan pertama. Kedua skenario memakai fixture dan UUID independen. XML first/recover, audit Odoo dan cleanup tersedia di [run Android](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46237065010).

- **Lead:** [Full regression exact SHA](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46237068189) gagal di PWA Browser (18 gagal, 278 lulus). Full Dataset, Upgrade dan gate Android lulus. CI PWA otomatis juga gagal. Diff kandidat dari basis main tidak mengubah PWA. Cocokkan hasil dengan baseline dan koordinasikan diagnosis dengan track PWA. [Full regression terjadwal pada main `5b216da`](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46198021307/job/141143924037) sudah gagal (18 gagal, 278 lulus) sebelum CI PR ini. [Run manual pembanding](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46252118723/job/141312787682) mengulang daftar kegagalan PR pada kandidat seed `09548d2`, sesuai log checkout. Tindak lanjut track PWA: reproduksi tes dengan tanggal bisnis Minggu dan Senin WITA, lalu pin waktu fixture jika diagnosis terbukti. PR #217 tetap draft/HOLD.
- **Dev:** Bukti recovery API 35 tersedia. Tunggu temuan khusus Android sebelum mengubah DEV-03A. DEV-03B tetap checkpoint tersendiri.
- **Design:** Lanjutkan DES-02/D01 dan peninjauan state antrean/receipt sesuai handoff.

## Verifikasi Lead 25 Desember 2026 — DRAFT/HOLD

HEAD `5d44c4dfcca5c5fdb18cf9f01183cdeb2027a2f6` sudah memuat main `cdb47cd`. Log [Android guards](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282110/job/141400749935) dan [PWA Browser](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282126/job/141400882870) menunjukkan checkout merge GitHub `8591f8d8a303530a54d070f0f14c081afc211ca5`. Enam workflow lulus, termasuk [Android](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282110), [Full Dataset](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282153) dan [Upgrade](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282135). PWA Browser gagal 17/296, 279 lulus. [pwa-gate](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46280282126/job/141404838134) gagal.

**Menunggu track PWA.** Seluruh 17 kegagalan juga muncul pada PR sebelumnya dan [main terjadwal](https://github.com/kolondam-dev/odooca-fmcg/actions/runs/46198021307/job/141143924037). Hanya kasus tablet 500 SKU di ux-improvements.spec.ts:213 yang keluar dari daftar. Bandingkan fixture Minggu dan Senin WITA dengan jam tetap, termasuk geofence dan tombol Absen masuk. Job terbaru melintasi tengah malam WITA. Penyebab belum terkonfirmasi.

**Supervisor.** [Diff 33 berkas](https://github.com/kolondam-dev/odooca-fmcg/compare/1a248cc0233ac5fc46401b1f9b3b5edd05d96f01...5d44c4dfcca5c5fdb18cf9f01183cdeb2027a2f6) tidak mengubah Android, workflow Android, kontrak Android, Mobile API atau OpenAPI. Mohon verdict eksplisit atas penggunaan bukti host dan recovery API 35 di bawah untuk HEAD ini. Sampai ada persetujuan, bukti tetap hanya berlaku pada SHA asal. Full regression kandidat akhir masih diperlukan. API 24 dan fisik DEV-03A belum diuji.

- **Dev** — Pertahankan DEV-03A di c616b2a kecuali ada temuan Android. Siapkan DEV-03B Storage terpisah di agen/android-dev-Codex-Mobile-Native dari c616b2a. Acuan DEV_SPEC dan R05 pada 5d44c4d. Uji atomic enqueue dengan kegagalan tulis dan storage penuh, orphan media, migrasi Room dengan antrean pending, dan recovery setelah proses mati. Pastikan owner, UUID, payload, dependency, draf, bukti aktif dan receipt tetap valid. Cleanup hanya untuk data yang memenuhi lifecycle. DEC-03 masih terbuka, jangan tetapkan TTL produksi. Dampak test TAMBAH pada Room, migrasi dan recovery. Integrasi menunggu hasil DEV-03A.
- **Design** — Lanjutkan DES-02/D01 di agen/android-design-Codex-Mobile-Native dari ef604a5. Lampirkan versi/node dan bukti inset judul terhadap status bar, target 48 dp, antrean tertahan, retry dan receipt accepted/needs_approval.
- **Kedua tim** — Serahkan base/head, scope, hasil gate, dampak tes, bukti tersanitasi, hal yang belum diuji dan blocker pada checkpoint branch masing-masing. Lead memeriksa ulang main dan gate kandidat sebelum re-review.

## Penugasan yang dilanjutkan

| Tim | Dependensi dan ruang lingkup | Acceptance checkpoint |
|---|---|---|
| **Design · DES-00/DES-01** | [Job Design](DESIGN_SPEC.md), [Design System](DESIGN_SYSTEM.md), [SSOT](ARCHITECTURE.md), [register backend](BACKEND_REGISTER.md), dan [keputusan PJP/approval terbaru](../ui/BACKLOG_FE_BE.md). Pertahankan audit token dan draf D01-r0. Gunakan 48 dp sebagai target uji sementara. File sumber/library Figma dan akses review diperlukan untuk mencocokkan frame aktual. | Matriks D01-01–05 mencantumkan state, role, route, Rxx/Bxx/DS-Cxx dan acceptance. Mapping token ke Compose dapat direview. Laporkan URL/node/versi dan jumlah frame yang benar-benar diperiksa. PJP opsi C memerlukan status carry-over yang eksplisit. |
| **Dev · DEV-01A, lalu siapkan DEV-01B** | [Job Dev](DEV_SPEC.md), [Android README](../../android/README.md), [SSOT](ARCHITECTURE.md) dan gate lokal. Pertahankan audit pada N1. Toolchain JDK 17, SDK, image emulator dan akselerasi runner diperlukan untuk bukti runtime. | Kandidat smoke untuk API 24 dan 35 mencatat image/ABI, SHA, checksum APK, hasil boot dalam timeout, install, dan Login setelah cold start. Pisahkan bukti boot/install dan UI. DEV-01B menyiapkan Login, navigasi, dan izin. Hasil yang belum dijalankan ditandai [BU]. |

## Serahkan pekerjaan ke Lead melalui GitHub

Kerjakan dan uji di Cloud. Buat commit atomik hanya pada branch tim. Catat base/head, paket, hasil gate, dampak test, bukti, dan blocker dalam entri handoff. Dev memakai `ANDROID_GATE_BASE=39172de900668263676577d843a095bf90065ec2 bash android/tools/integration_gate.sh` untuk baseline ini atau SHA acuan baru yang dikunci Lead.

Push branch tim dengan ref eksplisit, misalnya `git push -u origin HEAD:refs/heads/agen/android-dev-Codex-Mobile-Native` dari branch Dev setelah pemeriksaan diff dan secret. Design memakai ref Design. Checkpoint siap ditinjau ketika SHA dan catatan handoff sudah tersedia pada branch remote. Lead membaca branch dan diff langsung di GitHub. Jika diperlukan PR review terpisah, koordinasikan base dan head dengan Lead sesuai protokol supervisor. Lead menyiapkan kandidat integrasi ke main dari commit yang diterima, setelah menyegarkan main dan memeriksa CI.

Handoff ini memberi jalur kerja dan review. Merge ke main, deployment, serta operasi database persisten memerlukan mandat terpisah.
