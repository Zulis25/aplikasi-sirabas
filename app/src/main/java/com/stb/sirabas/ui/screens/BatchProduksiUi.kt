package com.stb.sirabas.ui.screens

import java.math.BigDecimal
import java.math.BigInteger

private val polaBeratKemasanLabel = Regex(
    """^(\d+(?:[.,]\d+)?)\s*kg\b""",
    RegexOption.IGNORE_CASE
)
private val polaKodeKarungApi = Regex("""^(.+)-K(\d+)$""")
private val polaKodeKarungLokal = Regex("""^(.+)-P(\d+)-K(\d+)$""")

internal fun jumlahKarungLabel(hasil: HasilUtamaProduksiUi): BigInteger? {
    val beratKemasan = polaBeratKemasanLabel.find(hasil.kemasan.trim())
        ?.groupValues
        ?.get(1)
        ?.replace(',', '.')
        ?.toBigDecimalOrNull()
        ?: return null

    if (beratKemasan.signum() <= 0 || hasil.beratKg.signum() < 0) return null

    return hasil.beratKg.divideToIntegralValue(beratKemasan).toBigInteger()
}

internal fun kodeKarungApi(
    batch: BatchProduksiUi,
    indeksProduk: Int,
    nomorKarungProduk: BigInteger
): String? {
    val hasilUtama = batch.rincian.hasilUtama
    val hasil = hasilUtama.getOrNull(indeksProduk) ?: return null
    if (nomorKarungProduk.signum() <= 0) return null

    val jumlahProduk = jumlahKarungLabel(hasil) ?: return null
    if (nomorKarungProduk > jumlahProduk) return null

    var nomorSebelumnya = BigInteger.ZERO
    for (hasilSebelumnya in hasilUtama.take(indeksProduk)) {
        nomorSebelumnya = nomorSebelumnya.add(
            jumlahKarungLabel(hasilSebelumnya) ?: return null
        )
    }

    val nomorGlobal = nomorSebelumnya.add(nomorKarungProduk)
    return "${batch.kode}-K${nomorGlobal.toString().padStart(4, '0')}"
}

internal fun indeksProdukUntukNomorKarung(
    batch: BatchProduksiUi,
    nomorKarungGlobal: BigInteger
): Int? {
    if (nomorKarungGlobal.signum() <= 0) return null

    var nomorBerikutnya = BigInteger.ONE
    for ((indeks, hasil) in batch.rincian.hasilUtama.withIndex()) {
        val jumlah = jumlahKarungLabel(hasil) ?: return null
        val nomorTerakhir = nomorBerikutnya.add(jumlah).subtract(BigInteger.ONE)
        if (nomorKarungGlobal >= nomorBerikutnya &&
            nomorKarungGlobal <= nomorTerakhir
        ) {
            return indeks
        }
        nomorBerikutnya = nomorBerikutnya.add(jumlah)
    }

    return null
}

internal fun kodeKarungApiDariQr(
    kodeQr: String,
    daftarBatch: List<BatchProduksiUi>
): String? {
    val kode = kodeQr.trim()
    val matchLokal = polaKodeKarungLokal.matchEntire(kode)
    if (matchLokal != null) {
        val (kodeBatch, teksProduk, teksNomor) = matchLokal.destructured
        val batch = daftarBatch.firstOrNull { it.kode == kodeBatch } ?: return null
        val indeksProduk = teksProduk.toIntOrNull()?.minus(1) ?: return null
        val nomorKarungProduk = teksNomor.toBigIntegerOrNull() ?: return null
        return kodeKarungApi(batch, indeksProduk, nomorKarungProduk)
    }

    val matchApi = polaKodeKarungApi.matchEntire(kode) ?: return null
    val (kodeBatch, teksNomor) = matchApi.destructured
    val batch = daftarBatch.firstOrNull { it.kode == kodeBatch } ?: return null
    val nomor = teksNomor.toBigIntegerOrNull() ?: return null
    return kode.takeIf { indeksProdukUntukNomorKarung(batch, nomor) != null }
}

data class BatchProduksiUi(
    val kode: String,
    val tanggal: String,
    val kodeBahan: String,
    val beratInput: BigDecimal,
    val rincian: RincianHasilProduksiUi
) {
    // Dipakai oleh HitungProduksiScreen yang sekarang masih mengirim
    // satu produk utama dan satu hasil samping.
    constructor(
        kode: String,
        tanggal: String,
        kodeBahan: String,
        beratInput: BigDecimal,
        namaUtama: String,
        kemasan: String,
        beratUtama: BigDecimal,
        namaSamping: String,
        beratSamping: BigDecimal
    ) : this(
        kode = kode,
        tanggal = tanggal,
        kodeBahan = kodeBahan,
        beratInput = beratInput,
        rincian = RincianHasilProduksiUi(
            hasilUtama = if (beratUtama.signum() == 0) {
                emptyList()
            } else {
                listOf(
                    HasilUtamaProduksiUi(
                        namaProduk = namaUtama,
                        kemasan = kemasan,
                        beratKg = beratUtama
                    )
                )
            },
            hasilSamping = if (beratSamping.signum() == 0) {
                emptyList()
            } else {
                listOf(
                    HasilSampingProduksiUi(
                        namaProduk = namaSamping,
                        beratKg = beratSamping
                    )
                )
            }
        )
    )

    // Total dihitung dari baris hasil agar ringkasan selalu sesuai.
    val beratUtama: BigDecimal
        get() = rincian.totalUtamaKg

    val beratSamping: BigDecimal
        get() = rincian.totalSampingKg

    val susut: BigDecimal
        get() = beratInput - beratUtama - beratSamping

    // Nama ini masih bisa dibaca oleh layar lama untuk tampilan ringkas.
    // Untuk rincian stok per produk, gunakan setiap baris dalam rincian.
    val namaUtama: String
        get() = rincian.hasilUtama
            .map { it.namaProduk }
            .distinct()
            .joinToString(", ")

    val kemasan: String
        get() = rincian.hasilUtama
            .map { it.kemasan }
            .distinct()
            .joinToString(", ")

    val namaSamping: String
        get() = rincian.hasilSamping
            .map { it.namaProduk }
            .distinct()
            .joinToString(", ")
}

// Satu batch mengurangi lot sebanyak berat bahan yang dipakai.
fun sisaLotKg(
    bahan: BahanBakuUi,
    daftarBatch: List<BatchProduksiUi>
): BigDecimal {
    val sudahDipakai = daftarBatch
        .filter { it.kodeBahan == bahan.kode }
        .fold(BigDecimal.ZERO) { jumlah, batch ->
            jumlah + batch.beratInput
        }

    return BigDecimal.valueOf(bahan.beratKg) - sudahDipakai
}