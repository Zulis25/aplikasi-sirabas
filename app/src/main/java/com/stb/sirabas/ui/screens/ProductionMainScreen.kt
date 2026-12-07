package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R
import com.stb.sirabas.ui.theme.SIRABASTheme
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProductionTab(
    val judul: String,
    val ikon: Int
) {
    BERANDA("Beranda", R.drawable.ic_nav_beranda),
    PRODUKSI("Produksi", R.drawable.ic_nav_produksi),
    STOK("Stok", R.drawable.ic_nav_stok),
    LAPORAN("Laporan", R.drawable.ic_nav_laporan),
    AKUN("Akun", R.drawable.ic_nav_akun)
}

@Composable
fun ProductionMainScreen(
    dataBeranda: ProductionHomeUi? = null,
    dataBahanBaku: List<BahanBakuUi>? = null,
    dataBatch: List<BatchProduksiUi>? = null,
    dataProduk: List<com.stb.sirabas.data.remote.ProductDto> = emptyList(),
    dataScanPending: List<com.stb.sirabas.data.remote.PendingProductionScanDto> = emptyList(),
    daftarPemasokObj: List<com.stb.sirabas.data.remote.SupplierDto> = emptyList(),
    daftarPelanggan: List<String> = emptyList(),
    onSimpanBahanBaku: ((BahanBakuUi) -> Unit)? = null,
    onSimpanBatch: ((BatchProduksiUi) -> Unit)? = null,
    onScanBerhasil: (suspend (String, String) -> Boolean)? = null,
    onKonfirmasiBarangKeluar: (suspend (String, List<String>) -> Boolean)? = null,
    usernamePanduan: String = "",
    halamanAkun: @Composable () -> Unit = {
        ProductionSectionScreen(
            judul = "Akun",
            deskripsi = "Kelola profil dan pengaturan akun Anda."
        )
    }
) {
    val warna = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun tampilkanPesan(
        teks: String,
        durasi: SnackbarDuration = SnackbarDuration.Short
    ) {
        scope.launch {
            snackbarHostState.showSnackbar(
                message = teks,
                duration = durasi,
                withDismissAction = true
            )
        }
    }

    var tabTerpilih by rememberSaveable {
        mutableStateOf(ProductionTab.BERANDA.name)
    }

    var halamanProduksi by rememberSaveable {
        mutableStateOf("menu")
    }

    val penyimpanState = rememberSaveableStateHolder()

    // Data bersama untuk tab Produksi, Beranda, dan Stok.
    val penerimaanBaru = remember {
        mutableStateListOf<BahanBakuUi>()
    }

    val batchProduksi = remember {
        mutableStateListOf<BatchProduksiUi>()
    }

    val hasilPindai = remember {
        androidx.compose.runtime.mutableStateMapOf<String, KarungDipindaiUi>()
    }

    LaunchedEffect(dataScanPending) {
        hasilPindai.clear()
        dataScanPending.forEach { scan ->
            hasilPindai[scan.kode_karung] = KarungDipindaiUi(
                nomorPesanan = scan.nomor_invoice,
                namaProduk = scan.nama_produk.orEmpty(),
                kemasan = scan.kemasan.orEmpty()
            )
        }
    }


    var pesananDiperiksa by remember {
        mutableStateOf<NotifikasiPesananProduksiUi?>(null)
    }
    var sedangKonfirmasi by remember { mutableStateOf(false) }

    pesananDiperiksa?.let { pesanan ->
        val karungPesanan = hasilPindai.filterValues {
            it.nomorPesanan == pesanan.nomorPesanan
        }

        DialogPeriksaKarung(
            pesanan = pesanan,
            karungPesanan = karungPesanan,
            sedangKonfirmasi = sedangKonfirmasi,
            konfirmasiTersedia = onKonfirmasiBarangKeluar != null,
            onKembali = { pesananDiperiksa = null },
            onKonfirmasi = {
                val nomor = pesanan.nomorPesanan
                val kode = karungPesanan.keys.sorted()
                val konfirmasi = onKonfirmasiBarangKeluar
                if (konfirmasi != null && !sedangKonfirmasi) {
                    scope.launch {
                        sedangKonfirmasi = true
                        try {
                            if (konfirmasi(nomor, kode)) {
                                hasilPindai.filterValues {
                                    it.nomorPesanan == nomor
                                }.keys.forEach(hasilPindai::remove)
                                pesananDiperiksa = null
                            }
                        } finally {
                            sedangKonfirmasi = false
                        }
                    }
                }
            }
        )
    }

    val daftarRetur = remember {
        mutableStateListOf<ProdukReturUi>()
    }

    val semuaPenerimaan = dataBahanBaku.orEmpty() + penerimaanBaru

    val semuaBatch = (dataBatch.orEmpty() + batchProduksi).distinctBy { it.kode }

    val lotSiapProduksi = semuaPenerimaan.mapNotNull { bahan ->
        val sisa = sisaLotKg(bahan, semuaBatch)

        if (sisa.signum() > 0) {
            bahan.copy(beratKg = sisa.toDouble())
        } else {
            null
        }
    }

    val totalBahanTerpakai = semuaBatch.fold(
        BigDecimal.ZERO
    ) { jumlah, batch ->
        jumlah + batch.beratInput
    }

    val stokTerkiniKg = semuaPenerimaan.sumOf { it.sisaLot }

    val berandaTerbaru = dataBeranda?.copy(
        stokBahanBakuKg = stokTerkiniKg,
        jumlahTugasLabel = semuaBatch.size
    )

    val nomorBahanTerbesar = semuaPenerimaan
        .mapNotNull {
            it.kode.removePrefix("BM/").toIntOrNull()
        }
        .maxOrNull() ?: 0

    val kodeBahanBerikutnya = "BM/" +
            (nomorBahanTerbesar + 1).toString().padStart(3, '0')

    val kodeReturBerikutnya = "RT/" +
            (daftarRetur.size + 1).toString().padStart(3, '0')

    val pilihanProdukRetur = listOf(
        "Premium" to "5 kg",
        "Premium" to "10 kg",
        "Premium" to "25 kg hijau",
        "Premium" to "25 kg biru",
        "Medium" to "25 kg",
        "Beras" to "50 kg"
    )

    fun kembaliDariProduksi() {
        halamanProduksi = when (halamanProduksi) {
            "tambah_bahan" -> "bahan"
            "tambah_retur" -> "retur"
            else -> "menu"
        }
    }

    BackHandler(
        enabled = tabTerpilih != ProductionTab.BERANDA.name
    ) {
        if (
            tabTerpilih == ProductionTab.PRODUKSI.name &&
            halamanProduksi != "menu"
        ) {
            kembaliDariProduksi()
        } else {
            tabTerpilih = ProductionTab.BERANDA.name
        }
    }

    Scaffold(
        containerColor = warna.background,
        contentColor = warna.onBackground,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = warna.inverseSurface,
                    contentColor = warna.inverseOnSurface
                )
            }
        },
        bottomBar = {
            val tabProduksi = ProductionTab.values()

            val menuPanduan = tabProduksi.map { tab ->
                MenuPanduanSirabas(
                    judul = tab.judul,
                    ikon = tab.ikon,
                    penjelasan = when (tab) {
                        ProductionTab.BERANDA ->
                            "Pantau penerimaan hari ini dan buka pesanan dari Penjualan yang perlu disiapkan."

                        ProductionTab.PRODUKSI ->
                            "Di sini kamu mencatat bahan baku masuk, hasil produksi, dan retur."

                        ProductionTab.STOK ->
                            "Lihat persediaan hasil utama per kemasan, hasil samping, dan riwayat produksi."

                        ProductionTab.LAPORAN ->
                            "Pilih jenis dan periode laporan produksi, lalu unduh hasilnya dalam format Excel."

                        ProductionTab.AKUN ->
                            "Edit profil, atur mode gelap, lihat informasi SIRABAS, atau keluar dari akun."
                    }
                )
            }

            NavigasiPanduanSirabas(
                username = usernamePanduan,
                peran = "produksi",
                daftarMenu = menuPanduan,
                indeksAktif = tabProduksi.indexOfFirst { it.name == tabTerpilih },
                onPilihMenu = { indeks ->
                    val tab = tabProduksi[indeks]
                    if (tab == ProductionTab.PRODUKSI) {
                        halamanProduksi = "menu"
                    }
                    tabTerpilih = tab.name
                }
            )
        }
    ) { paddingHalaman ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingHalaman)
                .consumeWindowInsets(paddingHalaman),
            color = warna.background,
            contentColor = warna.onBackground
        ) {
            penyimpanState.SaveableStateProvider(
                key = tabTerpilih
            ) {
                when (tabTerpilih) {
                    ProductionTab.BERANDA.name -> {
                        ProductionHomeScreen(
                            data = berandaTerbaru,
                            batchProduksi = semuaBatch,
                            hasilPindai = hasilPindai,
                            onBukaTugasLabel = {
                                tabTerpilih = ProductionTab.PRODUKSI.name
                                halamanProduksi = "hasil"
                            },
                            onBukaDraf = {
                                tabTerpilih = ProductionTab.PRODUKSI.name
                                halamanProduksi = "bahan"
                            },
                            onScanBerhasil = onScanBerhasil,
                            onPeriksaPengiriman = { pesanan ->
                                pesananDiperiksa = pesanan
                            }
                        )
                    }

                    ProductionTab.PRODUKSI.name -> {
                        when (halamanProduksi) {
                            "menu" -> {
                                MenuUtamaProduksi(
                                    onBahanMasuk = {
                                        halamanProduksi = "bahan"
                                    },
                                    onHasilProduksi = {
                                        halamanProduksi = "hasil"
                                    },
                                    onRetur = {
                                        halamanProduksi = "retur"
                                    }
                                )
                            }

                            "bahan" -> {
                                Column(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    SirabasBackButton(
                                        onClick = {
                                            halamanProduksi = "menu"
                                        },
                                        label = "Menu Produksi",
                                        modifier = Modifier.padding(
                                            start = 8.dp
                                        )
                                    )

                                    HorizontalDivider(
                                        color = warna.outlineVariant
                                    )

                                    Box(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        BahanBakuScreen(
                                            data = semuaPenerimaan,
                                            onTambah = {
                                                halamanProduksi =
                                                    "tambah_bahan"
                                            }
                                        )
                                    }
                                }
                            }

                            "tambah_bahan" -> {
                                FormBahanBakuScreen(
                                    kodeBaru = kodeBahanBerikutnya,
                                    daftarPemasokObj = daftarPemasokObj,
                                    daftarPemasok = semuaPenerimaan.map { it.supplier }.filter { it.isNotBlank() }.distinct(),
                                    daftarDaerah = semuaPenerimaan.map { it.asalDaerah }.filter { it.isNotBlank() }.distinct(),
                                    onKembali = {
                                        halamanProduksi = "bahan"
                                    },
                                    onSimpan = { bahan ->
                                        if (
                                            halamanProduksi ==
                                            "tambah_bahan"
                                        ) {
                                            if (onSimpanBahanBaku != null) {
                                                onSimpanBahanBaku(bahan)
                                            } else {
                                                penerimaanBaru.add(bahan)
                                            }
                                            halamanProduksi = "bahan"
                                        }
                                    }
                                )
                            }

                            "hasil" -> {
                                HitungProduksiScreen(
                                    bahanTersedia = lotSiapProduksi,
                                    onKembali = {
                                        halamanProduksi = "menu"
                                    },
                                    onKonfirmasi = simpan@{ isian ->
                                        if (
                                            halamanProduksi != "hasil"
                                        ) {
                                            return@simpan
                                        }

                                        val bahan =
                                            semuaPenerimaan.firstOrNull {
                                                it.kode == isian.kodeBahan
                                            }

                                        if (bahan == null) {
                                            tampilkanPesan("Lot bahan tidak ditemukan.")

                                            return@simpan
                                        }

                                        val sisaLot = sisaLotKg(
                                            bahan,
                                            batchProduksi
                                        )

                                        val totalHasil =
                                            isian.beratUtama +
                                                    isian.beratSamping

                                        val tidakValid =
                                            isian.beratInput.signum() <= 0 ||
                                                    isian.beratInput > sisaLot ||
                                                    isian.beratUtama.signum() < 0 ||
                                                    isian.beratSamping.signum() < 0 ||
                                                    totalHasil.signum() <= 0 ||
                                                    totalHasil > isian.beratInput

                                        if (tidakValid) {
                                            tampilkanPesan(
                                                "Periksa sisa bahan dan berat hasil produksi.",
                                                SnackbarDuration.Long
                                            )

                                            return@simpan
                                        }

                                        val nomorTerbesar = batchProduksi
                                            .mapNotNull {
                                                it.kode
                                                    .removePrefix("PR/")
                                                    .toIntOrNull()
                                            }
                                            .maxOrNull() ?: 0

                                        val kodeBatch = "PR/" +
                                                (nomorTerbesar + 1)
                                                    .toString()
                                                    .padStart(3, '0')

                                        val batchBaru = isian.copy(
                                            kode = kodeBatch
                                        )
                                        if (onSimpanBatch != null) {
                                            onSimpanBatch(batchBaru)
                                        } else {
                                            batchProduksi.add(batchBaru)
                                            tampilkanPesan(
                                                "Hasil produksi tersimpan.",
                                                SnackbarDuration.Long
                                            )
                                        }

                                        halamanProduksi = "menu"
                                    }
                                )
                            }

                            "retur" -> {
                                Column(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    SirabasBackButton(
                                        onClick = {
                                            halamanProduksi = "menu"
                                        },
                                        label = "Menu Produksi",
                                        modifier = Modifier.padding(
                                            start = 8.dp
                                        )
                                    )

                                    HorizontalDivider(
                                        color = warna.outlineVariant
                                    )

                                    Box(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ProdukReturScreen(
                                            daftarRetur = daftarRetur,
                                            onTambahRetur = {
                                                halamanProduksi =
                                                    "tambah_retur"
                                            }
                                        )
                                    }
                                }
                            }

                            "tambah_retur" -> {
                                FormProdukReturScreen(
                                    kodeRetur = kodeReturBerikutnya,
                                    tanggal = SimpleDateFormat(
                                        "yyyy-MM-dd",
                                        Locale.ROOT
                                    ).format(Date()),
                                    pilihanProduk = pilihanProdukRetur,
                                    daftarPelanggan = daftarPelanggan,
                                    onKembali = {
                                        halamanProduksi = "retur"
                                    },
                                    onSimpan = { retur ->
                                        if (
                                            halamanProduksi ==
                                            "tambah_retur"
                                        ) {
                                            daftarRetur.add(retur)
                                            halamanProduksi = "retur"
                                        }
                                    }
                                )
                            }
                        }
                    }

                    ProductionTab.STOK.name -> {
                        StokBahanBakuScreen(
                            stokTersediaKg = stokTerkiniKg,
                            penerimaanBaru = semuaPenerimaan,
                            batchProduksi = semuaBatch,
                            produkKatalog = dataProduk
                        )
                    }

                    ProductionTab.LAPORAN.name -> {
                        LaporanProduksiDenganExcel(
                            penerimaan = semuaPenerimaan,
                            batchProduksi = semuaBatch
                        )
                    }

                    ProductionTab.AKUN.name -> {
                        halamanAkun()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuUtamaProduksi(
    onBahanMasuk: () -> Unit,
    onHasilProduksi: () -> Unit,
    onRetur: () -> Unit
) {
    val warna = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "SIRABAS  /  OPERASIONAL",
                color = warna.primary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "Kegiatan produksi",
                color = warna.onBackground,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Pilih proses yang ingin dikerjakan.",
                color = warna.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }

        KartuMenuUtamaProduksi(
            nomor = "01",
            judul = "Bahan Baku Masuk",
            deskripsi = "Catat penerimaan beras atau gabah dari pemasok.",
            onClick = onBahanMasuk
        )

        KartuMenuUtamaProduksi(
            nomor = "02",
            judul = "Hasil Produksi",
            deskripsi = "Catat pemakaian bahan, hasil utama, hasil samping, dan susut.",
            onClick = onHasilProduksi
        )

        KartuMenuUtamaProduksi(
            nomor = "03",
            judul = "Retur",
            deskripsi = "Catat produk yang dikembalikan pelanggan.",
            onClick = onRetur
        )
    }
}

@Composable
private fun KartuMenuUtamaProduksi(
    nomor: String,
    judul: String,
    deskripsi: String,
    onClick: () -> Unit
) {
    val warna = MaterialTheme.colorScheme

    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = warna.surface,
            contentColor = warna.onSurface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = warna.primaryContainer,
                contentColor = warna.onPrimaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = nomor,
                    modifier = Modifier.padding(
                        horizontal = 11.dp,
                        vertical = 9.dp
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = judul,
                    color = warna.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = deskripsi,
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 19.sp
                )

                Text(
                    text = "Buka kegiatan  ›",
                    color = warna.primary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun tanggalBerandaUntukProduksi(
    tanggal: String
): String? {
    val teks = tanggal.trim()

    if (Regex("""\d{4}-\d{2}-\d{2}""").matches(teks)) {
        return teks
    }

    val formatBeranda = SimpleDateFormat(
        "d MMMM yyyy",
        Locale.forLanguageTag("id-ID")
    ).apply {
        isLenient = false
    }

    val formatData = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.ROOT
    )

    return runCatching {
        formatBeranda.parse(teks)?.let {
            formatData.format(it)
        }
    }.getOrNull()
}

@Composable
private fun ProductionSectionScreen(
    judul: String,
    deskripsi: String
) {
    val warna = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = judul,
            color = warna.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider(
            color = warna.outlineVariant
        )

        Text(
            text = deskripsi,
            color = warna.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )
    }
}

@Preview(
    name = "Navigasi Produksi · Terang",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun ProductionMainScreenPreview() {
    SIRABASTheme(darkTheme = false) {
        ContohNavigasiProduksi()
    }
}

@Preview(
    name = "Navigasi Produksi · Gelap",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun ProductionMainScreenDarkPreview() {
    SIRABASTheme(darkTheme = true) {
        ContohNavigasiProduksi()
    }
}

@Composable
private fun ContohNavigasiProduksi() {
    val bahan = contohBahanBaku()

    ProductionMainScreen(
        dataBahanBaku = bahan,
        dataBeranda = ProductionHomeUi(
            namaPetugas = "Dedi",
            tanggal = "18 November 2026",
            penerimaanHariIniKg = 0.0,
            jumlahPenerimaan = 0,
            stokBahanBakuKg = bahan.sumOf { it.beratKg },
            jumlahTugasLabel = 0,
            drafPenerimaanKg = 0.0,
            pesanan = emptyList()
        )
    )
}