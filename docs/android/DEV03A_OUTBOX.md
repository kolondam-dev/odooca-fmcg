# DEV-03A · Outbox dan pemulihan receipt

Acuan awal `cbb3e78`, main yang diambil `5b216da`, arahan `4646eec`. Scope ini memakai kontrak command yang sudah aktif. Migrasi dan kebijakan storage mengikuti DEV-03B.

## Cakupan dan bukti

| Pemeriksaan | Oracle |
| --- | --- |
| Odoo sudah commit, respons hilang | Gateway B09 memutus respons setelah menerima body upstream. Probe membuktikan klien gagal menerima receipt pertama. Audit pasca-putus harus sudah menemukan satu ledger dan satu order. |
| Retry | Request memakai byte payload dan UUID yang sama. Receipt replay harus cocok dengan ledger. Audit setelah replay harus identik dengan hasil pasca-putus. |
| 401 pertama dan pergantian akun | Tes HTTP/Room mengikat request ke owner/lease, menghentikan batch pada 401 pertama dan memulihkan item dengan UUID yang sama hanya setelah autentikasi owner asal. |
| Worker overlap | Tes menahan respons saat row `SENDING`, lalu memanggil flush kedua pada repositori singleton yang dipakai worker. Row tetap `SENDING` sampai pengiriman aktif selesai. Jumlah request dan attempt tetap satu. |
| Dependensi | Item dependen dengan waktu enqueue lebih awal menunggu receipt induk, termasuk selama retry/backoff. |
| Recovery Room | Tes membatalkan coroutine setelah commit pada server HTTP sintetis. Row tertinggal sebagai `SENDING` di database file. Setelah database dan repository dibuka ulang, retry memakai payload yang sama dan memulihkan receipt. |
| APK setelah force-stop dan reboot emulator | [BU] Instrumentation tersedia. Cloud tidak menyediakan KVM. |

### Host HTTPS ke Odoo disposable

Dari checkout yang sudah di-commit, gunakan image Odoo repo yang tersedia dan PostgreSQL 16.

```bash
bash android/tools/verify_dev03a_replay.sh
```

Laporan hanya memuat identitas commit, versi image/backend dan fixture, UUID sintetis, hash payload, status/reference receipt, jumlah ledger/order, serta cleanup. Receipt pertama yang hilang ditautkan melalui ledger Odoo. Probe ini dijalankan dari shell host. Untuk memastikan environment pengujian dapat diulang, kalender bisnis dalam salinan addon container fixture menggunakan Senin `2026-11-16`. Jalankan dengan `DEV03A_FIXTURE_DATE=` untuk kontrol yang memakai jam WITA aktual. Tanggal dan tahap terakhir yang lulus dicetak tanpa data login.

### Emulator ber-KVM · Dispatch Lead

Workflow Android yang memuat kandidat mengikuti ref integrasi. Nilai `ref` harus berupa SHA lengkap yang sama dengan SHA workflow.

```bash
gh workflow run android.yml --ref "$REF_INTEGRASI" \
  -f ref="$SHA_INTEGRASI" -f b09=true -f b09_api=35-recovery
```

`35-recovery` menjadwalkan dua job mandiri di runner Ubuntu dengan KVM, tanpa membatalkan satu job jika job lain gagal. Masing-masing memiliki AVD, CA, database, UUID dan pasangan APK baru. Pilihan `24-recovery` menjalankan pasangan skenario yang sama pada API 24 bila diperlukan. Nilai `35` dan `24` tetap menjalankan B09 receipt biasa. Required `android-gate` tetap terpisah.

1. Job memvalidasi SHA, boot, API/ABI dan revisi image, memasang APK, lalu mengambil audit `before`. Instrumentation `first` harus lulus tepat sekali dan menghasilkan XML untuk UUID job. APK menyimpan row `QUEUED`, attempt 1, tanpa receipt.
2. Audit `after` dan log fault gateway harus membuktikan satu ledger, satu draft sales order, dan satu POST yang responsnya diputus. Verifikasi ini selesai sebelum restart maupun retry.
3. Job force-stop memanggil `am force-stop` dan memastikan PID aplikasi kosong. Job reboot menunggu boot count bertambah dan boot lengkap, kemudian memasang ulang `adb reverse`. Kedua job mempertahankan data aplikasi sepanjang pengujian.
4. Instrumentation `recover` harus menghasilkan XML baru dan satu receipt resmi. Gateway harus menerima dua POST dengan SHA-256 wire yang identik, keduanya cocok dengan hash APK. Audit `after_replay` harus identik dengan `after`. Cleanup menjadi syarat lulus kedua job.
5. Arsipkan `run.tsv`, checksum APK, dua XML, laporan bukti APK, tiga audit Odoo, verdict verifikasi dan cleanup. Workflow mengunggah file yang diizinkan saja. Runner menyimpan password, kunci privat fixture, serta keluaran mentah dalam direktori sementara yang dibersihkan.

Tes Room file-backed membuktikan recovery row `SENDING` setelah coroutine dibatalkan. Job ini menguji row `QUEUED` setelah APK mendeteksi respons yang putus, lalu force-stop atau reboot.

