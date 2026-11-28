# Developer Handoff: Odooca FMCG Field Apps (Penpot → Android Compose)

Dokumen ini memetakan seluruh token desain, komponen, varian, aturan tata letak, spesifikasi motion/haptics, dan inventaris 75 layar dari Penpot (`Odooca-FMCG Field Apps` & `Odooca · Screens B`) ke modul Android Compose (`android/core/designsystem`).

---

## 1. Pemetaan Token Penpot → Android Compose (`Tokens.kt` & `Type.kt`)

### A. Warna (`OdoocaColors`)
| Nama Style Penpot | Hex | Alpha | Symbol Compose (`OdoocaColors`) | Penggunaan |
|:---|:---|:---:|:---|:---|
| `Ink` | `#0B1F4D` | 1.0 | `OdoocaColors.Ink` | Teks utama, angka KPI, ikon aktif |
| `Mute` | `#52647A` | 1.0 | `OdoocaColors.Mute` | Subjudul, label sekunder, placeholder |
| `Line` | `#E6ECF3` | 1.0 | `OdoocaColors.Line` | Pembatas halus, divider vertikal badge |
| `Border` | `#C5D2E0` | 1.0 | `OdoocaColors.Border` | Garis tepi kartu, input field |
| `Canvas` | `#F7F9FC` | 1.0 | `OdoocaColors.Bg` | Latar belakang layar utama |
| `Surface` | `#FFFFFF` | 1.0 | `OdoocaColors.Surface` | Kartu, bottom sheet, input background |
| `Primary` | `#1B5E8C` | 1.0 | `OdoocaColors.Primary` | Tombol CTA utama, aksen interaktif |
| `Nav` | `#001A57` | 1.0 | `OdoocaColors.Nav` | Latar `BottomNavSales` / `BottomNavDelivery` |
| `On Nav` | `#DCE6F5` | 1.0 | `OdoocaColors.NavFg` | Teks/ikon non-aktif pada BottomNav |
| `OK` / `OK Bg` | `#11663F` / `#E7F6ED` | 1.0 | `OdoocaColors.Ok` / `OkBg` | Status sukses, Cocok, Lunas, Valid |
| `Warn` / `Warn Bg` | `#7A4B00` / `#FDF0D5` | 1.0 | `OdoocaColors.Warn` / `WarnBg` | Peringatan, Menunggu, Review |
| `Bad` / `Bad Bg` | `#B42318` / `#FDE8E6` | 1.0 | `OdoocaColors.Bad` / `BadBg` | Error, Overdue, Ditolak, Keluar akun |
| `Info` / `Info Bg` | `#17537E` / `#E5F0F8` | 1.0 | `OdoocaColors.Info` / `InfoBg` | Informasi netral, jumlah SKU, metode |
| `Neutral` / `Neutral Bg` | `#3F5068` / `#EAEFF5` | 1.0 | `OdoocaColors.Neutral` / `NeutralBg` | `StockQuantityBadge`, tag default |
| `Disabled` / `Disabled Fg` | `#E3E8EF` / `#66758A` | 1.0 | `OdoocaColors.Disabled` / `DisabledFg` | Tombol non-aktif (terkunci) |
| `Badge` | `#B45309` | 1.0 | `OdoocaColors.Badge` | `CountBadge` sinkronisasi |
| `Online` | `#1F9D5B` | 1.0 | `OdoocaColors.Online` | Indikator titik status online |
| `Scrim` | `#070B1A` | **0.52** | `Color(0xFF070B1A).copy(alpha = 0.52f)` | Overlay latar belakang Bottom Sheet |
| `Geofence` (`MapPreview`) | `#1B5E8C` | **0.14** | `OdoocaColors.Primary.copy(alpha = 0.14f)` | Lingkaran radius geofence GPS |
| `Area` (`MapPreview`) | `#11663F` | **0.90** | `OdoocaColors.Ok.copy(alpha = 0.90f)` | Area titik presisi GPS |

