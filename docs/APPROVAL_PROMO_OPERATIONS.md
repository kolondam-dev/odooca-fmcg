# Operasional approval, promosi, dan klaim prinsipal

## Pusat Persetujuan

- **Persetujuan Saya → Masuk** menampilkan pengajuan yang menunggu keputusan akun saat ini.
- **Saya Setujui** dan **Saya Tolak** mengambil keputusan yang benar-benar dilakukan oleh akun tersebut. Satu pengajuan dapat muncul di keduanya bila akun yang sama pernah berwenang di tier berbeda.
- **Konfigurasi → Workflow Persetujuan** mengatur nama, kode, proses/dokumen, kondisi nominal atau persen, serta urutan dan penugasan tier. Gunakan pengguna, grup, atau atasan langsung. Kode workflow menghubungkan konfigurasi dengan pemicu yang sudah terpasang di modul proses. Proses baru yang belum memiliki pemicu memerlukan integrasi backend.
- **Terapkan rentang tier** mengaktifkan batas minimum dan maksimum. Maksimum nol berarti tanpa batas. Tanpa opsi ini, perilaku ambang kumulatif sebelumnya tetap berlaku. Untuk proses yang sudah mewajibkan approval, ketiadaan tier yang berlaku menghasilkan pesan konfigurasi.
- **Hanya approver tier yang ditugaskan** mencegah owner mendahului tier dan pemohon menyetujui sendiri. Untuk penugasan berdasarkan grup, gunakan anggota langsung grup tier. Atasan langsung ditentukan dari karyawan unik pemohon di perusahaan terkait.
- **Berhenti pada penolakan pertama** adalah default. **Teruskan penolakan ke tier berikutnya** menyimpan keputusan penolakan dan menjadikan keputusan tier terakhir sebagai hasil final. Opsi kedua memerlukan minimal dua tier yang berlaku dan mengaktifkan pembatasan approver. Mengubah konfigurasi berlaku untuk pengajuan baru. Aturan khusus koreksi absensi tetap mengikuti proses HR yang sudah terpasang.

### Registrasi callback dokumen

Modul server memperluas `_approval_callback_models()` bersama pemicu dari dokumen dan tes keputusan. Registrasi bawaan mencakup `new_sku` untuk produk, `partner_credit_limit` untuk mitra, serta `discount_below_hpp`, `promo_program_usage` dan `tactical_discount` untuk pesanan. Kode lain tidak memanggil callback dokumen melalui jalur ini. Pasangan terdaftar yang modelnya berbeda dari konfigurasi atau pengajuan menimbulkan kesalahan. Kode disimpan saat kategori dipilih. Nama tampilan boleh berubah. Ketidakcocokan kode, identitas kategori atau model proses terdaftar menghentikan keputusan. Pulihkan konfigurasi lalu muat ulang tier aktif.

Android dan PWA mengikuti hasil server. Pada perintah pesanan mobile, `needs_approval` menunjukkan antrean dan `accepted` menunjukkan penerimaan perintah. Keduanya tidak memberikan hak keputusan. Verifikasi hasil akhir pada dokumen dan riwayat tier Odoo.

## Sales → Tata Kelola Promosi

- **Monitoring Promosi** menampilkan program, prinsipal, referensi MoU, status, periode, dan transaksi penjualan terkonfirmasi. Jumlah baris SO dan jumlah klaim mencakup semua mata uang. Nominal diskon, potensi klaim, dan klaim selesai pada ringkasan hanya mencakup mata uang program, tanpa konversi. Gunakan kolom dan filter Mata Uang pada detail untuk mencocokkan nominal ringkasan atau melihat transaksi dalam mata uang lain.
- **Proses Klaim Prinsipal** tersedia bagi Sales Manager. Pilih program, perusahaan, mata uang, dan periode WITA. Muat baris SO terkonfirmasi yang memenuhi syarat. Periksa baris yang dipilih, isi referensi pengajuan, dan lampirkan dokumen pendukung (satu berkas atau satu paket).
- Catat pengajuan, keputusan prinsipal, dan penyelesaian. Penyelesaian memerlukan tanggal dan referensi. Nilai klaim dibekukan saat pengajuan. Satu baris SO hanya dapat masuk ke satu klaim efektif. Penolakan membebaskan baris untuk klaim baru sekaligus menyimpan riwayat lama.
- **Laporan Promosi dan Diskon** menyediakan pivot dan detail baris SO berdasarkan tanggal order, program, prinsipal, MoU, dan mata uang. Laporan klaim lama tetap dipakai untuk melihat potensi klaim. Untuk nilai yang benar-benar diajukan atau diselesaikan, gunakan pivot di **Proses Klaim Prinsipal**.

Register mencatat klaim penuh per baris SO terkonfirmasi. Pengiriman paket ke prinsipal, klaim parsial, rekonsiliasi kas, dan jurnal tetap mengikuti proses Finance yang berlaku.

### Pengajuan ulang harga di bawah HPP

Untuk penawaran terbuka, keputusan dan konfirmasi memeriksa pengajuan HPP terbaru yang tidak dibatalkan pada kategori terdaftar. Jika bukti revisi hilang atau komposisi berubah, simpan penawaran dan muat ulang formulir. Gunakan tombol pengajuan HPP untuk membuat pengajuan baru melalui Manajer Cabang dan Direksi. Jika kode kategori tidak cocok, pulihkan konfigurasi resmi terlebih dahulu. Jangan mengisi fingerprint lama dari isi penawaran sekarang. Riwayat lama tetap tersimpan dan pesanan yang sudah dikonfirmasi tidak perlu diajukan ulang.
