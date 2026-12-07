package com.stb.sirabas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R
import com.stb.sirabas.ui.theme.SIRABASTheme
import java.math.BigDecimal
import java.math.BigInteger
import java.text.NumberFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PenjualanHarianUi(
    val tanggal: String,
    val namaHari: String,
    val totalRupiah: BigInteger
)

internal fun buatTrenPenjualan7Hari(
    daftarInvoice: List<InvoicePenjualanUi>,
    tanggalAcuan: Date
): List<PenjualanHarianUi> {
    val formatTanggalApi = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    val formatTanggalTampil = SimpleDateFormat(
        "d MMMM",
        Locale.forLanguageTag("id-ID")
    )
    val formatNamaHari = SimpleDateFormat(
        "EEE",
        Locale.forLanguageTag("id-ID")
    )

    val penjualanPerTanggal = daftarInvoice.mapNotNull { invoice ->
        val tanggal = parseTanggalInvoice(invoice.tanggal) ?: return@mapNotNull null
        formatTanggalApi.format(tanggal) to invoice.total
    }.groupBy(
        keySelector = { it.first },
        valueTransform = { it.second }
    )

    val hariIni = Calendar.getInstance().apply {
        time = tanggalAcuan
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    return (6 downTo 0).map { mundur ->
        val kalenderHari = (hariIni.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -mundur)
        }
        val tanggal = kalenderHari.time
        val kunciTanggal = formatTanggalApi.format(tanggal)
        val total = penjualanPerTanggal[kunciTanggal]
            .orEmpty()
            .fold(BigInteger.ZERO) { jumlah, nilai -> jumlah + nilai }

        PenjualanHarianUi(
            tanggal = formatTanggalTampil.format(tanggal),
            namaHari = formatNamaHari.format(tanggal),
            totalRupiah = total
        )
    }
}

private fun parseTanggalInvoice(teks: String): Date? {
    val teksBersih = teks.trim()
    val tanggalIso = Regex("""^(\d{4}-\d{2}-\d{2})(?:[T ].*)?$""")
        .matchEntire(teksBersih)
        ?.groupValues
        ?.get(1)
    val teksUntukDibaca = tanggalIso ?: teksBersih
    val formatDanLocale = if (tanggalIso != null) {
        listOf("yyyy-MM-dd" to Locale.ROOT)
    } else {
        listOf(
            "d MMMM yyyy" to Locale.forLanguageTag("id-ID"),
            "d MMM yyyy" to Locale.forLanguageTag("id-ID"),
            "d MMMM yyyy" to Locale.ENGLISH,
            "d MMM yyyy" to Locale.ENGLISH
        )
    }

    formatDanLocale.forEach { (pola, locale) ->
        val posisi = ParsePosition(0)
        val tanggal = SimpleDateFormat(pola, locale).apply {
            isLenient = false
        }.parse(teksUntukDibaca, posisi)
        if (tanggal != null && posisi.index == teksUntukDibaca.length) {
            return tanggal
        }
    }
    return null
}

data class ItemPesananUi(
    val produk: ProdukPenjualanUi,
    val jumlah: Int = 0,
    val jumlahKg: Double = 0.0,
    val hargaSatuan: Long = 0L
) {
    val subtotal: java.math.BigDecimal
        get() = if (produk.isHasilSampingPerKg) {
            java.math.BigDecimal.valueOf(hargaSatuan) * java.math.BigDecimal.valueOf(jumlahKg)
        } else {
            java.math.BigDecimal.valueOf(hargaSatuan) * java.math.BigDecimal.valueOf(jumlah.toLong())
        }
}

private const val SEMUA = "Semua"
private const val PRODUKSI = "Hasil produksi"
private const val SAMPING = "Hasil samping"

private fun fotoProdukBeranda(kode: String): Int? = when (kode) {
    "PREMIUM-5" -> R.drawable.premium_5kg
    "PREMIUM-10" -> R.drawable.premium_10kg
    "PREMIUM-25-HIJAU" -> R.drawable.premium_25kg_hijau
    "PREMIUM-25-BIRU" -> R.drawable.premium_25kg_biru
    "MEDIUM-25" -> R.drawable.medium_25kg
    "BERAS-50" -> R.drawable.beras_50kg
    else -> null
}

