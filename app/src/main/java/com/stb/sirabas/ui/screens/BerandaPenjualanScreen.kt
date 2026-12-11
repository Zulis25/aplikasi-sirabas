
package com.stb.sirabas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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

// =====================================================
// MODEL GRAFIK PENJUALAN HARIAN
// =====================================================

data class PenjualanHarianUi(
    val tanggal: String,
    val namaHari: String,
    val totalRupiah: BigInteger,
    val totalDibayar: BigInteger = BigInteger.ZERO,
    val totalPiutang: BigInteger = BigInteger.ZERO
)

// =====================================================
// MEMBUAT DATA GRAFIK 7 HARI DARI INVOICE
// =====================================================

internal fun buatTrenPenjualan7Hari(
    daftarInvoice: List<InvoicePenjualanUi>,
    tanggalAcuan: Date
): List<PenjualanHarianUi> {

    val formatTanggalApi = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.ROOT
    )

    val formatTanggalTampil = SimpleDateFormat(
        "d MMMM",
        Locale.forLanguageTag("id-ID")
    )

    val formatNamaHari = SimpleDateFormat(
        "EEE",
        Locale.forLanguageTag("id-ID")
    )

    val invoicePerTanggal = daftarInvoice.mapNotNull { invoice ->

        val tanggal = parseTanggalInvoice(invoice.tanggal)
            ?: return@mapNotNull null

        formatTanggalApi.format(tanggal) to invoice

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

        val invoiceHariIni = invoicePerTanggal[kunciTanggal]
            .orEmpty()

        val totalPenjualan = invoiceHariIni.fold(
            BigInteger.ZERO
        ) { jumlah, invoice ->
            jumlah + invoice.total
        }

        val totalDibayar = invoiceHariIni.filter { it.lunas }.fold(
            BigInteger.ZERO
        ) { jumlah, invoice ->
            jumlah + invoice.total
        }

        val totalPiutang = invoiceHariIni.fold(
            BigInteger.ZERO
        ) { jumlah, invoice ->
            jumlah + invoice.sisaPiutang
        }

        PenjualanHarianUi(
            tanggal = formatTanggalTampil.format(tanggal),
            namaHari = formatNamaHari.format(tanggal),
            totalRupiah = totalPenjualan,
            totalDibayar = totalDibayar,
            totalPiutang = totalPiutang
        )
    }
}

// =====================================================
// PARSE TANGGAL INVOICE
// =====================================================

private fun parseTanggalInvoice(teks: String): Date? {

    val teksBersih = teks.trim()

    val tanggalIso = Regex(
        """^(\d{4}-\d{2}-\d{2})(?:[T ].*)?$"""
    )
        .matchEntire(teksBersih)
        ?.groupValues
        ?.get(1)

    val teksUntukDibaca = tanggalIso ?: teksBersih

    val formatDanLocale = if (tanggalIso != null) {

        listOf(
            "yyyy-MM-dd" to Locale.ROOT
        )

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

        val tanggal = SimpleDateFormat(
            pola,
            locale
        ).apply {
            isLenient = false
        }.parse(teksUntukDibaca, posisi)

        if (
            tanggal != null &&
            posisi.index == teksUntukDibaca.length
        ) {
            return tanggal
        }
    }

    return null
}

// =====================================================
// MODEL ITEM PESANAN
// =====================================================

data class ItemPesananUi(
    val produk: ProdukPenjualanUi,
    val jumlah: Int = 0,
    val jumlahKg: Double = 0.0,
    val hargaSatuan: Long = 0L,
    val subtotalTersimpan: Long? = null
) {

    val subtotal: BigDecimal
        get() = subtotalTersimpan?.toBigDecimal() ?: if (produk.isHasilSampingPerKg) {

            BigDecimal.valueOf(hargaSatuan) *
                    BigDecimal.valueOf(jumlahKg)

        } else {

            BigDecimal.valueOf(hargaSatuan) *
                    BigDecimal.valueOf(jumlah.toLong())
        }
}

// =====================================================
// KATEGORI PRODUK
// =====================================================

private const val SEMUA = "Semua"
private const val PRODUKSI = "Hasil produksi"
private const val SAMPING = "Hasil samping"

