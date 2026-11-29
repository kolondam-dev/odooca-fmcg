# Rekonsiliasi Design System ↔ PWA ↔ Backend

Dibuat oleh `claude-design`, 2026-11-08. Sumber: mockup 62 layar + bundle DS, kode `pwa/` (cabang `agen/pwa-ui-tokens-atoms`), kontrak `pwa/src/domain/contracts.ts` (13 command), backend `addons/id_mobile_api/models/mobile_command.py` (6 command), skema snapshot di `contracts.ts`.

Aturan keputusan pemilik: **DS adalah acuan**. Kode PWA lama dan implementasi backend menyesuaikan, bukan sebaliknya. Penandaan: [F] terverifikasi di kode · [A] asumsi · [BU] belum diuji.

## 1. Ringkasan

| Area                                          | Status PWA                       | Hambatan utama                                                               | Siapa menyesuaikan     |
| --------------------------------------------- | -------------------------------- | ---------------------------------------------------------------------------- | ---------------------- |
| Token, atom, header, nav                      | Selesai                          | Warna navy mockup (#0B1F4D) ≠ PWA (#001A57)                                  | DS (ikut PWA)          |
| Login, Beranda, Absen                         | Selesai (peta/foto bergaya lama) | Label & alur absen berubah                                                   | PWA (sudah)            |
| Outlet, Check-in, Hub kunjungan               | Selesai                          | Jam/jarak/tagihan kartu belum ada datanya                                    | Backend (snapshot)     |
| Order (POS, stok, katalog, diskon, ringkasan) | **Belum**                        | Diskon baris/footer, foto SKU, stok sistem, SKU riwayat tidak ada di kontrak | Backend + kontrak      |
| Penagihan (transfer/bukti/tidak tertagih)     | **Belum**                        | Tidak ada command AR di backend                                              | Backend (command baru) |
| Hasil kirim, riwayat, koreksi SO              | **Belum**                        | `sales.order.revise` ada di kontrak PWA, tidak di backend                    | Backend                |
| Delivery (DO, POD, TTD, serah terima)         | **Belum**                        | POD ada di backend; tanda tangan & penagihan toko belum                      | PWA + backend          |
| HRIS, cuti, uang lapangan                     | **Belum**                        | `hris.*` dan `field_expense.*` tidak ada di backend                          | Backend                |
| Sinkron harian, Antrean, Riwayat              | Sebagian (Chip)                  | Langkah sync DS (5 item) ≠ satu tombol PWA                                   | PWA + backend          |

Cakupan kode: layar yang sudah mengikuti DS = Login, Beranda (3 keadaan), Absen masuk/pulang, Outlet, Check-in, Hub kunjungan (+ sheet Selesai). Sisanya (± 40 layar mockup) masih memakai tata letak lama.

## 2. Konflik dan utang, dengan rekomendasi

### K1. Warna navy

- DS/mockup: #0B1F4D untuk navbar. PWA: `--c-nav` #001A57 (kartu hari, logo), `--c-ink` #0B1F4D (teks).
- [F] PWA sudah memakai dua nilai itu dengan peran berbeda.
- **Rekomendasi:** PWA jadi acuan. Regenerasi bundle DS: navbar = `--c-nav`. Tidak ada perubahan backend.

### K2. Urutan hari kerja: Absen → Sinkron → Kunjungan

- DS: tiga langkah di Beranda; sinkron 5 item (Outlet & PJP, Produk/harga/stok, Tagihan AR, SKU riwayat, Program diskon & budget) dengan progres per item, gagal/ulang, "Lanjut offline".
- PWA: absen lalu satu tombol "Sinkronkan data harian" yang memanggil `MorningSimulation.open()` (satu paket snapshot); tidak ada progres per item.
- **Rekomendasi PWA:** pecah `open()` menjadi tahap bernama (outlet, produk, tagihan, riwayat, diskon) dan tampilkan progres dari event tahap, tanpa mengubah paket.
- **Rekomendasi backend:** pertahankan satu endpoint `/api/v1/sync/snapshot`; tambahkan bagian opsional (`ar`, `order_history`, `discount_programs`) agar tahap AR/diskon dapat gagal terpisah. Sampai bagian itu ada, langkah terkait tampil "Segera tersedia".

### K3. Gerbang order: tagihan dulu

- Keputusan (tabel keputusan rencana): order terbuka bila tagihan tersimpan ATAU ada alasan tidak tertagih.
- PWA kini: order tidak menunggu tagihan (kartu Tagihan = "Segera tersedia").
- **Backend:** perlu command `collection.receipt.submit` (ada di kontrak PWA, tidak di backend) dan command alasan tidak tertagih (baru: mis. `collection.skip`). Snapshot perlu daftar tagihan jatuh tempo per outlet.
- **PWA:** gerbang dinyalakan lewat flag kapabilitas dari `bootstrap` (bukan hard-code) agar versi tanpa AR tetap jalan.

### K4. Order, diskon, stok, katalog

- DS: POS dengan stepper, stok sistem vs tersedia, katalog SKU berfoto, diskon baris dan footer, ringkasan, hasil kirim.
- Kontrak: `products[]` punya harga/stok/kemasan (carton/pack/unit) tetapi **tanpa foto SKU, tanpa diskon, tanpa riwayat order per toko, tanpa budget diskon**. Backend `sales.order.submit` ada; `sales.order.revise` tidak.
- **Rekomendasi:** (a) foto SKU: tambah `image_url` pola sama dengan outlet (`/api/v1/products/<id>/image`), PWA memakai placeholder sampai ada. (b) diskon: simpan sebagai `lines[].discount` + `discount_reason` di payload `sales.order.submit` dan `approval` di respons; backend memvalidasi terhadap budget program. (c) riwayat SKU per toko: bagian snapshot `order_history`. (d) `sales.order.revise`: implementasi backend sebelum layar Koreksi SO diaktifkan.

### K5. Foto toko di Check-in

- Mockup memuat slot "Foto lokasi toko" terpisah. Keputusan: satu paket foto bergeotag; slot itu menjadi status lokasi otomatis.
- **Aksi DS:** ubah layar Checkin di bundle (status lokasi, bukan slot foto).
- Backend tidak berubah: `sales.visit.check_in` sudah menerima paket evidence tunggal.

### K6. Penamaan "Open session / Close session"

- PWA lama memakai tab; DS memakai hub dengan aksi. [F] Tab sudah dihapus; test memakai "Buat order di outlet" / "Selesai kunjungan".
- Istilah "DO" dipertahankan di UI (keputusan). `docs/GLOSSARY.md` perlu satu baris untuk "Hub kunjungan".

### K7. Kartu outlet: jam, jarak, tagihan

- DS kartu menampilkan jam kunjungan, jarak, tagihan. Snapshot punya `time`, `distance` (string) dan `commercial`; kartu belum memakainya karena demo kosong/tak terstruktur.
- **Backend:** isi `time`/`distance` dari PJP dan lokasi terakhir; tambahkan `ar_due_total` agar chip tagihan dapat tampil.
- **PWA:** tampilkan bila ada; jarak dihitung klien dari fix GPS (tanpa route/ETA, sesuai keputusan).

### K8. Peta dan foto bukti masih gaya lama

- [F] `CheckinMap`, `VisitPhotoField`, `EvidenceCapture`, `CameraViewfinder` belum DS. Kamera sengaja gelap khusus. **Pembaruan (K31):** audit 3B-17 menemukan `EvidenceCapture` dan `VisitPhotoField` sudah memakai atom DS sejak fase sebelumnya; `CheckinMap` kini DS. Tinggal `CameraViewfinder` (gelap khusus, sengaja).
- **Rekomendasi:** bangun ulang sebagai atom `MapPanel` dan `PhotoSlot` (pratinjau, ulangi, status kedaluwarsa) tanpa mengubah paket evidence (hash, watermark). Pertahankan test `visit-evidence`.

### K9. TaskForm monolit (1022 baris)

- Masih dipakai: Order, Extra call, Proof (POD), Uang lapangan, Cuti, Profil. Satu komponen dengan banyak cabang.
- **Rekomendasi:** pecah per layar (seperti AttendanceScreen) saat layar itu dibangun ulang; hapus TaskForm setelah cabang terakhir keluar. Urutan: Order → Extra call → Proof → Uang lapangan → Cuti → Profil.

### K10. Kontrak PWA melebihi backend

- [F] Kontrak 13 command; backend 6. Tidak ada di backend: `sales.order.revise`, `sales.extra_call.request`, `collection.receipt.submit`, `hris.attendance.capture`, `hris.leave.request`, `field_expense.request`, `field_expense.realization.submit`.
- Dampak: absen masuk/pulang hanya tersimpan lokal ("Bukti tersimpan lokal. Pengiriman resmi menunggu API evidence & snapshot peta"); layar HRIS/uang lapangan tidak bisa menyelesaikan siklus.
- **Rekomendasi backend, prioritas:** (1) `hris.attendance.capture` (absen adalah pintu hari kerja), (2) `sales.extra_call.request`, (3) `collection.receipt.submit`, (4) `sales.order.revise`, (5) `field_expense.*`, (6) `hris.leave.request`. Setiap command: handler idempoten per `client_uuid`, kode penolakan bisnis, dan fixture seed.

### K11. Utang CSS dan test

- [F] Selector lama belum dihapus: `.topbar`, `.greeting`, `.quick-*`, `.morning-card`, `.login-*`, `.card-row`, `.sheet*` (dipakai TaskForm). 33 selector < 12 px (daftar di HANDOFF) dan teks 10.85–11.99 px sudah dinaikkan; sisanya per layar.
- [F] 13 e2e yang merah pada hari Minggu diperbaiki di PR #100 (akar: jam fixture Minggu vs `page.clock`, layar penuh menutupi navigasi, snapshot kustom tanpa tanggal bisnis, selektor lama). Tes backend tidak lagi dilewati hari Minggu (tanggal bisnis uji deterministik).
- Proyek **tablet** berjalan di CI; perangkat nyata belum diuji.

### K13. Order POS, Ringkasan, Hasil kirim, Display & stok (Fase 2)

Diterapkan: `OrderScreen` (POS dengan stepper per satuan, cari, kunci principal, SKU sheet, lembar Diskon order, Ringkasan, Catatan/No PO), `OrderResult` (status bertahap dari item antrean), `DisplayStockScreen` (foto display + stok toko, prasyarat order), kartu Hub "Display & stok toko". `OrderSheet` lama dihapus.

| #   | Selisih DS vs backend/kontrak                                                                                                                                | Adaptasi PWA sekarang                                                                                                                  | Rekomendasi backend                                                                                                                                           |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| B1  | DS: beberapa satuan per SKU sekaligus (4 krt + 2 pak). Kontrak: 1 baris per SKU, 1 satuan, qty 1-999; SKU ganda ditolak.                                     | Keranjang multi-satuan dilebur ke total pcs, dikirim sebagai satuan terbesar yang habis membagi (34 pak). Melebihi 999 -> galat jelas. | Terima `lines[]` dengan SKU sama beda satuan, atau `qty_pcs`; naikkan batas qty.                                                                              |
| B2  | DS: diskon per baris, bertingkat (5%+1%), program promo dengan budget, diskon footer dalam Rp. Kontrak: satu `discount_request {percent, reason}` per order. | Hanya lembar "Diskon order" (persen + alasan) yang dikirim; diskon baris/Rp/program TIDAK ditampilkan agar tak ada UI palsu.           | Tambah `lines[].discounts[{source, percent/amount, program_id}]`, `footer_discount`, daftar `programs[]` + budget di snapshot, dan validasi budget di server. |
| B3  | DS: peringatan limit kredit "menunggu approval". Snapshot hanya `credit_limit`, tanpa piutang berjalan.                                                      | Callout bila total order > `credit_limit` (perkiraan, [A]).                                                                            | Tambah `ar_outstanding`/`ar_due_total` per outlet; server menentukan `needs_approval` karena limit.                                                           |
| B4  | DS: foto SKU. Snapshot tanpa gambar.                                                                                                                         | Placeholder "Foto SKU belum tersedia" di SKU sheet.                                                                                    | `image_url` per produk (`/api/v1/products/<id>/image`).                                                                                                       |
| B5  | DS: Display & stok toko (foto + hitung stok di toko) sebagai langkah. Tidak ada command backend; foto display tidak ada di payload order.                    | Disimpan sebagai draf lokal per outlet; foto wajib sebelum order dikirim (aturan lama dipertahankan).                                  | Command `sales.display_stock.submit` (evidence + `stock[]`), dan kaitkan ke kunjungan.                                                                        |
| B6  | DS: daftar SKU stok toko berdasar riwayat order. Snapshot tanpa riwayat.                                                                                     | 8 SKU pertama katalog (opsional).                                                                                                      | `order_history` per outlet di snapshot (K4c).                                                                                                                 |
| B7  | DS Hasil kirim: tahap Approval SPV, tombol hubungi SPV, konfirmasi admin. Receipt hanya `status`, `reference`, `message`.                                    | Tahap: tersimpan lokal, terkirim, approval (dari status receipt). Tanpa tombol hubungi.                                                | Receipt/endpoint status order: `approval{status, approver, decided_at, reason}`, `confirmed_at`; kontak SPV pada profil.                                      |
| B8  | Stok DS membedakan "stok sistem" dan "tersedia". Kontrak: satu `stock`.                                                                                      | Satu angka stok, polling 20 dtk.                                                                                                       | Pisahkan `stock_on_hand` dan `stock_available` (dikurangi reservasi).                                                                                         |

Catatan teknis: draf lama (`quantities`/`units`) dibaca ke keranjang baru (kompatibel). Tes: `tests/order-cart.test.ts` (8 kasus peleburan satuan), e2e order disesuaikan.

### K14. Kontrak order v2 (Fase 3A) — keputusan pemilik: proses bisnis mockup WAJIB dipatuhi

> **Gerbang kontrak (review PR #109):** PWA hanya mengirim `sales.order.submit`/`revise` v2 bila snapshot membawa `features.order_pricing_v2 === true`. Demo = true; live = OFF sampai backend menyelesaikan kontrak v2 + tes integrasi lalu menyalakan flag di snapshot. Kuantitas tidak valid (>999, negatif, desimal, malformed) diblokir, tidak dipotong.
> Kontrak lama (`pricing_version: 1`, satu satuan per SKU, satu `discount_request`) dinyatakan usang. PWA kini mengirim `pricing_version: 2`; kontrak v1 tetap dibaca hanya untuk item antrean/riwayat lama. **Backend wajib menyesuaikan** (hutang dikerjakan segera setelah PR terkait merge).

| Elemen | Bentuk v2 (payload `sales.order.create` dan `sales.order.revise`) | Status PWA | Tugas backend |
| ---------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------- |
| Multi-satuan (B1) | `lines[] = {product_id, tiers:[{uom, qty}], discounts?:[...]}`; 1 baris per SKU, satuan unik, qty 1–999 | Selesai (`order-discount.ts`, `order-cart.ts`) | Terima `tiers`; hitung pcs per satuan dari kemasan |
| Diskon baris bertingkat (B2) | `discounts[]` berurutan: `{kind:"program",program_id,percent}` lalu `{kind:"tactical",percent,reason}`; tiap tingkat memotong sisa harga | Selesai; lembar Diskon_baris | Validasi urutan, hitung berantai, `tactical` ⇒ approval |
| Diskon footer Rp (B2) | `footer_discounts[]`: `{kind:"program",program_id,amount}` / `{kind:"tactical",amount,reason}`, dihitung setelah diskon baris | Selesai; lembar Diskon_footer | Idem; jumlah ≤ total setelah diskon baris |
| Program promo berbudget (B2) | `snapshot.discount_programs[]`: `{id,name,scope:line                                                                                                                                    | footer,principal?,product_ids?,max_percent?,max_amount?,budget_remaining}` | PWA menampilkan sisa budget dan memvalidasi lokal; data demo dari mock | Sediakan di snapshot harian; kurangi budget saat order diterima |
| Total | `observed_total` = total setelah semua diskon (bilangan bulat Rp, pembulatan per tingkat `round`) | Selesai | Hitung ulang identik; tolak bila beda |
| Limit kredit (B3) | `outlet.commercial.credit_limit` dan `ar_outstanding`; sisa = limit − AR; callout "Limit kredit terlampaui · order menunggu approval" | PWA memakai `ar_outstanding` bila ada | Isi `ar_outstanding` di snapshot; keputusan final di server |
| Foto SKU (B4) | `product.image_url` (`/api/v1/products/<id>/image`) + `image_version`; PWA mengunduh sekali, simpan offline (Cache Storage), unduh ulang hanya bila versi berubah; fallback placeholder | Selesai (`sku-photo.ts`, 5 tes) | Endpoint gambar + `image_version`; tanggung jawab backend bila foto kosong |
| Riwayat order untuk Display_stok (B5/B6) | `snapshot.order_history[] = {outlet_id, product_ids[]}` | PWA memakai bila ada; tanpa itu jatuh ke SKU katalog + pemberitahuan | Sediakan dataset; command `record_display_stock` (outlet, visit, evidence, items per satuan) **belum ada**, hingga itu Display & stok tetap draf lokal |
| Stok sistem vs tersedia (B8) | Mockup menampilkan "Stok sistem" (angka gudang, satuan campuran "41 krt · 6 pak") di kartu SKU dan Katalog; stok aktual toko hanya di Display_stok | PWA menampilkan stok sistem dalam satuan campuran | `stock_on_hand`/`stock_available` bila ingin dibedakan |
| Koreksi order (Koreksi_so) | `OrderRevision` menerima `pricing_version 2` | Layar Koreksi order baru (Ubah baris order, Ubah diskon, Catatan untuk SPV, Kirim ulang) | Terima revisi v2 |

Catatan: `normalizeLine` (peleburan satuan) dihapus; tidak ada lagi pembulatan ke satuan terbesar.

### K15. Fase 3B — Extra call dan Selesai kunjungan

| Layar             | PWA (selesai)                                                                                                                                                                                                                                          | Utang backend / keputusan                                                                                                                                                                                                                                                                                                                                                                                    |
| ----------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Extra_call        | Layar penuh: cari outlet, "Dipilih", Alasan (select), Catatan, "Tambahkan ke daftar hari ini". Payload `sales.extra_call.request`: `outlet_id?`, `outlet_name`, `reason_code`, `reason`, `note?`.                                                      | Snapshot belum punya daftar outlet di luar PJP: tambah `extra_call_outlets[{id,name,address}]` (opsional; tanpa itu PWA memakai nama bebas). Backend wajib menerima `outlet_id`, `reason_code`, `note` dan memasukkan extra call yang disetujui ke daftar hari ini + laporan harian terpisah.                                                                                                                |
| Selesai_kunjungan | Layar penuh (bukan bottom sheet): stepper, Ada order/Tanpa order, ringkasan Tagihan/Order/Display & stok, catatan min. 5 karakter tanpa order, foto penutup wajib (paket bukti). Hasil kirim: `order_requested` bila ada order, selain itu `no_order`. | Mockup tidak punya alasan "Outlet tutup/Kontak tidak tersedia"; PWA tidak lagi mengirim `outlet_closed`/`unavailable` (enum kontrak tetap valid, alasan masuk catatan). Ringkasan Tagihan baru memakai `ar_outstanding`; rincian lunas/parsial menunggu klaster Penagihan (butuh dataset faktur terbuka per outlet). Status Display & stok baru "Foto"; chip "Stok" menunggu command `record_display_stock`. |

### K16. Fase 3B — Kamera dan Uang lapangan

| Layar                                              | PWA (selesai)                                                                                                                                                                                                                                                                                                                                                                                                                      | Utang backend / keputusan                                                                                                                                                                                                                                                                                           |
| -------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Kamera_viewfinder / pratinjau / kedaluwarsa / luar | CameraViewfinder memakai desain DS gelap: judul, kartu stempel (waktu WITA, ±akurasi, koordinat, outlet), shutter + ganti kamera, pratinjau "Ulangi / Gunakan foto" (foto baru dipakai setelah "Gunakan foto"), kedaluwarsa bila foto diambil >60 detik setelah fix lokasi (tombol Gunakan nonaktif, "Ambil ulang"), blokir shutter di luar radius geofence ("Di luar area · N m dari batas"). Slot foto putus-putus (`ev__slot`). | Server tetap menjadi validator resmi (hash/EXIF/lokasi); jendela 60 dtk dan radius berasal dari kontrak outlet. Kartu mockup menampilkan SHA-256 ringkas; PWA menghitung hash saat disimpan (paket bukti) sehingga kartu hanya menyebut "hash dihitung saat disimpan".                                              |
| Uang_lapangan                                      | Layar penuh: Saldo (uang muka cair yang belum direalisasi) + "Ajukan"; daftar "Pengajuan & realisasi" dengan chip Menunggu/Disetujui/Direalisasi/Ditolak; baris membuka layar Realisasi (editor lama dipindah ke komponen DS, logika tidak berubah).                                                                                                                                                                               | Saldo dihitung lokal dari uang muka simulasi; backend perlu menyediakan saldo uang lapangan per karyawan.                                                                                                                                                                                                           |
| Ajukan_uang                                        | Kategori mockup: BBM, Makan, Nginap, Darurat → kontrak `fuel`, `meal`, `lodging`, `emergency` (enum lama tetap diterima untuk antrean lama). Nominal, Keterangan, Foto nota opsional. Scope `trip`, `trip_id` = trip DO pertama atau `FIELD-<tanggal bisnis>`.                                                                                                                                                                     | Mockup tidak punya KM awal, tanggal rencana, H-1 BBM terencana, scope DO/toko: dipindah ke realisasi (KM sebelum/sesudah + foto odometer) atau diturunkan server. Backend wajib menerima 4 kategori baru, `trip_id` hari-kerja, policy approval BBM (sebelumnya `fuel_emergency` = SPV+BM) dan `evidence` opsional. |

### K17. Fase 3B-3 — Closing trip (Akhiri trip)

| Layar        | PWA (selesai)                                                                                                                                                                                                                                                                                                                                                                                        | Utang backend / keputusan                                                                                                                                                                                                                                                                                                                         |
| ------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Closing_trip | Kartu "Akhiri trip" di halaman Delivery membuka layar penuh "Akhiri trip · <trip>": ringkasan Pengiriman, Penerimaan uang (tunai + transfer lokal), Biaya trip (pengajuan uang lapangan trip), Tiba di kantor (lokasi dicatat saat Akhiri trip), Catatan penutupan opsional (`note` di payload `delivery.trip.close`). Aturan closing lama (geofence kantor, POD lengkap, daily sync) tidak berubah. | "Foto penutup trip" di mockup belum ada: butuh paket bukti `delivery.trip.close` + validasi media (hash/integritas). Penerimaan uang dan biaya trip dihitung dari antrean lokal; backend perlu menyediakan ringkasan trip resmi. `note` perlu diterima server. Setor_uang (58) dan Biaya_toko (57) butuh kontrak perintah baru: belum dikerjakan. |

### K18. Fase 3B-4 — Setor uang (58) dan Biaya toko (57): kontrak USULAN

PWA sudah menampilkan kedua layar dan memvalidasi payload, tetapi tombol kirim **terkunci** sampai server menyatakan dukungan lewat `features` di snapshot. Demo (mock) menyalakan flag; LIVE tidak.

| Layar      | Flag                | Perintah / payload usulan                                                                                                                                                                                                                                           | Yang harus dibuktikan backend sebelum flag ON                                                                                                                                  |
| ---------- | ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Setor_uang | `cash_deposit_v1`   | `delivery.cash_deposit.submit`: `deposit_version=1`, `trip_id`, `business_date`, `cash_expected`, `cash_deposited`, `difference_note` (wajib bila selisih), `receipt_uuids[]` (kuitansi tunai), `evidence` (foto bukti setor wajib).                                | Cocokkan `receipt_uuids` dengan kuitansi accepted milik user/trip/hari; hitung ulang `cash_expected` di server; tolak setoran ganda; alur penerimaan kasir; kebijakan selisih. |
| Biaya_toko | `outlet_expense_v1` | Satu `field_expense.request` per komponen terisi: `expense_scope=outlet`, `outlet_id`, kategori `store_parking`, `store_unloading`, `store_levy`, `store_other` (Lainnya wajib keterangan), `trip_id` (fallback `FIELD-<tanggal>`), `evidence` bersama (foto nota). | Kategori baru + scope outlet di handler; validasi outlet dikunjungi hari itu; aturan approval & limit; foto nota per komponen (mockup) — PWA saat ini satu foto bersama.       |

Catatan: Foto nota per komponen di mockup disederhanakan menjadi satu foto bersama; Foto penutup trip (K17) masih terbuka.

### K12. Lokalisasi dan format

- DS: Indonesia, Rp, WITA, jam `HH.mm`. PWA mencampur `:` dan `.` (mis. LiveClock). **Rekomendasi:** satu util format di `domain/format.ts`, tes unit.

### K19. Fase 3B-5 — Delivery (49–51) dan POD (53–56): sudah di PWA, sisa utang

**Selesai di PWA (alur mockup dipatuhi):** daftar DO (Delivery_do: kartu per trip + progres toko) → daftar toko (Delivery_detail: Berikutnya/Belum/Selesai, Navigasi, footer "Check-in toko · X") → Check-in → hub toko (Delivery_hub: Tracker 5 langkah, Serah terima, Biaya operasional toko, Foto bukti) → layar serah terima (Pod_semua / Pod_sebagian / Pod_tolak) dengan segmented "Terima semua / Sebagian / Tolak", alasan penolakan sebagai radio, estimasi kirim ulang + petunjuk tangga approval, foto bukti wajib, "Selesai serah terima". Logika bisnis lama (draft offline, sumber manifest, koreksi POD ditolak, riwayat) tidak berubah. Status DO "selesai" hanya bila POD di antrean bersumber manifest yang sama.

**Utang (tanpa kontrak backend, tidak diaktifkan):**
- **Tanda tangan penerima (Pod_ttd, opsional):** butuh field `signature` (+ nama penerima terpisah) di `delivery.pod.submit`; skema saat ini `strict`. Ditunda; `recipient` tetap diisi di layar serah terima.
- **Input multi-satuan (Karton/Pak/Pcs) pada Pod_sebagian:** kontrak POD hanya satu satuan per baris (`received` + `unit`). Layar memakai satu bidang "Diterima" per item.
- **Foto bukti per item rusak:** kontrak hanya satu bukti POD; foto dibagi untuk seluruh POD.
- **Tagihan titipan toko di hub (Delivery_hub/detail):** selesai di K20.
- **Biaya DO (`delivery_fee`) dihapus dari UI:** digantikan Biaya toko (`store_*`, flag `outlet_expense_v1`). Biaya level trip lewat Ajukan uang.
- **Estimasi jarak ("0,1 km") di kartu toko:** tidak ada sumber data jarak di manifest; tidak ditampilkan.
- **Navigasi:** membuka Google Maps eksternal; layar Navigasi DS (kartu in-app) belum dibuat. → Selesai di K27.

### K20. Fase 3B-6 — Penagihan (30–33, 52): sudah di PWA, kontrak usulan, sisa utang

**Selesai di PWA (alur mockup dipatuhi):** tombol "Tagihan" per toko di daftar toko dan baris "Tagihan" di hub toko → Penagihan_toko (centang faktur yang dibayar, nominal per faktur) → Penagihan_bukti (metode Tunai/Transfer, Giro terlihat tetapi nonaktif, nama pembayar, nomor tanda terima, referensi transfer, catatan, foto bukti wajib) → simpan. Satu bukti dapat melunasi banyak faktur. Faktur yang dibayar sebagian wajib alasan sisa (Tidak_tertagih: 4 alasan) dan janji bayar. Faktur yang sudah ada di antrean (tidak ditolak) tidak ditagih ulang. `tripMoney` (Setor uang/Akhiri trip) ikut menghitung alokasi penyelesaian per metode.

**Kontrak usulan (belum didukung backend):** `collection.settlement.submit` (`settlement_version: 1`) berisi `allocations[]` dan `remainders[]` dalam satu perintah idempoten, dikunci `features.collection_v2`. Bila flag tidak ada: layar v2 tidak ditawarkan dan alur v1 dipakai (tombol simpan v2 tetap nonaktif + Callout sebagai pengaman). Flag tetap MATI di LIVE sampai backend dan tes integrasi ada.

**Utang:**
- **Backend:** implementasi `collection.settlement.submit` (satu tanda terima banyak faktur, sisa + janji bayar, validasi saldo piutang Odoo sebenarnya; saldo di PWA hanya contoh) dan flag `collection_v2`.
- **Giro:** nonaktif; butuh field nomor/jatuh tempo giro di kontrak.
- **Alasan sisa:** dipilih inline per faktur, bukan BottomSheet terpisah seperti mockup Tidak_tertagih.
- **Kontrak lama `collection.receipt.submit` (v1)** dan domain `collection*.ts` dipertahankan untuk antrean lama; UI lama (`CollectionWorkspace`) **tetap menjadi jalur pencatatan saat `collection_v2` mati** (review #127 P1) dan disembunyikan hanya bila flag hidup; tombol Tagihan v2 hanya ditawarkan saat flag hidup. Hapus v1 setelah backend v2 hidup.
- **Tracker hub:** langkah "Tagihan" belum berubah status otomatis.

### K21. Fase 3B-7 — Ajukan cuti (47): layar DS, kontrak tetap

**Selesai di PWA:** layar penuh `AjukanCutiScreen` (Saldo, Jenis cuti, Mulai/Selesai, Durasi hari kerja, Alasan, Callout "diteruskan ke atasan, tanpa notifikasi otomatis", Kirim pengajuan) menggantikan dialog `TaskForm` lama; Back menutup layar. Payload `hris.leave.request` tidak berubah (`date_from`, `date_to`, `reason`), divalidasi `LeaveRequestSchema` strict. Durasi hanya tampilan (Senin–Jumat).

**Utang (butuh backend):** jenis cuti selain tahunan, lampiran surat dokter (cuti sakit), saldo cuti nyata (kini "Dihitung server"), pengurangan libur nasional pada durasi, layar riwayat/saldo cuti (tidak ada di mockup terkunci). Pengecekan layar 48 menunggu mockup tersedia (tidak ditemukan di artifact Design).

### K22. Fase 3B-8 — Absen (04–08): layar mengikuti DS, kamera tetap

**Selesai di PWA:** `AttendanceScreen` memuat alur Absen_info/dalam/luar/selfie/pulang: header dengan ikon info → BottomSheet "Aturan geofence" (3 aturan + Mengerti), chip status area ("Di dalam area · N m dari titik absen" / "Di luar area · N m dari batas"), blok "Absen hanya bisa di dalam area kantor" + tombol terkunci bila titik master terverifikasi dan bukan mode demo, tombol "Ambil selfie" (pulang: "Ambil selfie pulang") dengan **kamera depan** dan gerbang area yang sama di kamera, lalu kartu "Selfie tersimpan" + Lokasi + Waktu + "Ulangi foto", tombol akhir "Absen masuk"/"Absen pulang". Bukti (watermark, hash, kedaluwarsa 60 detik, penyimpanan lokal) tidak berubah. `AttendanceCapture` dan cabang absen mati di `TaskForm` dihapus. Kamera (Kamera_viewfinder/pratinjau/kedaluwarsa/luar) sudah sesuai DS sejak fase sebelumnya.

**Utang / perbedaan yang disengaja:**
- **Alamat otomatis dari GPS:** belum ada layanan geocoding; alamat tetap diisi manual (wajib) dengan label "Alamat / nama lokasi".
- **Perbarui lokasi** tetap tampil di footer saat di dalam area (mockup Absen_dalam hanya punya Ambil selfie) agar fix presisi/ulang tetap bisa diminta; kedaluwarsa 60 detik membutuhkannya.
- **Peta:** komponen `CheckinMap` lama tetap dipakai (label titik uji/simulasi wajib jujur); belum dibuat ulang sebagai peta DS bergaya sederhana.
- **Ringkasan hari ini (Absen_pulang):** kartu Masuk/Durasi/Outlet selesai/Order terkirim + peringatan item menunggu kirim belum ada; butuh data sesi dan antrean di layar pulang.
- **Ulangi foto** memakai alamat dan lokasi yang sama (alamat tidak bisa diubah setelah selfie; perbarui lokasi/alamat hanya sebelum foto).
- Baris "Perusahaan · Pegawai" di bawah foto dihapus (ada di watermark gambar).

### K23. Fase 3B-9 — Status_gps / izin / offline / 401 (+ Login_gagal sudah sesuai)

**Selesai di PWA:**
- **Status_gps:** pada Absen, akurasi GPS di atas ±30 m (hanya mode LIVE) membuka lembar "Akurasi lokasi rendah" (Akurasi saat ini ±N m, batas ±30 m, saran pindah ke tempat terbuka, Coba lagi, Tutup), mengunci "Ambil selfie", dan menampilkan Callout peringatan yang sama di layar setelah lembar ditutup. Mode demo tidak dikunci.
- **Status_izin:** izin lokasi ditolak pada Absen membuka lembar "Akses lokasi ditolak" (panduan izinkan lokasi, berlaku juga untuk kamera; Coba lagi, Tutup) di samping pesan galat.
- **Status_offline:** pita peringatan "Offline · N item menunggu kirim" (atau "Offline · aktivitas disimpan di perangkat" bila antrean kosong) di bawah header untuk semua halaman, menggantikan live region tersembunyi.
- **Status_401:** sesi berakhir (401/403/409 saat validasi) menampilkan lembar "Sesi berakhir" ("Masuk lagi untuk melanjutkan. Data yang belum terkirim tetap aman di perangkat.") di atas halaman masuk; tombol Masuk lagi menutup lembar menuju formulir.
- **Login_gagal:** halaman Login sudah sesuai DS (Callout galat, SSO, bantuan lupa kata sandi); tidak diubah.

**Perbedaan yang disengaja / utang:**
- **Buka pengaturan:** mockup Status_izin memiliki tombol "Buka pengaturan"; web tidak punya API untuk membuka pengaturan izin browser, jadi diganti panduan teks + Coba lagi.
- **401 di atas layar kerja:** mockup menumpuk lembar di atas daftar outlet; PWA tetap mengosongkan ruang kerja (data akun sebelumnya tidak boleh terlihat di perangkat bersama) dan menampilkan lembar di atas halaman masuk.
- **Batas akurasi ±30 m** baru berlaku di Absen; check-in toko (Evidence/VisitPhotoField) dan Status_izin pada check-in toko belum memakai lembar yang sama.
- Pita offline tampil di semua halaman, bukan hanya daftar outlet.

### K24. Fase 3B-10 — Sinkron (jalan/gagal) dan angka Beranda

**Selesai di PWA:**
- **Sinkron_jalan / Sinkron_gagal:** kartu "Sinkron data harian" di Beranda (`SyncProgressCard`) dengan lima baris DS (Outlet & PJP, Produk/harga/stok, Tagihan AR, SKU riwayat, Program diskon & budget), bilah progres dari tahap nyata `MorningSimulation.open(onStage)` (cek koneksi → unduh → validasi → simpan), chip Online/Offline/Gagal, "Ulangi sinkron", "Lanjut offline" (terkunci) dan "Mulai kunjungan" terkunci.
- **Beranda Sales:** angka mengikuti DS: "Outlet selesai" (x/y), "Order", "Order terkonfirmasi" (antrean `sales.order.submit` berstatus `accepted`); "–" sebelum paket outlet ada.

**Perbedaan yang disengaja / utang:**
- **Satu snapshot:** outlet dan produk datang dalam satu paket, jadi keduanya aktif dan gagal bersama. Gagal sebelum paket diterima: baris Outlet "Belum terunduh", Produk menunggu. Gagal setelah diterima (payload ditolak skema/scope klien via `PayloadRejectedError`/`ZodError`, validasi paket, atau simpan IndexedDB): kedua baris "Terunduh, belum tersimpan" / "Terunduh, belum lolos validasi"; tahap terakhir dipertahankan (`failedAt`), sesi tetap terkunci sampai "Ulangi sinkron" berhasil. Tagihan, riwayat SKU dan diskon tampil "Segera tersedia" sampai backend menyediakan bagian opsionalnya (`ar`, `order_history`, `discount_programs`; lihat K2).
- **Lanjut offline selalu terkunci:** mockup mengaktifkannya bila hanya bagian opsional yang gagal; kini tidak ada bagian opsional yang bisa gagal sendiri dan belum ada snapshot lama yang bisa dipakai. Aktif setelah backend memecah bagian opsional.
- **Kartu inline, bukan layar penuh:** Sinkron tampil menggantikan kartu "Mulai hari kerja" di Beranda, bukan layar terpisah berjudul "Sinkron data harian".
- **Absen masih memicu sinkron:** `openDay` menyinkronkan langsung setelah absen (alur lama); kartu progres muncul saat sinkron dijalankan dari Beranda (ulang/muat ulang). Memisahkan Absen dan Sinkron seperti Beranda_wajib_sync adalah perubahan alur terpisah.
- **Beranda lain belum:** Beranda_canvasser/delivery (chip "Absen"/"Data tersinkron", kartu "Berikutnya" ganda, tombol "Mulai kirim", statistik DO/Toko/Selesai) dan Beranda_sesi (jarak "0,1 km", "Navigasi ke outlet") belum diterapkan; kartu hari tetap memakai "Sesi aktif".

### K25. Fase 3B-11 — Beranda per peran (Sales sesi, Delivery, Canvasser)

**Selesai di PWA:**
- **Beranda_sesi (Sales):** "Outlet berikutnya · n dari m" dengan nama, alamat, jam dan jarak (`outlet.distance` dari snapshot), tautan "Navigasi ke outlet", tombol "Mulai kunjungan · nama". "Lihat semua outlet" dihapus dari kartu (outlet lengkap ada di tab Sales).
- **Beranda_delivery:** statistik "DO hari ini", "Toko", "Selesai x/y"; "Pengiriman berikutnya" (outlet, chip nomor DO, alamat, muatan per satuan, "Navigasi"); tombol "Mulai pengiriman".
- **Beranda_canvasser:** statistik "Outlet selesai", "DO selesai x/y", "Order"; label "Berikutnya" dengan kartu "Kunjungan Sales" dan "Pengiriman <DO>" (chip Belum mulai/Berjalan, "n toko · muatan", nama trip); dua tombol "Mulai kunjungan" dan "Mulai kirim".
- `domain/delivery-progress.ts`: aturan "DO selesai" (POD di antrean, tidak ditolak bisnis) diekstrak dari `DeliveryWorkspace` dan dipakai bersama, plus ringkasan muatan dan tautan navigasi.

**Perbedaan yang disengaja / utang:**
- **Chip "Absen HH.MM" dan "Data tersinkron" belum menggantikan kartu hari:** kartu "Sesi aktif · Masuk … · Absen pulang" tetap tampil untuk semua peran karena Absen pulang belum punya tempat lain di mockup Delivery/Canvasser.
- **Tombol aksi inline, bukan footer lengket:** "Mulai kunjungan/kirim/pengiriman" berada di akhir konten Beranda.
- **Jarak:** hanya `outlet.distance` dari backend bila ada; kartu Delivery tanpa jarak (Beranda tidak membaca GPS). Muatan tanpa konversi "(1.760 pcs)" karena butuh konversi UoM dari backend.
- **Navigasi:** tautan Google Maps eksternal (tab baru) ke koordinat outlet/DO; tanpa lokasi pengguna.
- **"Mulai kirim/pengiriman" membuka tab Delivery** (daftar trip), bukan langsung DO pertama.
- **Belum:** tab bawah "Delivery" khusus Canvasser (selesai di K26) dan layar Navigasi (DS `Navigasi`, selesai di K27); Outlet*/Kunjungan_hub selesai sebagian di K28 (sisanya utang backend).

### K26. Fase 3B-12 — Status lokasi di check-in toko, tab Delivery Canvasser

**Selesai di PWA:**
- **Status_gps / Status_izin di Check-in toko:** `VisitPanel` memakai batas akurasi ±30 m (live, bukan demo, bukan outlet `demo_unrestricted`): Callout, lembar "Akurasi lokasi rendah" (Coba lagi/Tutup), "Mulai kunjungan" terkunci dengan keterangan, dan check-in menolak fix baru yang melebihi batas. Izin ditolak di live membuka lembar "Akses lokasi ditolak" ("Check-in butuh lokasi …").
- **Komponen bersama:** `LocationNoticeSheet` dan `domain/location-accuracy.ts` (`GPS_ACCURACY_LIMIT_M`, `accuracyExceeded`) dipakai Absen dan Check-in toko; teks DS "Batas untuk absen dan check-in adalah ±30 m" kembali utuh karena kini benar untuk keduanya. `LocationDeniedError` membedakan izin ditolak dari galat lokasi lain.
- **Tab bawah Canvasser:** Beranda, Sales, **Delivery**, HRIS, Lainnya sesuai Beranda_canvasser. Pengecualian lama yang menyembunyikan tab Delivery bagi peran sales dihapus dan `field.spec.ts` diperbarui (sebelumnya menegaskan tanpa tab Delivery).

**Perbedaan yang disengaja / utang:**
- **Tanpa "Buka pengaturan"** (web tidak punya API), sama seperti K23.
- **Akurasi check-in diuji di browser dengan outlet ketat:** build QA punya saklar `fmcg:qa-strict-outlets` (App.tsx, dibuang di build produksi) dan fixture `useStrictOutlets` sehingga outlet tanpa `demo_unrestricted`; skenario `status-sheets.spec.ts` mulai dengan fix valid, mengembalikan fix 31 m saat "Mulai kunjungan" ditekan, lalu memastikan lembar "Akurasi lokasi rendah" muncul dan tidak ada `sales.visit.check_in` di antrean.
- **Backend tidak memeriksa akurasi** untuk check-in/absen; batas ±30 m hanya di klien (DS).
- **`aria-label` navigasi** tetap "Navigasi utama" (mockup memakai "Menu utama"); tes dan pembaca layar mengandalkan nama yang ada.

### K27. Fase 3B-13 — Layar Navigasi (DS `Navigasi`)

**Selesai di PWA:**
- **Layar Navigasi in-app** (`NavigationScreen`): header "Navigasi", bidang peta 400 px, nama dan alamat tujuan, jarak "x,y km (garis lurus)", tombol "Buka di Google Maps" (tautan eksternal tab baru, `noopener`), dan bilah aksi "Saya sudah tiba · Check-in".
- **Titik masuk:** "Navigasi ke outlet" (Beranda Sales), "Navigasi" (Beranda Delivery dan Canvasser) dan "Navigasi" pada daftar toko di tab Delivery kini membuka layar ini, bukan langsung Google Maps (K19/K25 yang menyebut tautan eksternal langsung digantikan).
- **"Saya sudah tiba · Check-in":** Sales menggantikan rute dengan panel kunjungan outlet (Mulai kunjungan); Delivery membuka hub toko DO terkait (`DeliveryWorkspace` menerima `startTask`). Tombol ini hanya mengarahkan; check-in tetap divalidasi di panel kunjungan/hub (foto, akurasi ±30 m, geofence).
- **Router:** dialog `navigate` (`outlet`) dan `navigate_do` (`delivery`) hanya membawa ID; koordinat tidak masuk riwayat browser. `Back` browser dan "Kembali" menutup layar tanpa pindah halaman. Guard: `navigate` hanya untuk outlet milik snapshot dan peran sales; `navigate_do` hanya peran delivery.
- **Domain murni** `domain/navigation-target.ts` (`kmLabel`, `straightLineLabel`, `schematicMap`) dengan tes unit.

**Perbedaan yang disengaja / utang:**
- **Skema, bukan peta jalan.** Mockup menggambar jalan dan taman; PWA tidak punya data jalan dan tidak memuat tile (persetujuan privasi tile tetap hanya di pratinjau Check-in). Yang digambar hanya posisi perangkat, tujuan dan garis lurus, dengan keterangan "Skema garis lurus, bukan rute jalan" agar tidak terbaca sebagai rute. Peta bertile in-app dengan persetujuan menjadi utang tersendiri.
- **Lokasi perangkat dibaca sekali saat layar dibuka** (`captureVisitLocation`), hanya untuk tampilan jarak/skema; tidak disimpan, bukan bukti, dan tidak dibatasi akurasi ±30 m. Beranda tetap tidak membaca GPS. Tanpa lokasi: Callout "Lokasi perangkat belum tersedia…" dan, bila ada, jarak snapshot `outlet.distance` apa adanya.
- **Mode demo:** izin ditolak jatuh ke posisi simulasi dan ditandai "· posisi simulasi" pada jarak. Di live tidak ada simulasi.
- **Jarak Delivery dari manifest** tetap tidak ada (utang K19/K25); layar Navigasi Delivery hanya menampilkan jarak bila lokasi perangkat tersedia.
- **Header memakai tombol "Kembali"** komponen DS; tidak ada tombol "Buka di Google Maps" ganda di Beranda.
- **Tes lama diubah:** `beranda-roles.spec.ts` sebelumnya menegaskan tautan eksternal pada Beranda; kini menegaskan tombol, dan atribut tautan dipindah ke `navigasi.spec.ts`. Ditandai untuk reviewer.

### K28. Fase 3B-14 — Outlet, Outlet_kosong, Kunjungan_hub

Yang dikerjakan: kartu outlet memuat jam rencana dan jarak dari snapshot (`domain/outlet-card.ts`, nilai kosong/placeholder tidak ditampilkan); keadaan kosong DS pada daftar outlet; kartu "Tagihan jatuh tempo" di hub menampilkan "Piutang berjalan" (`ar_outstanding`) dan peringatan "Melebihi limit kredit Rp … (TOP …)" hanya bila piutang melebihi limit. Tidak ada angka atau faktur karangan; gerbang Order (K3) tidak diubah.

Cakupan fase: **kartu outlet dan hub kunjungan diterima; Outlet_kosong belum diterima** (UI ada, tidak terjangkau di aplikasi sampai keputusan PJP kosong dibuat). Peringatan limit mengikuti backend: hanya bila limit > 0 dan piutang melebihi limit (limit 0 = tanpa pemeriksaan nominal).

Utang:
- **PJP kosong tidak membuka sesi kerja:** `validMorningSnapshot` menolak `outlets.length === 0` (sengaja, diuji `morning.test.ts` "empty outlets"), sehingga layar Outlet_kosong belum terjangkau. UI sudah ada dan diverifikasi manual; tes e2e ditandai `test.fixme` sampai pemilik memutuskan aturan PJP kosong (butuh penanda backend).
- **Header Outlet** tetap AppHeader bersama + toolbar di badan (bukan ikon Cari + "Extra call" di header DS).
- **Chip "Tagihan N" dan "pada HH.MM" (outlet selesai)** belum ada datanya (jumlah faktur/`ar` per outlet, waktu check-out).
- **Daftar faktur berkotak centang, total tagihan jatuh tempo, chip "Wajib ditagih hari ini", CTA "Mulai penagihan", stepper 4 tahap, gerbang Order "Terkunci"** menunggu snapshot `ar` dan alur penagihan Sales (backend, flag `collection_v2`).
- **Label "Piutang berjalan"** menggantikan "Total tagihan" DS karena `ar_outstanding` bukan total faktur jatuh tempo.

### K29. Fase 3B-15 — Profil layar penuh, TaskForm dihapus, util jam `HH.mm`

- **Profil & Sesi Akun** kini layar penuh DS (`ProfileScreen`: kartu identitas, KV Perusahaan/Gudang & Hub/Rute & Sesi, tombol Ganti akun dan Keluar). Isi dan tautan tidak berubah (`/web/login?redirect=/field/`, `/web/session/logout?redirect=/field/`); tombol avatar header tetap "Profil dan Sesi Akun". Back peramban menutupnya lewat `useBackLayer`.
- **`TaskForm` dihapus (K9 selesai).** Cabang `proof` (Bukti pengiriman lama) tidak punya pemicu di mana pun dan selalu berakhir dengan galat "Bukti tersimpan lokal"; POD sebenarnya sudah di layar Pod_* (K19). Rute `proof` dihapus dari `ui/navigation.ts` dan guard peran di `App.tsx`.
- **Jam gaya DS (K12 sebagian):** `clockHM()` di `domain/format.ts` (24 jam, titik, WITA, tidak bergantung locale peramban) dipakai `time()`, Riwayat/Antrean (`ActivityScreens`), dan `OrderResult`. Jam dengan titik dua di `MorningSession` (jam absen "HH:mm:ss") dan `CameraViewfinder` (watermark kamera) sengaja belum diubah: butuh keputusan format watermark/detik; tetap utang K12.
- **Belum:** selector CSS lama yang dulu dipakai TaskForm (`.sheet*`, `.modal-backdrop`, `.full-page-form`, `.sheet-body/-footer`, dst.) belum dihapus; dikerjakan di 3B-16 (K11) setelah dipastikan tidak ada pemakai lain.

### K30. Fase 3B-16 — Pemangkasan CSS lama (K11)

- `pwa/src/style.css` turun dari 2.683 ke 1.525 baris: 212 selector (208 aturan) berkelas yang tidak lagi muncul di `src/`, `tests/`, `index.html`, maupun `ui/ui.css` dihapus (mis. `.sheet-body/-footer`, `.modal-backdrop`, `.full-page-form`, `.quick-*`, `.morning-card`, `.login-*`, `.product-*`, `.queue-*`). Pemangkasan dibuat dengan skrip PostCSS satu kali (bukan alat tetap): selector dibuang hanya bila memuat kelas mati di luar `:not()`; kelas `is-*` (dibangun dinamis, `is-${state}`) dan `@keyframes` tidak disentuh.
- Pembuktian: vitest 521 lulus, e2e penuh phone+tablet 256 lulus (2 skip K28), screenshot Beranda, Sales, HRIS, Lainnya diperiksa.
- **Belum:** kelas yang masih dipakai tetapi bergaya lama (mis. `.workflow-*` pada delivery, `.header-fixed`, `.bottom-nav`) tetap di `style.css` dan bermigrasi bersama layarnya (K8 dan sesudahnya). Kelas yang dibangun dengan penyambungan string (`"a-" + x`) tidak terdeteksi skrip; belum ada yang ditemukan, tetapi belum diperiksa perangkat nyata.
- **Temuan terpisah:** tautan "Keluar" di Lainnya tampil bergaris bawah polos (dari `ui-row--danger` pada anchor; bukan dari pemangkasan). Cukup `text-decoration: none` pada `.ui-row`; belum diubah di fase ini.

### K31. Fase 3B-17 — Panel peta (`CheckinMap`) memakai atom DS (K8)

- `CheckinMap` ditulis ulang di sisi tampilan: `Chip` bernada untuk status (ok "Di dalam radius", bad "Di luar radius", warn "Akurasi belum pasti", neu "Posisi perangkat belum tersedia"), `Button` DS untuk Muat peta jalan, zoom, Tampilkan kedua titik, Tutup peta jalan, `Callout` untuk koordinat tidak valid, peta jalan gagal, dan memuat. Warna diagram SVG memakai token (`--c-ok/-bad/-pri/-neu/-surface`), kelas `.ui-map*` di `ui/ui.css`. Logika (`checkinMap`, jarak, waktu habis 10 dtk, zoom, pusat ulang) dan semua teks tidak berubah; peta ini tetap hanya tampilan, tidak mengesahkan check-in dan tidak menyentuh paket evidence (hash, watermark).
- `OfficialMaps` (layar preview staging) memakai `Button` DS untuk "Ambil posisi untuk preview".
- Selector lama `.checkin-map*`, `.compact-map*`, `.map-controls`, `.map-simulation-label` dihapus dari `style.css`.
- Tes: e2e baru di `checkin-map.spec.ts` (chip bernada dan teks tetap penanda, tombol `ui-btn--sec`, selektor lama hilang dari DOM); `official-maps`, `status-sheets`, `ux-improvements`, dan `visit-evidence` tidak diubah dan lulus. **Satu tes lama diubah:** `visits.spec.ts` "visit location guards…" menegaskan `getByText("Akurasi belum pasti", {exact:true})` tunggal; kini teks itu juga menjadi chip panel peta sehingga ada dua elemen (strict mode), maka asersi diganti menjadi tepat dua (panel kunjungan + chip peta) dan chip di panel peta terlihat.
- **Belum:** `CameraViewfinder` (kamera gelap khusus) dan jam/watermark-nya (K12) tidak disentuh. Tombol bergaya lama `class="secondary"/"primary"` masih ada di `DiscountApproval`, `CollectionWorkspace`, `OrderCorrections`, `DisplayPhoto`, `DeliveryApproval` (layar di luar lingkup K8; dibersihkan bersama layarnya). Peta jalan sesungguhnya (ubin OpenStreetMap) tidak diuji di CI karena ubin diblokir; hanya jalur gagal/diagram titik. Garis bawah "Keluar" di Lainnya (K30) belum diubah.

### K32. Fase 3B-18 — Tombol gaya lama diganti `Button` DS; garis bawah "Keluar"

- 10 tombol `<button class="secondary|primary">` di `DiscountApproval` (2), `CollectionWorkspace` (4), `OrderCorrections` (1), `DisplayPhoto` (1), `DeliveryApproval` (2) kini memakai `Button` DS (`sec`/`pri`, `md`; ikon kamera lewat prop `icon`). Perilaku, label, `disabled`, dan handler tidak berubah; hanya tampilan.
- Aturan global `.secondary` dihapus dari `style.css`; `.display-photo-actions .secondary` menjadi `.display-photo-actions .ui-btn`. Penjaga regresi: `tests/ui-legacy-buttons.test.ts` gagal bila `<button class="secondary|primary">` muncul lagi di `src/components`.
- Tautan "Keluar" di Lainnya tidak lagi bergaris bawah (`a.ui-row { text-decoration: none }`), dites di `profil.spec.ts` (K30 selesai).
- **Belum:** layar-layar ini (persetujuan diskon/pengiriman, koreksi, form penagihan) masih bertata letak lama di luar tombolnya (`<p>`, `<label>`, `<fieldset>` polos) dan bermigrasi bersama alurnya; seberapa sering layar persetujuan/koreksi dijangkau alur harian belum dipetakan. `text-button` ("Unggah foto") dan `.header-fixed`/`.bottom-nav` tetap gaya lama.

### K33. Fase 3B-19 — Keputusan pemilik: jam berdetik (K12) dan PJP kosong (K28)

**K12 — diputuskan: waktu kejadian selalu sampai detik.** Kelengkapan waktu hingga detik dibutuhkan (audit). Format tunggal waktu kejadian: `HH.mm.ss` WITA (24 jam, titik) lewat `clockHMS()` di `domain/format.ts`: Riwayat/Antrean (`ActivityScreens`), "Tersimpan di perangkat" (`OrderResult`), jam absen/pulang (`MorningSession`, sebelumnya `HH:mm:ss` bertitik dua, kini bertitik), dan `time()`. Yang sudah berdetik sejak awal tidak diubah: jam hidup (`LiveClock`), watermark kamera (`CameraViewfinder`), bukti foto (`Evidence`, `evidence-render`), jam absen detail (`AttendanceScreen`), `CollectionWorkspace` (snapshot). `clockHM()` (tanpa detik) dipertahankan hanya untuk slot rencana PJP ("08.30" pada kartu outlet dan Beranda), yang bukan waktu kejadian. Penjaga: `tests/format-clock.test.ts` menggagalkan build bila `clockHM(` dipakai di luar `format.ts` atau ada format jam Intl tanpa `second`; `tests/browser/jam-detik.spec.ts` memeriksa baris Riwayat. Pembaruan: K29 menyebut `clockHM` untuk Riwayat/Hasil kirim; itu digantikan oleh `clockHMS` di sini. **Pertanyaan terbuka:** apakah jam rencana PJP ("08.30") juga harus berdetik; saya anggap tidak (slot jadwal dari server tanpa detik).

**K28 — diputuskan: opsi B (PJP kosong sah).** Prinsip pemilik: aplikasi tetap terbuka; salesman tanpa PJP tidak dapat memulai sesi PJP, tetapi punya dua jalur: **Extra call** (sudah ada) dan/atau **NOO** (daftar outlet baru, form baru). Layar Outlet_kosong (UI sudah ada, tes e2e `fixme`) menampilkan keduanya. Paket sinkron untuk PJP kosong tetap membawa stok, harga, promo/diskon, dan piutang, supaya Extra call yang disetujui dapat berlanjut menjadi kunjungan dan order.

**Utang backend baru (belum ada, dicatat sebagai K33; PWA belum bisa dikerjakan sebelum ini):**
1. **Penanda "PJP kosong sah"** pada paket sinkron pagi, yang membedakannya dari paket rusak/belum lengkap. Hanya dengan penanda itu `validMorningSnapshot` boleh menerima `outlets.length === 0`; aturan sekarang (tolak nol outlet, `morning.test.ts` "empty outlets") tetap berlaku tanpa penanda. Paket PJP kosong tetap wajib memuat stok, harga, promo/diskon.
2. **Feed piutang dari modul pengelola piutang > jadwal penagihan** ke snapshot (`ar` per outlet, daftar faktur, jatuh tempo). Modul itu belum ada. Ini juga prasyarat K3 (`collection_v2`) dan sisa layar Kunjungan_hub dari K28 (daftar faktur, total tagihan, "Mulai penagihan", Order "Terkunci").
3. **NOO (registrasi outlet baru):** belum ada form, tipe command, kontrak, maupun mockup DS di PWA. Butuh mockup/form baru, command backend (masuk K10), dan alur persetujuan. Tombolnya pada Outlet_kosong tampil nonaktif "Segera tersedia" sampai kontrak ada.
4. **Extra call tanpa sesi PJP:** `extra_call_outlets` kini datang dari paket sinkron yang sama; untuk PJP kosong, paket itu harus tetap terbit dan dapat dibuka tanpa memicu galat "Sesi belum dibuka".

**Urutan kerja PWA setelah backend siap:** (a) longgarkan `validMorningSnapshot` bersyarat penanda + aktifkan tes `fixme` Outlet_kosong; (b) tombol "Daftarkan outlet baru" (nonaktif lalu aktif); (c) NOO sebagai fase sendiri.

## 3. Urutan integrasi yang disarankan

1. **Selesai:** token → atom → shell (header, nav) → Login/Beranda/Absen → Outlet/Check-in/Hub → Order POS/Ringkasan/Hasil kirim/Display & stok (K13).
2. **Berikutnya (PWA saja, tanpa menunggu backend):** peta+foto (K8), Selesai kunjungan (penyempurnaan), Lainnya/Antrean/Riwayat.
3. **Butuh backend dulu:** K2 (progres sync), K3 (penagihan), K4/K13 B1-B8 (multi-satuan, diskon baris/program, foto SKU, riwayat, display & stok, approval), K10 (command yang hilang), K7 (jam/jarak/AR).
4. **Delivery:** DO, detail, POD (sudah ada backend), TTD (PWA), penagihan toko (K3).
5. **Pembersihan:** hapus CSS lama dan TaskForm (K9, K11), jalankan tablet.

## 4. Keputusan yang perlu pemilik hanya bila bertentangan dengan rekomendasi di atas

Tidak ada keputusan yang menunggu. Semua rekomendasi memakai prinsip: DS menang, fitur tanpa dukungan backend tampil "Segera tersedia" dan dinyalakan lewat kapabilitas dari server, bukan hard-code.

### K34 — UnitQty belum dipakai di semua konsumen (FE-1)

`UnitQty` baru dipasang di POS, Display & stok, dan Koreksi order. Belum dimigrasi: Hasil kirim (`OrderResult`), baris pengiriman/POD (`DeliveryTaskEditor`), Closing trip, Riwayat, dan `loadSummary()` di `domain/delivery-progress.ts` (teks "20 karton · 8 pak", dipakai tes). Penjaga `tests/unit-qty.test.ts` baru memeriksa singkatan `krt`/`pak` di komponen; perluas saat konsumen sisa dimigrasi.

### K35 — Pratinjau tier approval di POS bersifat indikasi (FE-11)

`domain/approval-preview.ts` meniru aturan server (zona bebas `pct <= batas`, tier berlaku bila `pct >= min_discount`, kumulatif % berbobot nilai per principal) dari `snapshot.approval_tiers`. Keterbatasan yang disengaja: (1) pemakaian kumulatif berasal dari snapshot, sehingga order yang masih antre offline di perangkat belum dihitung; (2) diskon baris bertingkat dihitung bertingkat di PWA sedangkan server menghitung persen baris, selisih pembulatan kecil mungkin ada; (3) syarat lain (HPP, kredit) tidak dipratinjau selain limit kredit; (4) pemantauan promo ditampilkan sebagai "Pemantauan promo: Supervisor" saat ada diskon program resmi tanpa rantai taktikal. Server tetap otoritatif; teks di POS menyebut "Pratinjau; server yang memutuskan". Tanpa `approval_tiers` (server lama) perilaku lama dipakai: diskon tactical = perlu approval. Riwayat/Hasil kirim hanya menampilkan pesan server (nomor pengajuan) dan perkiraan rantai, bukan status per langkah (menunggu BE-12).

### K36 — Pemblokiran order mode `strict` memakai snapshot (FE-12)

`domain/credit-block.ts` memblokir order hanya bila `commercial.credit_mode` = `strict` DAN outlet tercantum di `snapshot.outlet_credit` (BE-19). `credit_mode` null/absen, blok `outlet_credit` absen (server lama/tanpa akses) atau outlet tidak tercantum → tidak memblokir. Keterbatasan: (1) tunggakan berasal dari snapshot terakhir; setelah pelunasan oleh tim penagihan, outlet tetap terblokir di perangkat sampai sinkron berikutnya (server menolak/menerima sesuai data terbaru); (2) mode `limit_due` juga memblokir di server saat ada tunggakan tetapi sengaja belum diblokir di PWA (keputusan pemilik hanya `strict`); (3) pesan menyebut jumlah dan total faktur saja, belum ada daftar faktur atau tombol "Mulai penagihan" (menunggu BE-7/FE-8); (4) `credit_limit` snapshot masih dari outlet sedangkan server memakai commercial partner (utang BE-19).

### K37 — "Wajib ditagih hari ini" dihitung di PWA sementara (FE-8)

Aturan pemilik (2026-11-23): AR outlet yang ditugaskan ke salesman aktif, jatuh tempo KURANG dari 7 hari dari hari bisnis, dan outlet ada pada PJP hari itu. `domain/receivables.ts` (`mustCollectToday`, `COLLECT_WINDOW_DAYS = 7`) menghitungnya dari `snapshot.outlet_receivables` (BE-7). Penafsiran yang perlu dikonfirmasi: (1) "< 7 hari" = selisih hari kalender jatuh tempo − hari bisnis < 7, TERMASUK faktur yang sudah lewat jatuh tempo dan tanpa batas bawah; faktur tanpa jatuh tempo tidak ikut; (2) "ada pada PJP" = outlet snapshot (assignment hari itu), server sudah membatasinya; Extra call/NOO di luar PJP tidak punya daftar sampai BE-16/BE-17. Keterbatasan: (3) hanya tampilan; belum ada pencatatan penagihan (`collection.*` backend kosong); tombol "Mulai penagihan" sengaja tidak ada; (4) daftar server dipotong 50 faktur (tertua dulu), kartu menampilkan 8 dengan catatan; (5) modul backend khusus "AR collection assignment" (surat jalan penagihan) akan menggantikan hitungan klien ini (backlog BE-20); (6) tanpa blok `outlet_receivables` (server lama) kartu berstatus "Belum tersedia" dan limit memakai `commercial.ar_outstanding`; (7) peringatan limit nominal kini mengikuti server: mode `strict` tidak memeriksa nominal, limit 0 berarti tanpa pemeriksaan (sebelumnya OrderScreen menganggap limit 0 selalu melebihi).



Daftar faktur server dipotong 50 (jatuh tempo tertua dulu). Hasil `mustCollectToday` membawa `complete`: bila daftar terpotong dan faktur termuat terakhir masih di dalam jendela, angka hanya MINIMUM dan PWA menampilkan "Minimal Rp … · N+ faktur (daftar terpotong)" (atau "Belum diketahui" bila tidak ada faktur jendela termuat), bukan total lengkap. Piutang berjalan dan jatuh tempo tetap agregat server; saldo sisa tidak diturunkan dari `outstanding_total`. Total lengkap menunggu agregat server untuk jendela (utang BE-20).

**Pembaruan BE-20a:** server kini mengirim `outlet_receivables[outlet].collect_today` ({window_days, count, total, overdue_count}) dari SEMUA faktur terbuka outlet pada PJP penugasan hari itu (jatuh tempo < 7 hari dari hari bisnis WITA). PWA memakainya apa adanya (lengkap) dan hanya jatuh ke hitungan klien/label "Minimal" untuk server lama tanpa agregat. Yang tetap asumsi: penafsiran "< 7 hari" termasuk terlambat, dan "assigned ke salesman" = outlet pada penugasan hari ini (belum ada penugasan penagihan terpisah/kolektor: BE-20b).

### K38 — Validasi accounting tunai (BE-20e 2/n): bukti konkurensi dan jalur lain tertunda

- `accounting_validate` memakai protokol lock 8.4 dan `account.payment.register`. Bukti dua transaksi PostgreSQL ada untuk validasi vs tolak (kedua urutan) dan validasi ganda; validasi vs rekonsiliasi native juga terbukti (penunggu diblokir, saldo dibaca ulang, ditolak tanpa pembayaran). **Belum** ada untuk validasi vs pembatalan SJP.
- Tanggal jurnal = hari uang diterima (WITA dari `occurred_at`), bukan `collect_date`; periode terkunci (fiscalyear/hard) ditolak eksplisit tanpa digeser. Aturan ini **ditetapkan pemilik pada 2026-11-29** (hari uang diterima WITA; periode terkunci ditolak, tanpa tanggal pengganti); konfirmasi tertulis Finance masih diminta Supervisor.
- Penerimaan dengan selisih kas diblokir (belum ada penyelesaian selisih); transfer (verifikasi finance) dan giro belum ada; jurnal kas/bank dipilih eksplisit oleh accounting (pemetaan jurnal per metode menunggu konfirmasi akuntan [BU]).
- Belum ada UI/wizard accounting; `collection_v2` tetap OFF.

### K39 — Verifikasi transfer (BE-20e 3/n): bukti dan cakupan tertunda

- `verify_transfer(reference, amount)` (grup `group_ar_finance`): nominal mutasi harus sama dengan total penerimaan (selisih = tolak penerimaan); satu mutasi (company + referensi tanpa beda huruf) hanya untuk satu penerimaan `finance_verified`/`accounting_validated` (indeks unik parsial). Accounting memposting transfer ke jurnal **bank** (tunai tetap boleh jurnal kas atau bank, perilaku #214 dipulihkan dan diuji); verifikator tidak boleh sekaligus accounting atas penerimaan yang sama.
- Tes dua transaksi ada untuk dua SJP berbeda dengan mutasi sama (satu verifikasi tersimpan; yang kalah tetap `posted` tanpa metadata, klaim terlindungi). Verifikasi vs tolak pada penerimaan yang sama terbukti untuk kedua urutan (menang tolak: tanpa metadata; menang verifikasi: tolak melepas proteksi dan mutasi). Pencocokan mutasi rekening otomatis/impor mutasi, rekening perusahaan terdaftar (tujuan transfer), dan UI finance belum ada. Pemilihan jurnal bank oleh accounting tetap eksplisit (pemetaan menunggu akuntan [BU]).