@Composable
fun BerandaPenjualanScreen(
    namaPetugas: String,
    trenHarian: List<PenjualanHarianUi>,
    hasilProduksi: List<ProdukPenjualanUi>,
    hasilSamping: List<ProdukPenjualanUi>,
    keranjang: List<ItemPesananUi>,
    onTambah: (ProdukPenjualanUi, Int, Long) -> Unit,
    onCheckout: () -> Unit
) {
    var kategori by rememberSaveable { mutableStateOf(SEMUA) }
    val warna = MaterialTheme.colorScheme
    val formatAngka = remember {
        NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = warna.background,
        contentColor = warna.onBackground
    ) {
        Column(modifier = Modifier.imePadding()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SirabasPageHeader(
                        section = "Penjualan",
                        title = "Beranda penjualan",
                        description = "Petugas: $namaPetugas",
                        badge = "Katalog"
                    )
                }

                item {
                    GrafikHarianPenjualan(trenHarian, formatAngka)
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(SEMUA, PRODUKSI, SAMPING).forEach { pilihan ->
                            FilterChip(
                                selected = kategori == pilihan,
                                onClick = { kategori = pilihan },
                                label = { Text(pilihan) }
                            )
                        }
                    }
                }

                val kelompok = listOf(
                    PRODUKSI to hasilProduksi,
                    SAMPING to hasilSamping
                )

                kelompok.forEach { (judul, produkDalamKelompok) ->
                    if (kategori == SEMUA || kategori == judul) {
                        item(key = "judul-$judul") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = judul,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${produkDalamKelompok.size} produk",
                                    color = warna.onSurfaceVariant
                                )
                            }
                        }

                        if (produkDalamKelompok.isEmpty()) {
                            item(key = "kosong-$judul") {
                                Text(
                                    text = "Belum ada produk dalam kategori ini.",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        items(
                            items = produkDalamKelompok,
                            key = { produk -> "$judul-${produk.kode}" }
                        ) { produk ->
                            KartuProdukKatalog(produk, keranjang, onTambah)
                        }
                    }
                }
            }

            if (keranjang.isNotEmpty()) {
                val total = keranjang.fold(BigDecimal.ZERO) { subtotal, item ->
                    subtotal + item.subtotal
                }
                val jumlahJenis = keranjang.distinctBy { it.produk.kode }.size

                Surface(
                    color = warna.surface,
                    contentColor = warna.onSurface,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$jumlahJenis jenis produk",
                                color = warna.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Rp${formatAngka.format(total)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(onClick = onCheckout) {
                            Text("Checkout")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuProdukKatalog(
    produk: ProdukPenjualanUi,
    keranjang: List<ItemPesananUi>,
    onTambah: (ProdukPenjualanUi, Int, Long) -> Unit
) {
    val produkDenganFoto = produk.copy(
        fotoRes = produk.fotoRes ?: fotoProdukBeranda(produk.kode)
    )

    KartuProdukPenjualan(
        produk = produkDenganFoto,
        onTambah = { prod, jumlah, harga ->
            onTambah(prod, jumlah, harga)
        }
    )
}

@Composable
private fun GrafikHarianPenjualan(
    data: List<PenjualanHarianUi>,
    formatAngka: NumberFormat
) {
    val warna = MaterialTheme.colorScheme
    val totalMinggu = data.fold(BigInteger.ZERO) { total, hari ->
        total + hari.totalRupiah
    }
    val nilaiTertinggi = data.maxOfOrNull { it.totalRupiah }
        ?.coerceAtLeast(BigInteger.ONE)
        ?: BigInteger.ONE
    var hariTerpilih by remember(data) {
        mutableIntStateOf(
            data.indexOfLast { it.totalRupiah.signum() > 0 }.coerceAtLeast(0)
        )
    }
    val detailHari = data.getOrNull(hariTerpilih)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = warna.surface,
        contentColor = warna.onSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, warna.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Penjualan harian",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total · 7 hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = warna.onSurfaceVariant
                    )
                    Text(
                        text = "Rp${formatAngka.format(totalMinggu)}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                if (detailHari != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${detailHari.namaHari}, ${detailHari.tanggal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = warna.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "Rp${formatAngka.format(detailHari.totalRupiah)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            if (totalMinggu.signum() == 0) {
                Text(
                    text = "Belum ada transaksi dalam 7 hari terakhir.",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .semantics {
                            val pilihan = detailHari
                            contentDescription = if (pilihan == null) {
                                "Grafik penjualan tujuh hari"
                            } else {
                                "Grafik penjualan tujuh hari. " +
                                    "${pilihan.namaHari}, ${pilihan.tanggal}: " +
                                    "Rp${formatAngka.format(pilihan.totalRupiah)}"
                            }
                        }
                ) {
                    val paddingSamping = 12.dp.toPx()
                    val batasAtas = 8.dp.toPx()
                    val batasBawah = size.height - 8.dp.toPx()
                    val tinggiGrafik = (batasBawah - batasAtas).coerceAtLeast(1f)
                    val lebarGrafik =
                        (size.width - paddingSamping * 2).coerceAtLeast(1f)

                    (0..3).forEach { langkah ->
                        val y = batasAtas + tinggiGrafik * langkah / 3f
                        drawLine(
                            color = warna.outlineVariant.copy(alpha = 0.55f),
                            start = Offset(paddingSamping, y),
                            end = Offset(size.width - paddingSamping, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val titik = data.mapIndexed { index, hari ->
                        val x = if (data.lastIndex > 0) {
                            paddingSamping +
                                lebarGrafik * index / data.lastIndex
                        } else {
                            size.width / 2f
                        }
                        val proporsi = (
                            hari.totalRupiah.toDouble() /
                                nilaiTertinggi.toDouble()
                        ).toFloat().coerceIn(0f, 1f)
                        Offset(x, batasBawah - tinggiGrafik * proporsi)
                    }

                    if (titik.size > 1) {
                        val garis = Path().apply {
                            moveTo(titik.first().x, titik.first().y)
                            titik.drop(1).forEach { posisi ->
                                lineTo(posisi.x, posisi.y)
                            }
                        }
                        drawPath(
                            path = garis,
                            color = warna.primary,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    titik.forEachIndexed { index, posisi ->
                        val dipilih = index == hariTerpilih
                        drawCircle(
                            color = if (dipilih) warna.primary else
                                warna.primary.copy(alpha = 0.62f),
                            radius = if (dipilih) 5.dp.toPx() else 3.dp.toPx(),
                            center = posisi
                        )
                        if (dipilih) {
                            drawCircle(
                                color = warna.surface,
                                radius = 2.dp.toPx(),
                                center = posisi
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    data.forEachIndexed { index, hari ->
                        val terpilih = index == hariTerpilih

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .selectable(
                                    selected = terpilih,
                                    onClick = { hariTerpilih = index },
                                    role = Role.RadioButton
                                )
                                .semantics {
                                    contentDescription =
                                        "${hari.namaHari}, ${hari.tanggal}, " +
                                                "Rp${formatAngka.format(hari.totalRupiah)}"
                                }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = hari.namaHari,
                                color = warna.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Text(
                                text = hari.tanggal.substringBefore(" "),
                                color = warna.onSurface,
                                fontSize = 11.sp,
                                fontWeight = if (terpilih) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BerandaPenjualanPreview() {
    SIRABASTheme {
        BerandaPenjualanScreen(
            namaPetugas = "Rina",
            trenHarian = listOf(
                PenjualanHarianUi("10 November", "Sen", BigInteger.valueOf(750_000L)),
                PenjualanHarianUi("11 November", "Sel", BigInteger.valueOf(950_000L))
            ),
            hasilProduksi = listOf(
                ProdukPenjualanUi(
                    kode = "PREMIUM-5", nama = "Beras Premium", kemasan = "5 kg",
                    satuanJual = "karung", jenisProduk = "premium", stokTersedia = 20, hargaKatalog = 75_000L
                )
            ),
            hasilSamping = listOf(
                ProdukPenjualanUi(
                    kode = "SAMPING-REJECT", nama = "Reject", kemasan = "Curah",
                    satuanJual = "kg", jenisProduk = "hasil_samping", stokKg = 50.0, hargaKatalog = 3_000L
                )
            ),
            keranjang = emptyList(),
            onTambah = { _, _, _ -> },
            onCheckout = {}
        )
    }
}