### B. Spacing, Radius, Ukuran & Tipografi
* **Spacing (`OdoocaSpacing`)**: `S1 = 4.dp`, `S2 = 8.dp`, `S3 = 12.dp`, `S4 = 16.dp`, `S5 = 20.dp`, `S6 = 24.dp`.
* **Radius (`OdoocaRadius`)**: `Sm = 8.dp`, `Md = 10.dp`, `Lg = 14.dp`, `Xl = 20.dp` (BottomSheet top corners), `Pill = 999.dp` (`StatusPill`).
* **Size (`OdoocaSize`)**: `Touch = 44.dp` (target sentuh minimum), `Header = 56.dp`, `Nav = 64.dp`, `ButtonLg = 56.dp`, `ButtonMd = 48.dp`, `ButtonSm = 44.dp`, `Field = 48.dp`.
* **Tipografi (`InterFamily` via `OdoocaTypeSpecs` & `OdoocaTypography`)**:
  * Font wajib: **`Inter`** (`inter_regular.ttf` 400, `inter_medium.ttf` 500, `inter_semibold.ttf` 600, `inter_bold.ttf` 700).
  * `Display` (700, 26sp/34sp), `Heading` (700, 20sp/28sp), `Title` (700, 18sp/24sp), `Input` (400, 16sp/24sp), `BodyStrong` (600, 15sp/22sp), `Body` (400, 15sp/22sp), `Label` (500, 13sp/18sp), `Caption` (400, 13sp/18sp), `Badge` (600, 12sp/16sp).

---

## 2. Aturan Layout & Safe Area
* **Kanvas Referensi**: `390 × 844 dp` (mobile portrait).
* **Safe Area**: Top inset `44.dp` (status bar / notch), Bottom inset `34.dp` (gesture home bar), Padding horizontal standar `16.dp` (`OdoocaSpacing.S4`), lebar konten penuh `358.dp`.
* **Target Sentuh Minimum**: Semua komponen interaktif (`Button`, `ButtonIcon`, `IconButton`, `BottomNav` tab, `ListItem`) wajib memiliki area sentuh minimal `44 × 44 dp` (`OdoocaSize.Touch`).
* **Pinned CTA**: Layar aksi tunggal/ganda meletakkan CTA primer di `y = 768.dp` (tinggi `48.dp`, batas bawah `816.dp`, menyisakan `28.dp` ruang aman bawah).

---

## 3. Spesifikasi Motion & Haptics (B3)

| Interaksi | Implementasi di Penpot (`Screens B`) | Spesifikasi Target Android Compose |
|:---|:---|:---|
| **Navigasi Maju** | `Slide In Left`, `320 ms`, `ease-out` | `slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(320, easing = FastOutSlowInEasing))` |
| **Navigasi Kembali** | `Slide Out Right`, `320 ms`, `ease-out` | `slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(320, easing = FastOutSlowInEasing))` |
| **Perpindahan Tab BottomNav** | `Dissolve`, `200 ms`, `ease-out` | `fadeIn(tween(200)) togetherWith fadeOut(tween(200))` |
| **Bottom Sheet Overlay** | `OpenOverlay` (`bottom-center`), `Slide Up`, `360 ms`, Scrim `0.52`, tutup tap luar | `ModalBottomSheet` dengan `scrimColor = Color(0xFF070B1A).copy(alpha = 0.52f)` dan animasi `360 ms` |
| **Tekan Tombol (Scale)** *(Spec Non-Penpot)* | Tidak didukung langsung oleh Penpot | `graphicsLayer { scaleX = scale; scaleY = scale }` ke `0.97f` selama `100 ms` saat pressed |
| **Haptic Feedback** *(Spec Non-Penpot)* | Tidak didukung Penpot | `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.LongPress)` pada submit SO/POD/Check-in; `TextHandleMove` pada `QuantityStepper` |
| **Swipe Gesture & Counter Roll** *(Spec Non-Penpot)* | Tidak didukung Penpot | `AnimatedContent` vertical slide untuk perubahan angka `Rp` / kuantitas |

---

