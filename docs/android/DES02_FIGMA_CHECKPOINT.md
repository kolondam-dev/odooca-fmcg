# DES-02 / D01 · Checkpoint fidelity offline · 25 Desember 2026

[F] Design menerima mandat tunggal dari Dot. Lead menentukan prioritas dan penerimaan. Dev menangani kode. Basis Design ef604a5, arahan ee863e0, pembanding Screens B 244c32f, main teramati 1d7cf19. Tidak ada merge. Strategi ini menggantikan arah Penpot editable pada checkpoint lama. Penpot dibekukan, Figma menjadi target native. Tidak ada perubahan editor atau kontrak.

## Bukti sumber

Kedua arsip privat lulus CRC dan SHA-256.

- ODOOCA-Penpot-Screens-B-with-library.penpot (Field Apps 366, Screens B 139) · 318e26a99990aa41801c0fe3dc0716a174dd215d73c7aec3c88eca1611b405fa
- ODOOCA-Figma-Native-Migration-Staged-Kit.zip · ce966f42eb3cd6a3ef0d8edf7f5421355b903e3af4aec98924a61dc5d59cbc03

[F] Untuk setiap root layar dalam ledger, telusuri anak secara rekursif dan bandingkan himpunan ID dengan sourceShapeIds. Seluruh 76 cocok dan berukuran 390×844. Enam berkas grup cocok ukuran manifest, 27 tahap individual. Keenam objek interaksi pilot cocok dengan sumber. Hasil ini menguji struktur sumber saja.

| Sumber | Target native dan Compose | Bukti atau HOLD |
|---|---|---|
| 128 token termasuk 36 alias, 28 warna, 22 teks | Variabel dan style lokal → alias tema Compose | Periksa tipe, target alias, nilai dan binding tiap layer secara terpisah. Inter 400/500/600/700, baseline dan line height harus terbukti. |
| ProductCard 358×236, dua tier | Instance B2 eksplisit, 106×22 | Master lama 78×18, instance layar 96×18. Pertahankan nilai 0 dan 84. |
| ProductCard 358×288, tiga tier | Instance B3 eksplisit, 156.3×22 | Master lama 112×18, instance layar 128×18. Pertahankan 12, 4 dan 15. |
| 35 Order POS (166 node), 36 Order stok melebihi (168) | Dua frame Workflows, ProductCard linked | Dua badge per layar ditambah satu per master = enam lokasi. Anchor (0,46) pada Title 230×64. B berakhir di 68, melewati batas 4 px di keenam lokasi. Belum bukti clipping. |
| Banner 35 → 36 dan Back | Navigate slide in left 320 ms ease-out tanpa preserve scroll, lalu Previous | Tunda navigasi ke 40 serta overlay 37/38/39 sampai target terbaca. Verifikasi scrim 0.52 satu kali, dismiss, animasi, Back dan fokus. |

[F] Menurut handover, set StockQuantityBadge telah disetujui A compact, B labeled default, C strip × 2/3 tier. Pertahankan ikon semantik, override label dan jumlah serta arsip. Jangan membuat ulang. #225 d808329 masih draft untuk mapper dan komponen, belum integrasi layar. [BU] Dev dan Lead memeriksa ulang CI data setelah 429.

[BU] Readback native tertahan kuota. Tidak ada klaim migrasi pilot. Mock mencatat 34 linked instances dan 172 HOLD: group 7, path bounds 15, geometry 15, transform 38, token binding 22, clipping 35, layout 34, badge 6. Periksa screenshot dan parent bounds per state. B3 override 162.3 pada slot uji 160 melebihi 2.3 px. Jangan ganti ke A otomatis atau menggeser layout. Minta keputusan Franky bila perlu reflow. Pertahankan 14 override lama sebagai pembanding dan semantik PODOutcome 53–55.

## D01 · Matriks pemeriksaan wajib

Kode baris merujuk [D01-r1](DES01_D01_CHECKPOINT.md) untuk role, masuk/keluar, Back dan R/B/DS. Nomor layar adalah pembanding terdekat. Setiap baris masih HOLD untuk bukti native. Kolom terakhir adalah tes yang harus dijalankan, bukan perubahan sumber yang disetujui.

