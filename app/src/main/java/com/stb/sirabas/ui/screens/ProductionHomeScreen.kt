package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.ui.theme.SIRABASTheme
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.clickable

private val polaTanggalProduksi = Regex("""\d{4}-\d{2}-\d{2}""")

internal data class ProduksiHarianUi(
    val tanggal: String,
    val namaHari: String,
    val totalKg: BigDecimal
)

internal fun buatTrenProduksi7Hari(
    daftarBatch: List<BatchProduksiUi>,
    tanggalAcuan: Date
): List<ProduksiHarianUi> {
    val formatApi = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        isLenient = false
    }
    val totalPerTanggal = mutableMapOf<String, BigDecimal>()

    daftarBatch.forEach { batch ->
        val tanggalApi = batch.tanggal.trim().take(10)
        if (!polaTanggalProduksi.matches(tanggalApi)) return@forEach

        val posisi = ParsePosition(0)
        val tanggal = parser.parse(tanggalApi, posisi)
            ?.takeIf { posisi.index == tanggalApi.length }
            ?: return@forEach
        val kunci = formatApi.format(tanggal)
        totalPerTanggal[kunci] =
            (totalPerTanggal[kunci] ?: BigDecimal.ZERO) + batch.beratUtama
    }

    val hariIni = Calendar.getInstance().apply {
        time = tanggalAcuan
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val formatTampil = SimpleDateFormat("d MMMM", Locale.forLanguageTag("id-ID"))
    val formatNamaHari = SimpleDateFormat("EEE", Locale.forLanguageTag("id-ID"))

    return (6 downTo 0).map { mundur ->
        val tanggal = (hariIni.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -mundur)
        }.time
        val kunci = formatApi.format(tanggal)

        ProduksiHarianUi(
            tanggal = formatTampil.format(tanggal),
            namaHari = formatNamaHari.format(tanggal),
            totalKg = totalPerTanggal[kunci] ?: BigDecimal.ZERO
        )
    }
}

data class ProductionHomeUi(
    val namaPetugas: String,
    val tanggal: String,
    val penerimaanHariIniKg: Double,
    val jumlahPenerimaan: Int,
    val stokBahanBakuKg: Double,
    val jumlahTugasLabel: Int,
    val drafPenerimaanKg: Double,
    val pesanan: List<ProductionOrderUi>
)

data class ProductionOrderUi(
    val nomorPesanan: String,
    val namaPelanggan: String,
    val namaProduk: String,
    val beratPerKarungKg: Int,
    val jumlahKarung: Int,
    val kemasan: String = "$beratPerKarungKg kg",
    val tanggalPesanan: String = ""
)

