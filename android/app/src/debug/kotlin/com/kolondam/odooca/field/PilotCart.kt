package com.kolondam.odooca.field

// Synthetic prequoted examples. No pricing, persistence or submission.
internal data class PilotRow(val sku: String, val product: String, val quantity: String, val price: String)

internal enum class PilotCart(
    val rows: List<PilotRow>,
    val subtotal: String,
    val lineDiscount: String,
    val afterLines: String,
    val footerDiscount: String,
    val total: String,
    val status: String,
) {
    A(
        listOf(
            PilotRow("MYR-RMA-01", "Roma Kelapa 300g", "10 krt", "Rp 2.550.000"),
            PilotRow("MYR-BNG-02", "Benn-Beng Reguler 20g", "4 krt 2 pak", "Rp 1.700.000"),
            PilotRow("MYR-TRB-01", "Torabikka Duo 25g", "6 krt 6 pak", "Rp 1.100.385"),
        ),
        "Rp 5.420.000", "Rp 69.615", "Rp 5.350.385", "Rp 50.000", "Rp 5.300.385",
        "Menunggu approval: tactical discount, limit kredit",
    ),
    B(
        listOf(
            PilotRow("MYR-BNG-02", "Benn-Beng Reguler 20g", "2 krt 1 pak", "Rp 850.000"),
            PilotRow("MYR-RMA-01", "Roma Kelapa 300g", "3 krt", "Rp 765.000"),
        ),
        "Rp 1.615.000", "Rp 15.000", "Rp 1.600.000", "Rp 25.000", "Rp 1.575.000",
        "Menunggu approval: tactical discount",
    ),
}
