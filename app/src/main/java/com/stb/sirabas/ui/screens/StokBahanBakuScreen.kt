package com.stb.sirabas.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun StokBahanBakuScreen(
    stokTersediaKg: Double?,
    penerimaanBaru: List<BahanBakuUi>,
    batchProduksi: List<BatchProduksiUi> = emptyList(),
    produkKatalog: List<com.stb.sirabas.data.remote.ProductDto> = emptyList()
) {
    val warna = MaterialTheme.colorScheme

    var kategori by rememberSaveable {
        mutableStateOf("Semua")
    }

    val pilihanKategori = listOf(
        "Semua",
        "Hasil utama",
        "Hasil samping",
        "Riwayat penerimaan",
        "Riwayat produksi"
    )

    val formatAngka = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("id-ID")
        ).apply {
            maximumFractionDigits = 3
        }
    }

    fun kg(nilai: Number): String {
        return "${formatAngka.format(nilai)} kg"
    }

    val produkUtama = produkKatalog.filter {
        it.jenis_produk?.lowercase(Locale.ROOT) in setOf("premium", "medium", "beras")
    }

    val kelompokSamping = batchProduksi
        .flatMap { it.rincian.hasilSamping }
        .groupBy {
            it.namaProduk.trim().lowercase(Locale.ROOT)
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
                    Row(
                        modifier = Modifier.fillMaxWidth().panduanTarget("produksi-stok-header").pembatasHeader(),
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
                                text = "Stok gudang",
                                style = MaterialTheme.typography.headlineSmall,
                                color = warna.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = "Ringkasan bahan baku dan hasil produksi",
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
                                text = "GUDANG",
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 7.dp
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .panduanTarget("produksi-stok-filter"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pilihanKategori.forEach { pilihan ->
                            FilterChip(
                                selected = kategori == pilihan,
                                onClick = {
                                    kategori = pilihan
                                },
                                label = {
                                    Text(pilihan)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor =
                                        warna.secondaryContainer,
                                    selectedLabelColor =
                                        warna.onSecondaryContainer
                                )
                            )
                        }
                    }
                }

                if (kategori == "Semua") {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = warna.primaryContainer,
                            contentColor = warna.onPrimaryContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "STOK BAHAN BAKU",
                                    color = warna.onPrimaryContainer.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = stokTersediaKg?.let {
                                        kg(it)
                                    } ?: "Saldo belum tersedia",
                                    color = warna.onPrimaryContainer,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                HorizontalDivider(
                                    color = warna.onPrimaryContainer.copy(alpha = 0.18f)
                                )

                                Text(
                                    text = "Bahan baku tersedia untuk proses produksi",
                                    color = warna.onPrimaryContainer.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (
                    kategori == "Semua" ||
                    kategori == "Hasil utama"
                ) {
                    item {
                        JudulBagianGudang("Stok hasil utama")
                    }

                    if (produkUtama.isEmpty()) {
                        item {
                            PesanKosongGudang(
                                "Data stok hasil utama belum tersedia."
                            )
                        }
                    } else {
                        items(
                            items = produkUtama,
                            key = { it.kode }
                        ) { barisProduk ->
                            val stokKarung = (
                                barisProduk.stok_berlabel
                                    ?: barisProduk.stok_fisik
                                    ?: 0
                                ).coerceAtLeast(0)
                            val beratPerKarung = Regex(
                                pattern = """(\d+(?:[.,]\d+)?)\s*kg""",
                                option = RegexOption.IGNORE_CASE
                            )
                                .find(barisProduk.kemasan.orEmpty())
                                ?.groupValues
                                ?.get(1)
                                ?.replace(',', '.')
                                ?.toBigDecimalOrNull()
                            val totalKg = beratPerKarung?.multiply(
                                BigDecimal.valueOf(stokKarung.toLong())
                            ) ?: BigDecimal.ZERO

                            AccessCard {
                                Text(
                                    text = "${barisProduk.nama} · " +
                                            barisProduk.kemasan.orEmpty(),
                                    color = warna.onSurface,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = if (beratPerKarung == null) {
                                        "$stokKarung karung tersedia"
                                    } else {
                                        kg(totalKg)
                                    },
                                    color = warna.primary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                HorizontalDivider(
                                    color = warna.outlineVariant
                                )

                                Text(
                                    text = rincianKemasanGudang(
                                        totalKg = totalKg,
                                        kemasan = barisProduk.kemasan.orEmpty()
                                    ),
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }

                if (
                    kategori == "Semua" ||
                    kategori == "Hasil samping"
                ) {
                    item {
                        JudulBagianGudang("Stok hasil samping")
                    }

                    if (kelompokSamping.isEmpty()) {
                        item {
                            PesanKosongGudang(
                                "Belum ada hasil samping tercatat."
                            )
                        }
                    } else {
                        items(
                            items = kelompokSamping.values.toList()
                        ) { barisProduk ->
                            val totalKg = barisProduk.fold(
                                BigDecimal.ZERO
                            ) { total, baris ->
                                total + baris.beratKg
                            }

                            AccessCard {
                                Text(
                                    text = barisProduk.first().namaProduk,
                                    color = warna.onSurface,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = kg(totalKg),
                                    color = warna.primary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Dicatat berdasarkan berat (kg)",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (
                    kategori == "Semua" ||
                    kategori == "Riwayat penerimaan"
                ) {
                    item {
                        JudulBagianGudang(
                            "Riwayat penerimaan bahan baku"
                        )
                    }

                    if (penerimaanBaru.isEmpty()) {
                        item {
                            PesanKosongGudang(
                                "Belum ada penerimaan bahan baku."
                            )
                        }
                    } else {
                        items(
                            items = penerimaanBaru.distinctBy { it.kode }.sortedByDescending {
                                it.tanggal
                            }
                        ) { bahan ->
                            val sisa = bahan.sisaKg ?: sisaLotKg(
                                bahan,
                                batchProduksi
                            ).toDouble()

                            AccessCard {
                                Text(
                                    text = "${bahan.kode} · ${bahan.tanggal}",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )

                                Text(
                                    text = bahan.jenis,
                                    color = warna.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = bahan.supplier,
                                    color = warna.onSurface,
                                    fontWeight = FontWeight.Medium
                                )

                                if (bahan.asalDaerah.isNotBlank()) {
                                    Text(
                                        text = bahan.asalDaerah,
                                        color = warna.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                HorizontalDivider(
                                    color = warna.outlineVariant
                                )

                                Text(
                                    text = "Berat diterima: ${kg(bahan.beratKg)}",
                                    color = warna.onSurface,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text(
                                    text = "Sisa lot: ${kg(sisa)}",
                                    color = warna.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (
                    kategori == "Semua" ||
                    kategori == "Riwayat produksi"
                ) {
                    item {
                        JudulBagianGudang("Riwayat produksi")
                    }

                    if (batchProduksi.isEmpty()) {
                        item {
                            PesanKosongGudang(
                                "Belum ada produksi tercatat."
                            )
                        }
                    } else {
                        items(
                            items = batchProduksi.distinctBy { it.kode }.asReversed()
                        ) { batch ->
                            AccessCard {
                                Text(
                                    text = "${batch.kode} · ${batch.tanggal}",
                                    color = warna.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Lot bahan: ${batch.kodeBahan}",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text(
                                    text = "Bahan dipakai: ${kg(batch.beratInput)}",
                                    color = warna.onSurface,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                DaftarLabelBatch(batch = batch)

                                HorizontalDivider(
                                    color = warna.outlineVariant
                                )

                                if (batch.rincian.hasilUtama.isNotEmpty()) {
                                    Text(
                                        text = "Hasil utama",
                                        color = warna.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    batch.rincian.hasilUtama.forEach { hasil ->
                                        Text(
                                            text = "${hasil.namaProduk} · " +
                                                    "${hasil.kemasan}: " +
                                                    kg(hasil.beratKg),
                                            color = warna.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                if (batch.rincian.hasilSamping.isNotEmpty()) {
                                    Text(
                                        text = "Hasil samping",
                                        color = warna.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    batch.rincian.hasilSamping.forEach { hasil ->
                                        Text(
                                            text = "${hasil.namaProduk}: " +
                                                    kg(hasil.beratKg),
                                            color = warna.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    color = warna.outlineVariant
                                )

                                Text(
                                    text = when {
                                        batch.beratInput.signum() <= 0 ->
                                            "Susut belum dapat dihitung: berat bahan belum tersedia."

                                        batch.susut.signum() < 0 ->
                                            "Periksa data: total hasil melebihi berat bahan yang dipakai."

                                        else -> {
                                            val persen = batch.susut
                                                .multiply(java.math.BigDecimal("100"))
                                                .divide(batch.beratInput, 2, java.math.RoundingMode.HALF_UP)
                                                .stripTrailingZeros()
                                                .toPlainString()
                                                .replace('.', ',')

                                            "Susut: $persen% (${kg(batch.susut)})"
                                        }
                                    },
                                    color = warna.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JudulBagianGudang(judul: String) {
    Text(
        text = judul,
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun PesanKosongGudang(pesan: String) {
    AccessCard {
        Text(
            text = pesan,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

private fun rincianKemasanGudang(
    totalKg: BigDecimal,
    kemasan: String
): String {
    val beratPerKemasan = Regex(
        pattern = """(\d+(?:[.,]\d+)?)\s*kg""",
        option = RegexOption.IGNORE_CASE
    )
        .find(kemasan)
        ?.groupValues
        ?.get(1)
        ?.replace(',', '.')
        ?.toBigDecimalOrNull()
        ?.takeIf {
            it.signum() > 0
        }
        ?: return "Jumlah kemasan belum dapat dihitung."

    val jumlahUtuh = totalKg.divideToIntegralValue(
        beratPerKemasan
    )

    val sisaCurah = totalKg.remainder(
        beratPerKemasan
    )

    val format = NumberFormat.getNumberInstance(
        Locale.forLanguageTag("id-ID")
    ).apply {
        maximumFractionDigits = 3
    }

    val ringkasan = "Setara ${format.format(jumlahUtuh)} karung × " +
            "${format.format(beratPerKemasan)} kg"

    return if (sisaCurah.signum() > 0) {
        "$ringkasan\nSisa curah: ${format.format(sisaCurah)} kg"
    } else {
        ringkasan
    }
}