@Composable
fun ProductionHomeScreen(
    data: ProductionHomeUi? = null,
    batchProduksi: List<BatchProduksiUi> = emptyList(),
    hasilPindai: MutableMap<String, KarungDipindaiUi> =
        androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateMapOf<String, KarungDipindaiUi>()
        },
    onBukaTugasLabel: () -> Unit = {},
    onBukaDraf: () -> Unit = {},
    onScanBerhasil: (suspend (String, String) -> Boolean)? = null,
    onPeriksaPengiriman: (NotifikasiPesananProduksiUi) -> Unit = {}
) {
    var bukaDaftarPesanan by rememberSaveable {
        mutableStateOf(false)
    }

    val warna = MaterialTheme.colorScheme

    if (bukaDaftarPesanan && data != null) {
        BackHandler {
            bukaDaftarPesanan = false
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = warna.background,
            contentColor = warna.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                SirabasBackButton(
                    onClick = {
                        bukaDaftarPesanan = false
                    },
                    label = "Beranda Produksi",
                    modifier = Modifier.padding(start = 8.dp)
                )

                HorizontalDivider(
                    color = warna.outlineVariant
                )

                Box(modifier = Modifier.weight(1f)) {
                    PersiapanDenganPemindai(
                        daftarPesanan = data.pesanan
                            .groupBy { it.nomorPesanan }
                            .map { (nomor, daftarProduk) ->
                                val pertama = daftarProduk.first()

                                NotifikasiPesananProduksiUi(
                                    nomorPesanan = nomor,
                                    pelanggan = pertama.namaPelanggan,
                                    waktuPesanan = pertama.tanggalPesanan,
                                    daftarItem = daftarProduk
                                        .groupBy { it.namaProduk to it.kemasan }
                                        .map { (produk, baris) ->
                                            ItemPersiapanProduksiUi(
                                                namaProduk = produk.first,
                                                kemasan = produk.second,
                                                jumlahPesanan = baris.sumOf { it.jumlahKarung },
                                                jumlahDipindai = 0
                                            )
                                        }
                                )
                            },
                        batchProduksi = batchProduksi,
                        hasilPindai = hasilPindai,
                        onScanBerhasil = onScanBerhasil,
                        onPeriksaPengiriman = onPeriksaPengiriman
                    )
                }
            }
        }

        return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = warna.background,
        contentColor = warna.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Produksi",
                                style = MaterialTheme.typography.titleLarge,
                                color = warna.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = data?.let {
                                    "${it.namaPetugas} · ${it.tanggal}"
                                } ?: "Data aktivitas produksi",
                                color = warna.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Surface(
                            color = warna.primaryContainer,
                            contentColor = warna.onPrimaryContainer,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "PENERIMAAN HARI INI",
                                    color = warna.onPrimaryContainer.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = data?.let {
                                        "${formatBerat(it.penerimaanHariIniKg)} kg"
                                    } ?: "—",
                                    color = warna.onPrimaryContainer,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = data?.let {
                                        "${it.jumlahPenerimaan} transaksi · ${it.tanggal}"
                                    } ?: "Data penerimaan belum tersedia",
                                    color = warna.onPrimaryContainer.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                HorizontalDivider(
                                    color = warna.onPrimaryContainer.copy(alpha = 0.18f)
                                )

                                Text(
                                    text = data?.let {
                                        "Stok tersedia · ${formatBerat(it.stokBahanBakuKg)} kg"
                                    } ?: "Stok bahan baku: —",
                                    color = warna.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProductionSummaryCard(
                                title = "Tugas label",
                                value = data?.jumlahTugasLabel?.toString() ?: "—",
                                description = "Lot yang perlu dilabeli",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(onClick = onBukaTugasLabel)
                            )

                            ProductionSummaryCard(
                                title = "Draf penerimaan",
                                value = data?.let { "${formatBerat(it.drafPenerimaanKg)} kg" } ?: "—",
                                description = "Buka atau lanjutkan draf",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(onClick = onBukaDraf)
                            )
                        }

                        ProductionTrendCard(batchProduksi)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pesanan perlu disiapkan",
                                color = warna.onBackground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = "Pesanan dari bagian penjualan.",
                                color = warna.onSurfaceVariant,
                                fontSize = 13.sp
                            )

                            if (data != null && data.pesanan.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        bukaDaftarPesanan = true
                                    },
                                    contentPadding = PaddingValues(
                                        horizontal = 0.dp
                                    )
                                ) {
                                    Text(
                                        text = "Lihat daftar pesanan ›",
                                        color = warna.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    data == null -> {
                        item {
                            AccessCard {
                                Text(
                                    text = "Data pesanan belum tersedia",
                                    color = warna.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    data.pesanan.isEmpty() -> {
                        item {
                            AccessCard {
                                Text(
                                    text = "Belum ada pesanan yang perlu disiapkan",
                                    color = warna.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Pesanan baru akan ditampilkan di sini.",
                                    color = warna.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    else -> {
                        itemsIndexed(
                            items = data.pesanan,
                            key = { index, pesanan -> "${pesanan.nomorPesanan}-$index" }
                        ) { _, pesanan ->
                            ProductionOrderCard(pesanan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductionSummaryCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val warna = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        color = warna.surface,
        contentColor = warna.onSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = warna.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = 108.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = warna.onSurfaceVariant,
                fontSize = 12.sp
            )

            Text(
                text = value,
                color = warna.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                color = warna.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ProductionOrderCard(
    pesanan: ProductionOrderUi
) {
    val warna = MaterialTheme.colorScheme

    AccessCard {
        Surface(
            color = warna.secondaryContainer,
            contentColor = warna.onSecondaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Menunggu persiapan",
                modifier = Modifier.padding(
                    horizontal = 10.dp,
                    vertical = 6.dp
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = pesanan.namaPelanggan,
            color = warna.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = pesanan.nomorPesanan,
            color = warna.onSurfaceVariant,
            fontSize = 12.sp
        )

        HorizontalDivider(
            color = warna.outlineVariant
        )

        Text(
            text = pesanan.namaProduk,
            color = warna.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "${pesanan.jumlahKarung} karung · ${pesanan.kemasan}",
            color = warna.onSurfaceVariant,
            fontSize = 14.sp
        )

        Text(
            text = "Pindai label setiap karung saat menyiapkan " +
                    "barang untuk pengiriman.",
            color = warna.primary,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun ProductionTrendCard(batchProduksi: List<BatchProduksiUi>) {
    val warna = MaterialTheme.colorScheme
    val tren = remember(batchProduksi) {
        buatTrenProduksi7Hari(batchProduksi, Date())
    }
    val totalMinggu = tren.fold(BigDecimal.ZERO) { total, hari ->
        total + hari.totalKg
    }
    val nilaiTertinggi = tren.maxOfOrNull { it.totalKg }
        ?.coerceAtLeast(BigDecimal.ONE)
        ?: BigDecimal.ONE
    var hariTerpilih by remember(tren) {
        mutableStateOf(
            tren.indexOfLast { it.totalKg.signum() > 0 }.coerceAtLeast(0)
        )
    }
    val hariDipilih = tren.getOrNull(hariTerpilih)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Produksi harian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Hasil utama · 7 hari terakhir",
                        color = warna.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TOTAL",
                        color = warna.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "${formatBerat(totalMinggu.toDouble())} kg",
                        color = warna.primary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (hariDipilih != null && totalMinggu.signum() > 0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = warna.secondaryContainer,
                    contentColor = warna.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 10.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hari dipilih",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "${hariDipilih.namaHari}, ${hariDipilih.tanggal}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${formatBerat(hariDipilih.totalKg.toDouble())} kg",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (totalMinggu.signum() == 0) {
                Text(
                    text = "Belum ada hasil produksi dalam 7 hari terakhir.",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    tren.forEachIndexed { index, hari ->
                        val proporsi = (
                            hari.totalKg.toDouble() / nilaiTertinggi.toDouble()
                        ).toFloat().coerceIn(0f, 1f)
                        val tinggi = if (hari.totalKg.signum() > 0) {
                            (68.dp * proporsi).coerceAtLeast(4.dp)
                        } else {
                            2.dp
                        }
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
                                            "${formatBerat(hari.totalKg.toDouble())} kilogram"
                                }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .fillMaxHeight()
                                        .background(
                                            warna.surfaceVariant,
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(tinggi)
                                        .background(
                                            if (terpilih) warna.primary else warna.primary.copy(alpha = 0.48f),
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                            }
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

private fun formatBerat(value: Double): String {
    return NumberFormat.getNumberInstance(
        Locale.forLanguageTag("id-ID")
    ).apply {
        maximumFractionDigits = 2
    }.format(value)
}

private fun contohBerandaProduksi(): ProductionHomeUi {
    return ProductionHomeUi(
        namaPetugas = "Dedi",
        tanggal = "18 November 2026",
        penerimaanHariIniKg = 1000.0,
        jumlahPenerimaan = 1,
        stokBahanBakuKg = 1500.0,
        jumlahTugasLabel = 1,
        drafPenerimaanKg = 200.0,
        pesanan = listOf(
            ProductionOrderUi(
                nomorPesanan = "PS-001",
                namaPelanggan = "MBG A",
                namaProduk = "Beras Premium",
                beratPerKarungKg = 25,
                jumlahKarung = 50
            )
        )
    )
}

private fun contohBatchGrafik(): List<BatchProduksiUi> {
    val formatTanggal = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    return listOf(0 to 850, -2 to 620, -5 to 940).mapIndexed { index, (mundur, hasilKg) ->
        val tanggal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, mundur)
        }.time
        BatchProduksiUi(
            kode = "PRD-PREVIEW-$index",
            tanggal = formatTanggal.format(tanggal),
            kodeBahan = "BM-PREVIEW",
            beratInput = BigDecimal("1000"),
            rincian = RincianHasilProduksiUi(
                hasilUtama = listOf(
                    HasilUtamaProduksiUi(
                        namaProduk = "Beras Premium",
                        kemasan = "25 kg",
                        beratKg = BigDecimal(hasilKg)
                    )
                ),
                hasilSamping = emptyList()
            )
        )
    }
}

@Preview(
    name = "Beranda Produksi · Terang",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun ProductionHomeScreenPreview() {
    SIRABASTheme(darkTheme = false) {
        ProductionHomeScreen(
            data = contohBerandaProduksi(),
            batchProduksi = contohBatchGrafik()
        )
    }
}

@Preview(
    name = "Beranda Produksi · Gelap",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun ProductionHomeScreenDarkPreview() {
    SIRABASTheme(darkTheme = true) {
        ProductionHomeScreen(
            data = contohBerandaProduksi(),
            batchProduksi = contohBatchGrafik()
        )
    }
}