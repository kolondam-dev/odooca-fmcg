# Pilot Compose 35/36

`ProductCard.kt` berada di `core/designsystem/src/main` dan ikut dikompilasi untuk produksi. Hanya fixture debug yang memanggilnya. Activity dan manifest pilot terbatas pada debug. MainActivity dan navigasi produksi tidak berubah.

Dari direktori android jalankan `bash gradlew :app:installDebug` pada perangkat uji khusus yang kosong tanpa aplikasi kerja (application ID sama). Jalankan `adb shell am start -S -n com.kolondam.odooca.field/.PenpotPilotActivity --es badge B --ez unknown false`. Pilihan eksplisit A, B dan C mendukung dua atau tiga tier. Default B. Unknown mengubah data stok sintetis. Harga dan banner tetap sesuai contoh.

Jalankan `bash gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.kolondam.odooca.field.PenpotPilotTest`. Periksa hasil di filesDir debug. Ukur batas badge, clipping, area sentuh dan urutan TalkBack sebelum acceptance.

`referenceGeometry` gagal bila area konten bukan 390×844 px pada mdpi dan font 100%. Jalankan tes interaksi dan slot terpisah untuk ukuran lain. `pairedSlots` membandingkan stok identik dalam slot netral dan kartu, termasuk label panjang, nol dan unknown. Periksa bounds dan semantics sebelum menyimpulkan penyebab clipping.
