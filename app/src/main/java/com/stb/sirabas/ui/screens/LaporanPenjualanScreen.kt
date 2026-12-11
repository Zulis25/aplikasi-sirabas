package com.stb.sirabas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.ui.theme.SIRABASTheme
import java.math.BigInteger
import java.text.NumberFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class PeriodePenjualan(val judul: String) {
    BULAN_INI("Bulan ini"),
    TIGA_BULAN("3 bulan terakhir"),
    TAHUN_INI("Tahun ini"),
    RENTANG("Rentang tanggal")
}

private fun formatTanggalLaporan(pola: String): SimpleDateFormat {
    return SimpleDateFormat(
        pola,
        Locale.forLanguageTag("id-ID")
    ).apply {
        isLenient = false
    }
}

private fun normalisasiTanggalLaporan(tanggal: Date): Date {
    return Calendar.getInstance().apply {
        time = tanggal
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time
}

private fun bacaTanggalInput(teks: String): Date? {
    if (!Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}").matches(teks)) {
        return null
    }

    val parser = formatTanggalLaporan("dd/MM/yyyy")
    val posisi = ParsePosition(0)

    val tanggal = parser.parse(teks, posisi)
        ?: return null

    if (posisi.index != teks.length) {
        return null
    }

    return normalisasiTanggalLaporan(tanggal)
}