Satu proses aplikasi memiliki satu repositori outbox yang dipakai WorkManager. WorkManager menjadwalkan unique work per owner. Mutex repositori melindungi pembacaan rencana, recovery, dan pengiriman pada pemanggilan yang bertumpuk. Lease sesi tetap menjaga owner dan generation. Status resmi berasal dari receipt Odoo yang cocok dengan UUID.

## Hasil Cloud

Sumber `653c312`, fixture `b09-dev03a-loss-v1`. Odoo `19.0.20261112`, PostgreSQL `16.16`, `id_mobile_api` `19.0.1.5.0`, `id_base` `19.0.1.3.5` dan `id_approval` `19.0.1.0.0`.

| Pemeriksaan | Hasil teramati |
| --- | --- |
| Lost receipt | Respons pertama terpotong dan klien belum mendapat receipt. Audit setelah putus menemukan ledger dan sales order. |
| Retry | UUID `17222333-6caf-49ef-93d2-dd95f785ab56`, SHA-256 payload `18bc68c49bb33bfdb3ed7e5f9a2be4dbf64858550778077de594665e466106b5`. Receipt `accepted`, referensi `S00001`, tepat satu ledger dan satu order. Checkpoint tidak berubah setelah replay. |
| Cleanup | Gateway ditutup. Tersisa nol container, volume dan network fixture. |
| Reproduksi overlap | Sebelum perbaikan, tes mengamati row SENDING yang diambil kembali ketika receipt pertama masih ditahan. Setelah perbaikan, tes lulus dengan satu request dan satu attempt. |
| Gate | 41 tes kontrak CI, 72 tes domain, 9 tes data/Robolectric, lint, build debug dan validasi OpenAPI lulus. Planner memilih suite Android. |

Build lokal memakai `https://ci.invalid`. SHA-256 APK debug `4caa29c15117237414058cff1f3a998318cd7e4dff2438cafc03eacc14c6c3b7`. SHA-256 APK instrumentation `48c91de225f64909d10e071f463bb1710e25c9d10dc248ef6d6a864109e61c78`. Bukti ini mencatat build. Hubungan APK ke B09 dan pemulihan setelah force-stop/reboot emulator menunggu runner ber-KVM.


## Tindak lanjut PR #217

Base yang dikunci Lead `6773215`, head PR `493ba44`, arahan `1ca9592`. Commit `b5d80f2` menambahkan tanggal bisnis fixture dan diagnosis host. Commit `cabfd94` menambahkan workflow opt-in dan verifier APK. Perubahan tanggal hanya diterapkan pada addon yang disalin ke container disposable. B09 receipt reguler tetap memakai tanggal bisnis aktual.

| Bukti | Status |
| --- | --- |
| Kontrol Minggu WITA, `b5d80f2` | Login, bootstrap, snapshot dan scope lulus. Pada `2026-11-29`, command mendapat HTTP `422` dengan alasan `sunday_closed`. Cleanup lulus dan resource Docker tersisa nol. |
| Kontrol Senin WITA, `b5d80f2` | Fixture `2026-11-16` berjalan pada host yang sama. Respons pertama terputus, retry memperoleh `accepted` untuk `S00001`, ledger dan order masing-masing satu, checkpoint tidak berubah, dan cleanup lulus. |
| Lost receipt host, `cabfd94` | TLS, login, bootstrap, snapshot dan scope lulus. UUID `7c169576-1ddf-4ae5-8928-049452381719` dan SHA-256 payload `39fa0e16d78fcc6766743a6a4eba1f8c93196ef9582ac4f4134839ce921dd15c` dipakai pada kedua percobaan. Receipt pertama hilang. Replay menerima `accepted` untuk `S00001`. Tepat satu ledger dan satu order pada audit sebelum dan sesudah replay. Gateway ditutup dan resource Docker tersisa nol. |
| Gate `cabfd94` terhadap `6773215` | Ruff, 16 manifest, 23 tes kontrak CI dan 20 tes kontrak Android, token, gate Gradle, lint dan validasi OpenAPI lulus. Gradle memakai ulang output task yang masih valid. Kotlin instrumentation dikompilasi ulang dan APK dibangun. |
| Planner | Full regression, 11 suite, karena workflow dan tes kontrol CI berubah. Dampak test **TAMBAH**. |
| Force-stop API 35 | [BU] Cloud berhenti pada preflight karena `/dev/kvm` tidak tersedia. Cleanup preflight lulus. |
| Reboot API 35 | [BU] Cloud berhenti pada preflight karena `/dev/kvm` tidak tersedia. Cleanup preflight lulus. |
| API 24 dan perangkat fisik | [BU] Acceptance restart checkpoint ini disiapkan untuk API 35. |

APK lokal `cabfd94` dibangun dengan target `https://ci.invalid`. SHA-256 APK debug `4caa29c15117237414058cff1f3a998318cd7e4dff2438cafc03eacc14c6c3b7`. SHA-256 APK instrumentation `79a6df5648673d891075209c5178c2fdeaf9ac3c936503af9d073b6ff93e2131`. APK fixture untuk acceptance dibangun oleh masing-masing runner dengan CA dan database miliknya.
