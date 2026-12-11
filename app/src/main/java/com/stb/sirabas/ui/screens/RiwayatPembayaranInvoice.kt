package com.stb.sirabas.ui.screens

import java.math.BigInteger
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal const val REKENING_BANK = "BRI"
internal const val REKENING_PEMILIK = "PT. SRI TANI BERKAH"
internal const val REKENING_NOMOR = "0224-01-001966-30-0"

internal fun waktuPencatatanPembayaran(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(Date())

internal fun ItemPesananUi.jumlahUntukInvoice(): String =
    if (produk.isHasilSampingPerKg) {
        jumlahKg.toBigDecimal().stripTrailingZeros().toPlainString()
    } else {
        jumlah.toString()
    }

internal data class BarisPembayaranInvoice(
    val keterangan: String,
    val tanggal: String,
    val metode: String,
    val nominal: Long?,
    val waktu: Date? = null,
    val id: Long? = null,
    val sisaSetelahBayar: BigInteger? = null
)

internal fun rincianPembayaranInvoice(
    total: BigInteger,
    jumlahDibayar: Long,
    riwayat: List<PembayaranInvoiceUi>
): List<BarisPembayaranInvoice> {
    if (jumlahDibayar <= 0L) return emptyList()

    val locale = Locale.forLanguageTag("id-ID")
    val catatan = riwayat.filter { it.nominal > 0 }
    val denganWaktu = catatan.map { it to bacaWaktuPembayaran(it.waktu.trim()) }
    val pembayaran = when {
        denganWaktu.all { it.second != null } -> denganWaktu.sortedBy { it.second }.map { it.first }
        catatan.all { it.paymentId != null } -> catatan.sortedBy { it.paymentId }
        else -> catatan
    }
    val totalRinci = pembayaran.fold(BigInteger.ZERO) { jumlah, bayar ->
        jumlah + bayar.nominal.toBigInteger()
    }

    return buildList {
        var saldo = BigInteger.ZERO
        pembayaran.forEachIndexed { index, bayar ->
            val sebelumnya = saldo
            saldo += bayar.nominal.toBigInteger()
            val tanggal = bayar.waktu.trim().takeIf { it.isNotEmpty() }
                ?.let { formatWaktuPembayaran(it, locale) }
                ?: "Tanggal tidak tersedia"
            val label = if (totalRinci == jumlahDibayar.toBigInteger() &&
                sebelumnya < total && saldo >= total
            ) {
                "Pembayaran pelunasan"
            } else {
                "Pembayaran ${index + 1}"
            }
            add(BarisPembayaranInvoice(
                keterangan = label,
                tanggal = tanggal,
                metode = bayar.metode,
                nominal = bayar.nominal,
                waktu = bacaWaktuPembayaran(bayar.waktu.trim()),
                id = bayar.paymentId,
                sisaSetelahBayar = (total - saldo).max(BigInteger.ZERO)
                    .takeIf { totalRinci == jumlahDibayar.toBigInteger() }
            ))
        }
        if (totalRinci < jumlahDibayar.toBigInteger()) {
            add(BarisPembayaranInvoice("Riwayat belum lengkap", "Tanggal tidak tersedia", "", null))
        }
    }
}

internal fun barisRiwayatInvoice(
    total: BigInteger,
    jumlahDibayar: Long,
    riwayat: List<PembayaranInvoiceUi>
): List<Pair<String, String>> {
    val angka = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
    return rincianPembayaranInvoice(total, jumlahDibayar, riwayat).map { baris ->
        val nominal = baris.nominal?.let { " · Rp${angka.format(it)}" }.orEmpty()
        baris.keterangan to (baris.tanggal + nominal)
    }
}

internal fun InvoicePenjualanUi.rincianPembayaran(): List<BarisPembayaranInvoice> =
    rincianPembayaranInvoice(total, jumlahDibayar, riwayatPembayaran)

internal fun formatTanggalPesananInvoice(tanggal: String): String {
    val nilai = tanggal.trim()
    if (nilai.isEmpty()) return "Tanggal tidak tersedia"
    val terbaca = bacaWaktuPembayaran(nilai) ?: return nilai
    return SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(terbaca)
}