private fun parseTanggalInvoiceLaporan(teks: String): Date? {
    val tanggalBersih = teks.trim()

    val polaTanggal = listOf(
        "d MMMM yyyy" to Locale.forLanguageTag("id-ID"),
        "d MMM yyyy" to Locale.forLanguageTag("id-ID"),
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX" to Locale.US,
        "yyyy-MM-dd'T'HH:mm:ssXXX" to Locale.US,
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" to Locale.US,
        "yyyy-MM-dd'T'HH:mm:ss'Z'" to Locale.US,
        "yyyy-MM-dd'T'HH:mm:ss.SSS" to Locale.ROOT,
        "yyyy-MM-dd'T'HH:mm:ss" to Locale.ROOT,
        "yyyy-MM-dd" to Locale.ROOT
    )

    polaTanggal.forEach { (pola, locale) ->
        val parser = SimpleDateFormat(pola, locale).apply {
            isLenient = false

            if (pola.endsWith("'Z'")) {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        val posisi = ParsePosition(0)
        val tanggal = parser.parse(tanggalBersih, posisi)

        if (
            tanggal != null &&
            posisi.index == tanggalBersih.length
        ) {
            return normalisasiTanggalLaporan(tanggal)
        }
    }

    return null
}

@Composable
fun LaporanPenjualanScreen(
    daftarInvoice: List<InvoicePenjualanUi>,
    onUnduhExcel: (
        tanggalMulai: Date,
        tanggalAkhir: Date,
        invoiceTerpilih: List<InvoicePenjualanUi>
    ) -> Unit,
    tanggalAcuan: Date = Date()
) {

    val formatPanjang = remember {
        formatTanggalLaporan("d MMMM yyyy")
    }

    val formatRupiah = remember {
        NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("id-ID")
        )
    }

    val warna = MaterialTheme.colorScheme

    var namaPeriode by rememberSaveable {
        mutableStateOf(PeriodePenjualan.BULAN_INI.name)
    }

    var mulaiInput by rememberSaveable {
        mutableStateOf("")
    }

    var akhirInput by rememberSaveable {
        mutableStateOf("")
    }

    var menuTerbuka by remember {
        mutableStateOf(false)
    }

    val listState = rememberLazyListState()

    val targetAktif = LocalPanduanTargetAktif.current.value

    val hariIni = remember(tanggalAcuan) {
        normalisasiTanggalLaporan(tanggalAcuan)
    }

    val awalBulan = remember(hariIni) {
        Calendar.getInstance().apply {
            time = hariIni
            set(Calendar.DAY_OF_MONTH, 1)
        }.time
    }

    val awalTigaBulan = remember(hariIni) {
        Calendar.getInstance().apply {
            time = hariIni
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -2)
        }.time
    }

    val awalTahun = remember(hariIni) {
        Calendar.getInstance().apply {
            time = hariIni
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.MONTH, Calendar.JANUARY)
        }.time
    }

    val periode = remember(namaPeriode) {
        runCatching {
            PeriodePenjualan.valueOf(namaPeriode)
        }.getOrDefault(PeriodePenjualan.BULAN_INI)
    }

    val mulai: Date? = when (periode) {
        PeriodePenjualan.BULAN_INI -> awalBulan
        PeriodePenjualan.TIGA_BULAN -> awalTigaBulan
        PeriodePenjualan.TAHUN_INI -> awalTahun
        PeriodePenjualan.RENTANG -> bacaTanggalInput(mulaiInput)
    }

    val akhir: Date? = if (
        periode == PeriodePenjualan.RENTANG
    ) {
        bacaTanggalInput(akhirInput)
    } else {
        hariIni
    }

    val periodeValid =
        mulai != null &&
                akhir != null &&
                !mulai.after(akhir)

    val invoicePeriode = if (
        periodeValid &&
        mulai != null &&
        akhir != null
    ) {
        daftarInvoice.mapNotNull { invoice ->

            val tanggal = parseTanggalInvoiceLaporan(
                invoice.tanggal
            )

            if (
                tanggal != null &&
                !tanggal.before(mulai) &&
                !tanggal.after(akhir)
            ) {
                tanggal to invoice
            } else {
                null
            }
        }
            .sortedWith(compareBy({ it.first }, { bacaWaktuPembayaran(it.second.tanggal.trim()) ?: it.first }, { it.second.nomor }))
            .map { it.second }

    } else {
        emptyList()
    }

    val invoiceUnik = invoicePeriode.distinctBy {
        it.nomor
    }

    val totalPenjualan = invoiceUnik.fold(
        BigInteger.ZERO
    ) { total, invoice ->
        total + invoice.total
    }

    val totalDibayar = invoiceUnik.fold(
        BigInteger.ZERO
    ) { total, invoice ->
        total + invoice.jumlahDibayar.toBigInteger()
    }

    val totalPiutang = invoiceUnik.fold(
        BigInteger.ZERO
    ) { total, invoice ->
        total + invoice.sisaPiutang
    }

    fun rupiah(nilai: BigInteger): String {
        return "Rp${formatRupiah.format(nilai)}"
    }

    // =====================================================
    // ONBOARDING: OTOMATIS MENUJU FITUR YANG DISOROT
    // =====================================================

    LaunchedEffect(targetAktif, periodeValid) {

        val indeksTujuan = when (targetAktif) {
            "laporan-header" -> 0
            "laporan-periode" -> 1
            "laporan-total-penjualan" -> 2
            "laporan-ringkasan-pembayaran" -> 3
            "laporan-ekspor" -> 4
            "laporan-rincian-invoice" -> 5
            else -> -1
        }

        // Pastikan data laporan tersedia saat dipandu.
        if (indeksTujuan in 2..5 && !periodeValid) {
            namaPeriode = PeriodePenjualan.BULAN_INI.name
            mulaiInput = ""
            akhirInput = ""
            return@LaunchedEffect
        }

        if (indeksTujuan >= 0) {
            listState.animateScrollToItem(indeksTujuan)
        }
    }

    // =====================================================
    // TAMPILAN UTAMA LAPORAN
    // =====================================================

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(AccessColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // FITUR 1: HEADER LAPORAN

        item(key = "laporan-header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTarget("laporan-header")
            ) {
                SirabasPageHeader(
                    section = "Penjualan",
                    title = "Laporan penjualan",
                    description = "Pantau transaksi, pembayaran, dan piutang.",
                    badge = "Laporan"
                )
            }
        }

        // FITUR 2: FILTER PERIODE

        item(key = "laporan-periode") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTarget("laporan-periode"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "Periode laporan",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Box {
                    OutlinedButton(
                        onClick = {
                            menuTerbuka = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                periode.judul,
                                color = AccessColors.Ink
                            )

                            Text(
                                "▾",
                                color = AccessColors.Green
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuTerbuka,
                        onDismissRequest = {
                            menuTerbuka = false
                        }
                    ) {
                        PeriodePenjualan.values().forEach { pilihan ->
                            DropdownMenuItem(
                                text = {
                                    Text(pilihan.judul)
                                },
                                onClick = {
                                    namaPeriode = pilihan.name
                                    menuTerbuka = false
                                }
                            )
                        }
                    }
                }

                if (periode == PeriodePenjualan.RENTANG) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = mulaiInput,
                            onValueChange = {
                                mulaiInput = it
                            },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text("Dari")
                            },
                            placeholder = {
                                Text("dd/MM/yyyy")
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text
                            ),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = akhirInput,
                            onValueChange = {
                                akhirInput = it
                            },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text("Sampai")
                            },
                            placeholder = {
                                Text("dd/MM/yyyy")
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text
                            ),
                            singleLine = true
                        )
                    }
                }

                if (
                    mulai != null &&
                    akhir != null &&
                    periodeValid
                ) {
                    Text(
                        text = "${formatPanjang.format(mulai)} – " +
                                formatPanjang.format(akhir),
                        color = AccessColors.Muted,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = "Gunakan dd/MM/yyyy. Tanggal akhir harus sama atau sesudah tanggal mulai.",
                        color = warna.error,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (periodeValid) {

            // FITUR 3: TOTAL PENJUALAN

            item(key = "laporan-total-penjualan") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("laporan-total-penjualan"),
                    shape = RoundedCornerShape(20.dp),
                    color = warna.primaryContainer,
                    contentColor = warna.onPrimaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TOTAL PENJUALAN",
                            color = warna.onPrimaryContainer.copy(
                                alpha = 0.78f
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = rupiah(totalPenjualan),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "${invoiceUnik.size} invoice",
                            color = warna.onPrimaryContainer.copy(
                                alpha = 0.78f
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // FITUR 4: RINGKASAN PEMBAYARAN

            item(key = "laporan-ringkasan-pembayaran") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("laporan-ringkasan-pembayaran"),
                    color = warna.surface,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Ringkasan pembayaran",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        BarisRingkasanPenjualan(
                            "Sudah dibayar",
                            rupiah(totalDibayar)
                        )

                        HorizontalDivider(
                            color = AccessColors.Border
                        )

                        BarisRingkasanPenjualan(
                            "Sisa piutang",
                            rupiah(totalPiutang)
                        )
                    }
                }
            }

            // FITUR 5: EKSPOR EXCEL

            item(key = "laporan-ekspor") {
                Button(
                    onClick = {
                        if (mulai != null && akhir != null) {
                            onUnduhExcel(
                                mulai,
                                akhir,
                                invoiceUnik
                            )
                        }
                    },
                    enabled = invoiceUnik.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("laporan-ekspor"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccessColors.Green,
                        contentColor = warna.onPrimary
                    )
                ) {
                    Text("Unduh laporan Excel")
                }
            }

            // FITUR 6: RINCIAN INVOICE

            item(key = "laporan-rincian-invoice") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("laporan-rincian-invoice")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Rincian invoice",
                            color = warna.onBackground,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "${invoiceUnik.size} invoice dalam periode ini",
                            color = AccessColors.Muted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (invoiceUnik.isEmpty()) {
                item(key = "laporan-kosong") {
                    Text(
                        text = "Belum ada penjualan pada periode ini.",
                        color = AccessColors.Muted
                    )
                }
            }

            // DAFTAR INVOICE

            items(
                items = invoiceUnik,
                key = { it.nomor }
            ) { invoice ->

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = warna.surface,
                    contentColor = warna.onSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        warna.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BarisRingkasanPenjualan(
                            invoice.pelanggan,
                            rupiah(invoice.total)
                        )

                        Text(
                            text = "${invoice.nomor} · ${invoice.tanggal}",
                            color = AccessColors.Muted,
                            fontSize = 13.sp
                        )

                        Surface(
                            color = if (invoice.lunas) {
                                warna.secondaryContainer
                            } else {
                                warna.tertiaryContainer
                            },
                            contentColor = if (invoice.lunas) {
                                warna.onSecondaryContainer
                            } else {
                                warna.onTertiaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (invoice.lunas) {
                                    "Lunas"
                                } else {
                                    "Piutang · tersisa ${rupiah(invoice.sisaPiutang)}"
                                },
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================================
// BARIS RINGKASAN
// =====================================================

@Composable
private fun BarisRingkasanPenjualan(
    judul: String,
    nilai: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = judul,
            modifier = Modifier.weight(1f),
            color = AccessColors.Ink
        )

        Text(
            text = nilai,
            color = AccessColors.Ink,
            fontWeight = FontWeight.Bold
        )
    }
}

// =====================================================
// PREVIEW
// =====================================================

@Preview(
    name = "Petugas Penjualan · Laporan",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun LaporanPenjualanPreview() {

    val beras = ProdukPenjualanUi(
        kode = "PREMIUM-25-HIJAU",
        nama = "Beras Premium",
        kemasan = "25 kg hijau",
        satuanJual = "karung",
        stokTersedia = 12,
        hargaKatalog = 350_000L
    )

    val invoice = listOf(
        InvoicePenjualanUi(
            nomor = "INV/2026/002",
            tanggal = "11 November 2026",
            pelanggan = "MBG B",
            daftarItem = listOf(
                ItemPesananUi(
                    produk = beras,
                    jumlah = 2,
                    hargaSatuan = 350_000L
                )
            ),
            jumlahDibayar = 200_000L,
            metodePembayaran = "Cash"
        ),
        InvoicePenjualanUi(
            nomor = "INV/2026/001",
            tanggal = "10 November 2026",
            pelanggan = "MBG A",
            daftarItem = listOf(
                ItemPesananUi(
                    produk = beras,
                    jumlah = 3,
                    hargaSatuan = 350_000L
                )
            ),
            jumlahDibayar = 1_050_000L,
            metodePembayaran = "Transfer Bank"
        )
    )

    SIRABASTheme {
        LaporanPenjualanScreen(
            daftarInvoice = invoice,
            tanggalAcuan = requireNotNull(
                bacaTanggalInput("11/11/2026")
            ),
            onUnduhExcel = { _, _, _ -> }
        )
    }
}