| D01 | Acuan | Aksi dan hasil yang diperiksa |
|---|---|---|
| 01a | 01 | Login kosong, invalid dan loading. Fokus galat pertama, cegah submit ganda. |
| 01b | 01/17 | Sesi valid → bootstrap. Jika gagal, retry tanpa membuka hub prematur. |
| 01c | 02 | Bedakan penolakan, offline dan gangguan layanan. Jangan simpan sandi di draf. |
| 01d | 16/72 | Saat 401 tahan kirim, login ulang. Back tidak membuka sesi lama. |
| 01e | 72 + gap | Ganti akun dengan pending. Pastikan akun kedua tidak melihat atau mengirim milik pertama. |
| 02a | 17/20/21 | Tanpa snapshot → progres → siap hanya sesudah validasi scope. |
| 02b | 18/19 | Putus jaringan. Bedakan cache sah dari terkunci, tampilkan jalur coba lagi. |
| 02c | 20 + gap | Ubah hari WITA, owner atau versi dan uji paket rusak. Cegah snapshot salah dipakai. |
| 02d | 24 | PJP kosong sah tetap sukses. Jangan munculkan error sync. |
| 02e | gap | Carry-over harus eksplisit dan disetujui. Jangan substitusi jadwal kemarin. |
| 02f | 26/69 | Extra call atau NOO hanya bila tersedia. Back kembali ke daftar semula. |
| 03a | Outlet/24 | Cari, kosongkan filter, bedakan tiada hasil dan jadwal kosong. Pulihkan posisi daftar. |
| 03b | 29/51 | Hub sesuai role. AR tak tersedia tidak ditampilkan sebagai saldo nol. |
| 03c | gap | Cabut izin outlet. Hentikan aksi dan kembali ke daftar berwenang. |
| 04a | 14 | Tolak atau cabut izin, matikan provider, kembali dari Settings dan cek ulang. |
| 04b | 13/28 | Uji stale, akurasi rendah, radius dan integrity. Ukur ulang, Back menghentikan pengukuran. |
| 04c | 09–12 | Kamera ditolak, pratinjau, retake dan expiry. Back menjaga bukti valid. |
| 04d | 28 | 0/2 dan 1/2 terkunci. 2/2 hanya lanjut bila GPS dan bukti valid. Expiry mengunci kembali. |
| 05a | 61 | Bedakan simpan draf dan enqueue. Offline tidak menghasilkan receipt. |
| 05b | 61 + gap | Tahan dependensi bukti. Uji sending, retry sementara, UUID dan payload identik tanpa duplikasi. |
| 05c | 71/72 | Respons hilang → periksa status sebelum retry. Auth gagal → tahan sampai owner tervalidasi. |
| 05d | ReceiptPanel | accepted perlu bukti server, needs_approval tetap menunggu, rejected tampilkan alasan, forbidden batasi aksi, unknown atau unreadable perlu tinjau. |

[F] 28 memiliki Captured + Empty dan CTA Disabled. Pada 61 banner y=68–128 dan QueueRow mulai 122 (overlap 6 px). Pada 71 klaim belum terbentuk saat timeout tidak membuktikan status server. ReceiptPanel punya enam master tanpa referensi langsung di dua halaman layar. Tahan koreksi visual sampai review. [BU] Lead dan maintainer menetapkan binding dua bukti B02/B09 serta aturan rekonsiliasi B09.

[A] QA Compose untuk 320 dan 360 dp × font 100% dan 200%. Pada setiap kombinasi periksa inset sistem satu kali, judul tetap terbaca, target sementara 48 dp, IME, fokus dan TalkBack. Header 28/61 y=0 h=56, judul y=16–40 dan Back 24×24 px belum membuktikan target Android. Uji dua kartu dengan nol, unknown, angka besar dan satuan SKU panjang. Baca label lengkap sesuai urutan tier, jangan bacakan ikon dua kali. Waktu kejadian HH.mm.ss WITA.

## Serah terima Lead

Mohon prioritaskan gap D01 selama kuota tertahan. Setelah akses pulih, baca ulang file dan master, jalankan foundations → grup 01–02 → gabung hanya ProductCard lengkap → 03–04 → 05–06 pada maksimal satu halaman Workflows → dua reaksi. Simpan peta ID privat, cek binding, render, screenshot dan playback sebelum review Lead. Baca ulang jika tahap gagal. Tunda 74 layar lain dan D02–06 sampai review. Dampak tes runtime nihil.