// =====================================================
// FOTO PRODUK
// =====================================================

private fun fotoProdukBeranda(kode: String): Int? = when (kode) {

    "PREMIUM-5" -> R.drawable.premium_5kg
    "PREMIUM-10" -> R.drawable.premium_10kg
    "PREMIUM-25-HIJAU" -> R.drawable.premium_25kg_hijau
    "PREMIUM-25-BIRU" -> R.drawable.premium_25kg_biru
    "MEDIUM-25" -> R.drawable.medium_25kg
    "BERAS-50" -> R.drawable.beras_50kg

    else -> null
}

// =====================================================
// BERANDA PENJUALAN
// =====================================================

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

    var kategori by rememberSaveable {
        mutableStateOf(SEMUA)
    }

    val warna = MaterialTheme.colorScheme

    val formatAngka = remember {
        NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("id-ID")
        )
    }

    val listState = rememberLazyListState()

    val targetAktif = LocalPanduanTargetAktif.current.value

    LaunchedEffect(targetAktif) {

        val indeksTujuan = when (targetAktif) {

            "beranda-header" -> 0
            "beranda-grafik" -> 1
            "beranda-filter-kategori" -> 2
            "beranda-katalog" -> 3

            else -> -1
        }

        if (indeksTujuan >= 0) {
            listState.animateScrollToItem(indeksTujuan)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = warna.background,
        contentColor = warna.onBackground
    ) {

        Column(
            modifier = Modifier.imePadding()
        ) {

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // FITUR 1: HEADER BERANDA

                item(key = "beranda-header") {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .panduanTarget("beranda-header")
                    ) {

                        SirabasPageHeader(
                            section = "Penjualan",
                            title = "Beranda penjualan",
                            description = "Petugas: $namaPetugas",
                            badge = "Katalog"
                        )
                    }
                }

                // FITUR 2: GRAFIK PENJUALAN

                item(key = "beranda-grafik") {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .panduanTarget("beranda-grafik")
                    ) {

                        GrafikHarianPenjualan(
                            data = trenHarian,
                            formatAngka = formatAngka
                        )
                    }
                }

                // FITUR 3: FILTER KATEGORI

                item(key = "beranda-filter-kategori") {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(
                                rememberScrollState()
                            )
                            .panduanTarget("beranda-filter-kategori"),

                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        listOf(
                            SEMUA,
                            PRODUKSI,
                            SAMPING
                        ).forEach { pilihan ->

                            FilterChip(
                                selected = kategori == pilihan,
                                onClick = {
                                    kategori = pilihan
                                },
                                label = {
                                    Text(pilihan)
                                }
                            )
                        }
                    }
                }

                // FITUR 4: KATALOG PRODUK

                item(key = "katalog-produk") {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .panduanTarget("beranda-katalog"),

                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        val kelompok = listOf(
                            PRODUKSI to hasilProduksi,
                            SAMPING to hasilSamping
                        )

                        kelompok.forEach { (judul, produkDalamKelompok) ->

                            if (
                                kategori == SEMUA ||
                                kategori == judul
                            ) {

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

                                if (produkDalamKelompok.isEmpty()) {

                                    Text(
                                        text = "Belum ada produk dalam kategori ini.",
                                        color = warna.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                } else {

                                    produkDalamKelompok.forEach { produk ->

                                        KartuProdukKatalog(
                                            produk = produk,
                                            keranjang = keranjang,
                                            onTambah = onTambah
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FITUR 5: KERANJANG DAN CHECKOUT

            val total = keranjang.fold(
                BigDecimal.ZERO
            ) { subtotal, item ->

                subtotal + item.subtotal
            }

            val jumlahJenis = keranjang
                .distinctBy { it.produk.kode }
                .size

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTarget("beranda-keranjang"),

                color = warna.surface,
                contentColor = warna.onSurface,
                shadowElevation = 4.dp
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = if (keranjang.isEmpty()) {
                                "Keranjang masih kosong"
                            } else {
                                "$jumlahJenis jenis produk"
                            },

                            color = warna.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = "Rp${formatAngka.format(total)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onCheckout,
                        enabled = keranjang.isNotEmpty()
                    ) {
                        Text("Checkout")
                    }
                }
            }
        }
    }
}

// =====================================================
// KARTU PRODUK
// =====================================================

@Composable
private fun KartuProdukKatalog(
    produk: ProdukPenjualanUi,
    keranjang: List<ItemPesananUi>,
    onTambah: (ProdukPenjualanUi, Int, Long) -> Unit
) {

    val produkDenganFoto = produk.copy(
        fotoRes = produk.fotoRes
            ?: fotoProdukBeranda(produk.kode)
    )

    KartuProdukPenjualan(
        produk = produkDenganFoto,
        onTambah = { prod, jumlah, harga ->
            onTambah(prod, jumlah, harga)
        }
    )
}

// =====================================================
// GRAFIK HARIAN PENJUALAN
// =====================================================

@Composable
private fun GrafikHarianPenjualan(
    data: List<PenjualanHarianUi>,
    formatAngka: NumberFormat
) {

    val warna = MaterialTheme.colorScheme

    // TOTAL PENJUALAN 7 HARI

    val totalMinggu = data.fold(
        BigInteger.ZERO
    ) { total, hari ->
        total + hari.totalRupiah
    }

    // TOTAL PEMBAYARAN 7 HARI

    val totalDibayarMinggu = data.fold(
        BigInteger.ZERO
    ) { total, hari ->
        total + hari.totalDibayar
    }

    // TOTAL PIUTANG 7 HARI

    val totalPiutangMinggu = data.fold(
        BigInteger.ZERO
    ) { total, hari ->
        total + hari.totalPiutang
    }

    // NILAI TERTINGGI GRAFIK

    val nilaiTertinggi = data
        .flatMap {
            listOf(
                it.totalRupiah,
                it.totalDibayar,
                it.totalPiutang
            )
        }
        .maxOrNull()
        ?.max(BigInteger.ONE)
        ?: BigInteger.ONE

    // HARI TERPILIH

    var hariTerpilih by remember(data) {

        mutableIntStateOf(
            data.indexOfLast {
                it.totalRupiah.signum() > 0 ||
                        it.totalDibayar.signum() > 0 ||
                        it.totalPiutang.signum() > 0
            }.coerceAtLeast(0)
        )
    }

    val detailHari = data.getOrNull(hariTerpilih)

    // WARNA GRAFIK

    val warnaPenjualan = warna.outline
    val warnaPembayaran = warna.primary
    val warnaPiutang = warna.tertiary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = warna.surface,
        contentColor = warna.onSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            warna.outlineVariant
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // JUDUL

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = "Grafik penjualan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Total invoice, invoice lunas, dan sisa piutang selama 7 hari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = warna.onSurfaceVariant
                )
            }

            // RINGKASAN TOTAL

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Text(
                    text = "Ringkasan 7 hari",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                BarisNilaiGrafik(
                    judul = "Total penjualan",
                    nilai = totalMinggu,
                    warna = warnaPenjualan,
                    formatAngka = formatAngka
                )

                BarisNilaiGrafik(
                    judul = "Invoice lunas",
                    nilai = totalDibayarMinggu,
                    warna = warnaPembayaran,
                    formatAngka = formatAngka
                )

                BarisNilaiGrafik(
                    judul = "Sisa piutang",
                    nilai = totalPiutangMinggu,
                    warna = warnaPiutang,
                    formatAngka = formatAngka
                )
            }

            HorizontalDivider(
                color = warna.outlineVariant
            )

            // DETAIL HARI TERPILIH

            if (detailHari != null) {

                Text(
                    text = "Detail ${detailHari.namaHari}, ${detailHari.tanggal}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {

                    BarisNilaiGrafik(
                        judul = "Penjualan",
                        nilai = detailHari.totalRupiah,
                        warna = warnaPenjualan,
                        formatAngka = formatAngka
                    )

                    BarisNilaiGrafik(
                        judul = "Invoice lunas",
                        nilai = detailHari.totalDibayar,
                        warna = warnaPembayaran,
                        formatAngka = formatAngka
                    )

                    BarisNilaiGrafik(
                        judul = "Piutang",
                        nilai = detailHari.totalPiutang,
                        warna = warnaPiutang,
                        formatAngka = formatAngka
                    )
                }
            }

            // GRAFIK GARIS

            val adaData = data.any {
                it.totalRupiah.signum() > 0 ||
                        it.totalDibayar.signum() > 0 ||
                        it.totalPiutang.signum() > 0
            }

            if (!adaData) {

                Text(
                    text = "Belum ada transaksi dalam 7 hari terakhir.",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )

            } else {

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .semantics {

                            contentDescription =
                                "Grafik penjualan, invoice lunas, dan piutang selama tujuh hari."
                        }
                ) {

                    val paddingSamping = 12.dp.toPx()
                    val batasAtas = 10.dp.toPx()
                    val batasBawah = size.height - 10.dp.toPx()

                    val tinggiGrafik = (
                            batasBawah - batasAtas
                            ).coerceAtLeast(1f)

                    val lebarGrafik = (
                            size.width - paddingSamping * 2
                            ).coerceAtLeast(1f)

                    val nilaiMaksDouble = nilaiTertinggi
                        .toDouble()
                        .coerceAtLeast(1.0)

                    // GARIS GRID

                    (0..3).forEach { langkah ->

                        val y = batasAtas +
                                tinggiGrafik * langkah / 3f

                        drawLine(
                            color = warna.outlineVariant.copy(
                                alpha = 0.65f
                            ),
                            start = Offset(
                                paddingSamping,
                                y
                            ),
                            end = Offset(
                                size.width - paddingSamping,
                                y
                            ),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // FUNGSI MENGGAMBAR GARIS

                    fun gambarSeri(
                        ambilNilai: (PenjualanHarianUi) -> BigInteger,
                        warnaGaris: Color
                    ) {

                        val titik = data.mapIndexed { index, hari ->

                            val x = if (data.lastIndex > 0) {

                                paddingSamping +
                                        lebarGrafik *
                                        index / data.lastIndex

                            } else {
                                size.width / 2f
                            }

                            val proporsi = (
                                    ambilNilai(hari).toDouble() /
                                            nilaiMaksDouble
                                    ).toFloat().coerceIn(0f, 1f)

                            Offset(
                                x = x,
                                y = batasBawah -
                                        tinggiGrafik * proporsi
                            )
                        }

                        if (titik.size > 1) {

                            val garis = Path().apply {

                                moveTo(
                                    titik.first().x,
                                    titik.first().y
                                )

                                titik.drop(1).forEach { posisi ->
                                    lineTo(posisi.x, posisi.y)
                                }
                            }

                            drawPath(
                                path = garis,
                                color = warnaGaris,
                                style = Stroke(
                                    width = 2.8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )
                        }

                        titik.forEachIndexed { index, posisi ->

                            val dipilih = index == hariTerpilih

                            drawCircle(
                                color = warnaGaris,
                                radius = if (dipilih) {
                                    5.dp.toPx()
                                } else {
                                    3.dp.toPx()
                                },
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

                    // GARIS PENJUALAN

                    gambarSeri(
                        ambilNilai = { it.totalRupiah },
                        warnaGaris = warnaPenjualan
                    )

                    // GARIS PEMBAYARAN

                    gambarSeri(
                        ambilNilai = { it.totalDibayar },
                        warnaGaris = warnaPembayaran
                    )

                    // GARIS PIUTANG

                    gambarSeri(
                        ambilNilai = { it.totalPiutang },
                        warnaGaris = warnaPiutang
                    )
                }

                // LEGENDA GRAFIK

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    LegendaGrafik(
                        judul = "Penjualan",
                        warna = warnaPenjualan
                    )

                    LegendaGrafik(
                        judul = "Lunas",
                        warna = warnaPembayaran
                    )

                    LegendaGrafik(
                        judul = "Piutang",
                        warna = warnaPiutang
                    )
                }

                // PILIHAN HARI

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
                                    onClick = {
                                        hariTerpilih = index
                                    },
                                    role = Role.RadioButton
                                )
                                .semantics {

                                    contentDescription =
                                        "${hari.namaHari}, ${hari.tanggal}, " +
                                                "penjualan Rp${formatAngka.format(hari.totalRupiah)}, " +
                                                "lunas Rp${formatAngka.format(hari.totalDibayar)}, " +
                                                "piutang Rp${formatAngka.format(hari.totalPiutang)}"
                                }
                                .padding(vertical = 4.dp),

                            horizontalAlignment = Alignment.CenterHorizontally,

                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {

                            Text(
                                text = hari.namaHari,
                                color = if (terpilih) {
                                    warna.primary
                                } else {
                                    warna.onSurfaceVariant
                                },
                                fontSize = 10.sp,
                                fontWeight = if (terpilih) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                maxLines = 1
                            )

                            Text(
                                text = hari.tanggal.substringBefore(" "),
                                color = warna.onSurface,
                                fontSize = 11.sp,
                                fontWeight = if (terpilih) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // KETERANGAN

            Text(
                text = "Dikelompokkan menurut tanggal invoice. Lunas menunjukkan nilai invoice yang sudah lunas. Piutang menunjukkan sisa tagihan setelah cicilan.",
                color = warna.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// =====================================================
// BARIS RINGKASAN GRAFIK
// =====================================================

@Composable
private fun BarisNilaiGrafik(
    judul: String,
    nilai: BigInteger,
    warna: Color,
    formatAngka: NumberFormat
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .background(
                    color = warna,
                    shape = RoundedCornerShape(50)
                )
        )

        Text(
            text = judul,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Rp${formatAngka.format(nilai)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// =====================================================
// LEGENDA GRAFIK
// =====================================================

@Composable
private fun LegendaGrafik(
    judul: String,
    warna: Color
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .background(
                    color = warna,
                    shape = RoundedCornerShape(50)
                )
        )

        Text(
            text = judul,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// =====================================================
// PREVIEW
// =====================================================

@Preview(
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun BerandaPenjualanPreview() {

    SIRABASTheme {

        BerandaPenjualanScreen(

            namaPetugas = "Rina",

            trenHarian = listOf(

                PenjualanHarianUi(
                    tanggal = "3 Desember",
                    namaHari = "Rab",
                    totalRupiah = BigInteger.valueOf(750_000L),
                    totalDibayar = BigInteger.valueOf(500_000L),
                    totalPiutang = BigInteger.valueOf(250_000L)
                ),

                PenjualanHarianUi(
                    tanggal = "4 Desember",
                    namaHari = "Kam",
                    totalRupiah = BigInteger.valueOf(950_000L),
                    totalDibayar = BigInteger.valueOf(950_000L),
                    totalPiutang = BigInteger.ZERO
                ),

                PenjualanHarianUi(
                    tanggal = "5 Desember",
                    namaHari = "Jum",
                    totalRupiah = BigInteger.valueOf(1_200_000L),
                    totalDibayar = BigInteger.valueOf(700_000L),
                    totalPiutang = BigInteger.valueOf(500_000L)
                ),

                PenjualanHarianUi(
                    tanggal = "6 Desember",
                    namaHari = "Sab",
                    totalRupiah = BigInteger.valueOf(850_000L),
                    totalDibayar = BigInteger.valueOf(600_000L),
                    totalPiutang = BigInteger.valueOf(250_000L)
                ),

                PenjualanHarianUi(
                    tanggal = "7 Desember",
                    namaHari = "Min",
                    totalRupiah = BigInteger.valueOf(1_300_000L),
                    totalDibayar = BigInteger.valueOf(1_300_000L),
                    totalPiutang = BigInteger.ZERO
                )
            ),

            hasilProduksi = listOf(
                ProdukPenjualanUi(
                    kode = "PREMIUM-5",
                    nama = "Beras Premium",
                    kemasan = "5 kg",
                    satuanJual = "karung",
                    jenisProduk = "premium",
                    stokTersedia = 20,
                    hargaKatalog = 75_000L
                )
            ),

            hasilSamping = listOf(
                ProdukPenjualanUi(
                    kode = "SAMPING-REJECT",
                    nama = "Reject",
                    kemasan = "Curah",
                    satuanJual = "kg",
                    jenisProduk = "hasil_samping",
                    stokKg = 50.0,
                    hargaKatalog = 3_000L
                )
            ),

            keranjang = emptyList(),

            onTambah = { _, _, _ -> },

            onCheckout = {}
        )
    }
}