## 4. Daftar Komponen Utama & Varian
* **`AppHeader`**: 7 varian (`Close+Title`, `Search+ExtraCall`, `Back+Title+Pill`, `Back+Title+Info`, `Back+Title`, `Greeting+Avatar+Sync+CountBadge`, dan `TitleOnly` tanpa tombol back).
* **`Button` & `ButtonIcon`**: Tinggi `56.dp` (`Lg`), `48.dp` (`Md`), `44.dp` (`Sm`); `ButtonIcon` mendukung slot `Glyph` (ikon di kiri label).
* **`StatusPill`**: 10 varian tone (`OK`, `Warn`, `Bad`, `Info`, `Neutral` + varian ukuran/kontras).
* **`ListItem`**: 4 varian (`IconTile+Text+Pill+Chevron`, `IconTile+Text+Chevron`, `IconTile+Text`, dan `IconTile+Text+Pill` tanpa chevron).
* **`ChecklistStep`**: 4 varian (`Pending`, `Active/Current` + Pill, `Done`, dan `Failed` dengan latar `#FDE8E6` + ikon `x` merah).
* **`SegmentedTabs`**: 4 varian (termasuk varian `3-Tab` dan varian `2-Tab` simetris `50%:50%`).
* **`StatCard` & `InfoCard`**: `StatCard` (`358×108`, angka `24sp` + label `13sp`) dipisah dari `InfoCard` (`358×80`, judul + teks informasi).
* **`MapPreview`**: 3 varian (`200.dp` standar ×2 dan `300.dp` tinggi ×1), alpha `Geofence = 0.14`, `Area = 0.90`.
* **`StockQuantityBadge`**: Komponen Multi-UoM 3-segmen (`Karton` / `Pack` / `Eceran`) ukuran kompak `96×18` (`fontSize: 8`, middle-align).
* **Komponen Domain FMCG**: `ProductCard` (2-tier & 3-tier), `QuantityStepper`, `DiscountEditor`, `PaymentMethod`, `InvoiceAllocationRow`, `ManifestRow`, `PODOutcome`, `RecipientSignature`, `FieldCashRequest`, `LeaveRequest`, `CashTripSummary`, `QueueRow`, `ActivityRow`.

---

## 5. Daftar 75 Layar Unik

* **File 1 (`Odooca-FMCG Field Apps` — `04 · Screens`)**:
  - `Screen / 01 Login` – `Screen / 22 Beranda Delivery`, `Screen / 24 Outlet kosong`, `Screen / 26 Extra call` – `Screen / 33 Tanggal janji bayar`, `Screen / Beranda Canvasser`, `Screen / Outlet`, `Screen / Order POS`.
* **File 2 (`Odooca · Screens B` — `04 · Screens B`)**:
  - **Sales & Kunjungan (34–44)**: `34 Display & stok`, `35 Order POS`, `36 Order stok melebihi`, `37 Detail SKU` (sheet), `38 Diskon baris` (sheet), `39 Diskon footer` (sheet), `40 Ringkasan order` (sheet), `41 Order tersimpan`, `42 Selesai kunjungan`, `43 Riwayat pengajuan`, `44 Koreksi order`.
  - **Lapangan & HRIS (45–48)**: `45 Uang lapangan`, `46 Ajukan uang lapangan`, `47 HRIS`, `48 Ajukan cuti`.
  - **Delivery & POD (49–59)**: `49 Delivery · daftar DO`, `50 Detail DO-001`, `51 Hub · Pinaesaan Calaca`, `52 Penagihan COD · DO-001`, `53 Serah terima 100%`, `54 Serah terima sebagian`, `55 Serah terima ditolak`, `56 Tanda tangan penerima`, `57 Biaya operasional toko`, `58 Setor uang ke kasir`, `59 Penutupan trip armada`.
  - **Utilities (60–62)**: `60 Lainnya`, `61 Antrean sinkronisasi`, `62 Riwayat aktivitas`.
  - **Ekspansi Odoo 19 (63–75)**: `63 Order · Minimarket Pelangi` (Strict Credit Block), `64 Dispensasi kredit`, `65 Pratinjau jenjang approval`, `66 Audit approval · SO #042`, `67 Aging piutang toko`, `68 Alokasi pembayaran`, `69 Registrasi toko baru (NOO)`, `70 Status verifikasi NOO`, `71 Resolusi transaksi ambigu`, `72 Sesi kedaluwarsa (401)`, `73 Kuitansi sementara COD`, `74 Rekonsiliasi kas kasir`, `75 Audit log & kriptografi`.
