package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.stb.sirabas.ui.theme.SIRABASTheme
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable

private val polaTanggalProduksi = Regex("""\d{4}-\d{2}-\d{2}""")

internal data class ProduksiHarianUi(
    val tanggal: String,
    val namaHari: String,
    val bahanBakuKg: BigDecimal,
    val hasilUtamaKg: BigDecimal,
    val hasilSampingKg: BigDecimal
)

internal fun buatTrenProduksi7Hari(
    daftarBatch: List<BatchProduksiUi>,
    tanggalAcuan: Date
): List<ProduksiHarianUi> {
    val formatApi = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        isLenient = false
    }
    val bahanBakuPerTanggal = mutableMapOf<String, BigDecimal>()
    val hasilUtamaPerTanggal = mutableMapOf<String, BigDecimal>()
    val hasilSampingPerTanggal = mutableMapOf<String, BigDecimal>()

    daftarBatch.forEach { batch ->
        val tanggalApi = batch.tanggal.trim().take(10)
        if (!polaTanggalProduksi.matches(tanggalApi)) return@forEach

        val posisi = ParsePosition(0)
        val tanggal = parser.parse(tanggalApi, posisi)
            ?.takeIf { posisi.index == tanggalApi.length }
            ?: return@forEach
        val kunci = formatApi.format(tanggal)

        bahanBakuPerTanggal[kunci] =
            (bahanBakuPerTanggal[kunci] ?: BigDecimal.ZERO) + batch.beratInput

        hasilUtamaPerTanggal[kunci] =
            (hasilUtamaPerTanggal[kunci] ?: BigDecimal.ZERO) + batch.beratUtama

        hasilSampingPerTanggal[kunci] =
            (hasilSampingPerTanggal[kunci] ?: BigDecimal.ZERO) + batch.beratSamping
    }

    val hariIni = Calendar.getInstance().apply {
        time = tanggalAcuan
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val formatTampil = SimpleDateFormat(
        "d MMMM",
        Locale.forLanguageTag("id-ID")
    )

    val formatNamaHari = SimpleDateFormat(
        "EEE",
        Locale.forLanguageTag("id-ID")
    )

    return (6 downTo 0).map { mundur ->
        val tanggal = (hariIni.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -mundur)
        }.time

        val kunci = formatApi.format(tanggal)

        ProduksiHarianUi(
            tanggal = formatTampil.format(tanggal),
            namaHari = formatNamaHari.format(tanggal),
            bahanBakuKg = bahanBakuPerTanggal[kunci] ?: BigDecimal.ZERO,
            hasilUtamaKg = hasilUtamaPerTanggal[kunci] ?: BigDecimal.ZERO,
            hasilSampingKg = hasilSampingPerTanggal[kunci] ?: BigDecimal.ZERO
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
    val jumlahDipenuhi: Int = 0,
    val jumlahDipindaiPending: Int = 0,
    val kemasan: String = "$beratPerKarungKg kg",
    val tanggalPesanan: String = ""
)

internal fun mapProductionOrder(
    item: com.stb.sirabas.data.remote.ProductionOrderDto,
    namaProduk: String,
    kemasan: String
): ProductionOrderUi {
    val kemasanFinal = item.kemasan ?: kemasan
    val beratKg = kemasanFinal.trim().substringBefore(" ").toIntOrNull() ?: 25

    return ProductionOrderUi(
        nomorPesanan = item.nomor_invoice,
        namaPelanggan = item.pelanggan.orEmpty().ifBlank { "Pelanggan" },
        namaProduk = item.nama_produk ?: namaProduk,
        beratPerKarungKg = beratKg,
        jumlahKarung = item.jumlah_diminta ?: 0,
        jumlahDipenuhi = item.jumlah_dipenuhi ?: 0,
        jumlahDipindaiPending = item.jumlah_dipindai_pending ?: 0,
        kemasan = kemasanFinal,
        tanggalPesanan = item.tanggal ?: item.dibuat_pada?.take(10) ?: "Hari ini"
    )
}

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
    val targetAktif = LocalPanduanTargetAktif.current.value
    val pesananPerNomor = remember(data?.pesanan) {
        data?.pesanan.orEmpty().groupBy { it.nomorPesanan }
    }

    LaunchedEffect(targetAktif) {
        bukaDaftarPesanan =
            targetAktif == "produksi-beranda-persiapan-pemindai"
    }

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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .panduanTargetScroll("produksi-beranda-persiapan-pemindai")
                ) {
                    PersiapanDenganPemindai(
                        daftarPesanan = pesananPerNomor.map { (nomor, daftarProduk) ->
                                val pertama = daftarProduk.first()

                                NotifikasiPesananProduksiUi(
                                    nomorPesanan = nomor,
                                    pelanggan = pertama.namaPelanggan,
                                    waktuPesanan = pertama.tanggalPesanan,
                                    daftarItem = daftarProduk
                                        .groupBy { it.namaProduk to it.kemasan }
                                        .map { (produk, baris) ->
                                            val jumlahDikonfirmasi =
                                                baris.sumOf { it.jumlahDipenuhi }

                                            val jumlahDipindaiLokal =
                                                hasilPindai.values.count { hasil ->
                                                    hasil.nomorPesanan == nomor &&
                                                            hasil.namaProduk == produk.first &&
                                                            hasil.kemasan == produk.second
                                                }

                                            val jumlahDipindaiPending = maxOf(
                                                baris.sumOf { it.jumlahDipindaiPending },
                                                jumlahDipindaiLokal
                                            )

                                            ItemPersiapanProduksiUi(
                                                namaProduk = produk.first,
                                                kemasan = produk.second,
                                                jumlahPesanan = baris.sumOf { it.jumlahKarung },
                                                jumlahDipindai =
                                                    jumlahDikonfirmasi + jumlahDipindaiPending,
                                                jumlahDikonfirmasi = jumlahDikonfirmasi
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .panduanTargetScroll("beranda-header").pembatasHeader(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "SIRABAS  /  PRODUKSI",
                                    color = warna.primary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                )

                                Text(
                                    text = "Beranda produksi",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = warna.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = data?.let {
                                        "${it.namaPetugas} · ${it.tanggal}"
                                    } ?: "Ringkasan aktivitas harian",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Surface(
                                color = warna.secondaryContainer,
                                contentColor = warna.onSecondaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "HARIAN",
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 7.dp
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .panduanTargetScroll("beranda-penerimaan-hari-ini"),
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
                                    .panduanTargetScroll("beranda-tugas-label")
                                    .clickable(onClick = onBukaTugasLabel)
                            )

                            ProductionSummaryCard(
                                title = "Draf penerimaan",
                                value = data?.let {
                                    "${formatBerat(it.drafPenerimaanKg)} kg"
                                } ?: "—",
                                description = "Buka atau lanjutkan draf",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .panduanTargetScroll("beranda-draf-penerimaan")
                                    .clickable(onClick = onBukaDraf)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .panduanTargetScroll("beranda-grafik")
                        ) {
                            ProductionTrendCard(batchProduksi)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .panduanTargetScroll("beranda-pesanan"),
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

                            if (data != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                    Text(
                                        text = "Total ${pesananPerNomor.size} pesanan",
                                        color = warna.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    data == null -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .panduanTargetScroll("produksi-beranda-persiapan-pemindai")
                            ) {
                                AccessCard {
                                    Text(
                                        text = "Data pesanan belum tersedia",
                                        color = warna.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    data.pesanan.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .panduanTargetScroll("produksi-beranda-persiapan-pemindai")
                            ) {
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
                    }

                    else -> {
                        items(
                            items = pesananPerNomor.values.take(5),
                            key = { it.first().nomorPesanan }
                        ) { pesanan ->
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
    daftarProduk: List<ProductionOrderUi>
) {
    val pesanan = daftarProduk.first()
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

        daftarProduk.groupBy { it.namaProduk to it.kemasan }.forEach { (produk, baris) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = produk.first,
                    color = warna.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${baris.sumOf { it.jumlahKarung }} karung · ${produk.second}",
                    color = warna.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }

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

    val totalBahanBaku = tren.fold(BigDecimal.ZERO) { total, hari ->
        total + hari.bahanBakuKg
    }

    val totalHasilUtama = tren.fold(BigDecimal.ZERO) { total, hari ->
        total + hari.hasilUtamaKg
    }

    val totalHasilSamping = tren.fold(BigDecimal.ZERO) { total, hari ->
        total + hari.hasilSampingKg
    }

    val adaData = totalBahanBaku.signum() > 0 ||
            totalHasilUtama.signum() > 0 ||
            totalHasilSamping.signum() > 0

    val nilaiTertinggi = tren.flatMap { hari ->
        listOf(
            hari.bahanBakuKg,
            hari.hasilUtamaKg,
            hari.hasilSampingKg
        )
    }.maxOfOrNull { it }
        ?.coerceAtLeast(BigDecimal.ONE)
        ?: BigDecimal.ONE

    var hariTerpilih by remember(tren) {
        mutableStateOf(
            tren.indexOfLast {
                it.bahanBakuKg.signum() > 0 ||
                        it.hasilUtamaKg.signum() > 0 ||
                        it.hasilSampingKg.signum() > 0
            }.coerceAtLeast(0)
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
                        text = "Input dan hasil · 7 hari terakhir",
                        color = warna.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "HASIL UTAMA",
                        color = warna.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )

                    Text(
                        text = "${formatBerat(totalHasilUtama.toDouble())} kg",
                        color = warna.primary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (hariDipilih != null && adaData) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = warna.secondaryContainer,
                    contentColor = warna.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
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

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NilaiProduksiDipilih(
                                label = "Bahan baku",
                                nilaiKg = hariDipilih.bahanBakuKg,
                                warna = warna.primary,
                                modifier = Modifier.weight(1f)
                            )

                            NilaiProduksiDipilih(
                                label = "Hasil utama",
                                nilaiKg = hariDipilih.hasilUtamaKg,
                                warna = warna.tertiary,
                                modifier = Modifier.weight(1f)
                            )

                            NilaiProduksiDipilih(
                                label = "Hasil samping",
                                nilaiKg = hariDipilih.hasilSampingKg,
                                warna = warna.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (!adaData) {
                Text(
                    text = "Belum ada hasil produksi dalam 7 hari terakhir.",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .pointerInput(tren) {
                                detectTapGestures { posisi ->
                                    val paddingGrafik = 14.dp.toPx()

                                    val lebarGrafik =
                                        (size.width - paddingGrafik * 2)
                                            .coerceAtLeast(1f)

                                    val posisiRelatif =
                                        (posisi.x - paddingGrafik)
                                            .coerceIn(0f, lebarGrafik)

                                    hariTerpilih = (
                                            posisiRelatif / lebarGrafik * tren.lastIndex
                                            ).roundToInt().coerceIn(tren.indices)
                                }
                            }
                            .semantics {
                                val pilihan = hariDipilih

                                contentDescription = if (pilihan == null) {
                                    "Grafik produksi 7 hari"
                                } else {
                                    "Grafik produksi 7 hari. " +
                                            "${pilihan.namaHari}, ${pilihan.tanggal}: " +
                                            "${formatBerat(pilihan.bahanBakuKg.toDouble())} kilogram bahan baku, " +
                                            "${formatBerat(pilihan.hasilUtamaKg.toDouble())} kilogram hasil utama, " +
                                            "${formatBerat(pilihan.hasilSampingKg.toDouble())} kilogram hasil samping"
                                }
                            }
                    ) {
                        val paddingSamping = 14.dp.toPx()
                        val atas = 8.dp.toPx()
                        val bawah = size.height - 10.dp.toPx()
                        val tinggiGrafik = (bawah - atas).coerceAtLeast(1f)

                        val lebarGrafik =
                            (size.width - paddingSamping * 2)
                                .coerceAtLeast(1f)

                        val seri = listOf(
                            warna.primary to tren.map { it.bahanBakuKg },
                            warna.tertiary to tren.map { it.hasilUtamaKg },
                            warna.secondary to tren.map { it.hasilSampingKg }
                        )

                        (0..3).forEach { langkah ->
                            val y = atas + tinggiGrafik * langkah / 3f

                            drawLine(
                                color = warna.outlineVariant.copy(alpha = 0.55f),
                                start = Offset(paddingSamping, y),
                                end = Offset(size.width - paddingSamping, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        seri.forEach { (warnaSeri, nilaiSeri) ->
                            val posisi = nilaiSeri.mapIndexed { index, nilai ->
                                val x = paddingSamping +
                                        lebarGrafik * index / tren.lastIndex.coerceAtLeast(1)

                                val rasio = (
                                        nilai.toDouble() / nilaiTertinggi.toDouble()
                                        ).toFloat().coerceIn(0f, 1f)

                                Offset(x, bawah - tinggiGrafik * rasio)
                            }

                            val garis = Path().apply {
                                moveTo(posisi.first().x, posisi.first().y)

                                posisi.drop(1).forEach { titik ->
                                    lineTo(titik.x, titik.y)
                                }
                            }

                            drawPath(
                                path = garis,
                                color = warnaSeri,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )

                            posisi.forEachIndexed { index, titik ->
                                if (index == hariTerpilih) {
                                    drawCircle(
                                        color = warnaSeri,
                                        radius = 6.dp.toPx(),
                                        center = titik
                                    )

                                    drawCircle(
                                        color = warna.surface,
                                        radius = 2.5.dp.toPx(),
                                        center = titik
                                    )
                                } else {
                                    drawCircle(
                                        color = warnaSeri,
                                        radius = 3.dp.toPx(),
                                        center = titik
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tren.forEachIndexed { index, hari ->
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
                                                    "${formatBerat(hari.bahanBakuKg.toDouble())} kilogram bahan baku, " +
                                                    "${formatBerat(hari.hasilUtamaKg.toDouble())} kilogram hasil utama, " +
                                                    "${formatBerat(hari.hasilSampingKg.toDouble())} kilogram hasil samping"
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = hari.namaHari,
                                    color = if (terpilih) warna.primary
                                    else warna.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = if (terpilih) FontWeight.SemiBold
                                    else FontWeight.Normal,
                                    maxLines = 1
                                )

                                Text(
                                    text = hari.tanggal.substringBefore(" "),
                                    color = warna.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = if (terpilih) FontWeight.SemiBold
                                    else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        KunciGarisProduksi(warna.primary, "Bahan baku")
                        KunciGarisProduksi(warna.tertiary, "Hasil utama")
                        KunciGarisProduksi(warna.secondary, "Hasil samping")
                    }
                }
            }
        }
    }
}

@Composable
private fun KunciGarisProduksi(
    warna: androidx.compose.ui.graphics.Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(warna, CircleShape)
        )

        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

@Composable
private fun NilaiProduksiDipilih(
    label: String,
    nilaiKg: BigDecimal,
    warna: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(warna, CircleShape)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }

        Text(
            text = "${formatBerat(nilaiKg.toDouble())} kg",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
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

    return listOf(
        0 to 850,
        -2 to 620,
        -5 to 940
    ).mapIndexed { index, (mundur, hasilKg) ->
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
                hasilSamping = listOf(
                    HasilSampingProduksiUi(
                        namaProduk = "Dedak halus",
                        beratKg = BigDecimal(hasilKg / 12)
                    )
                )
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
