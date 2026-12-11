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
    var pesanProduksi by rememberSaveable { mutableStateOf<String?>(null) }
    pesanProduksi?.let { pesan ->
        DialogPesanSirabas("Pemberitahuan", pesan, onTutup = { pesanProduksi = null })
    }

    var tabTerpilih by rememberSaveable {
        mutableStateOf(ProductionTab.BERANDA.name)
    }

    var halamanProduksi by rememberSaveable {
        mutableStateOf("menu")
    }

    PanduanTargetsProvider {
        // Mengikuti target panduan dan membuka halaman Produksi yang sesuai.
        val targetPanduanAktif = LocalPanduanTargetAktif.current.value

        LaunchedEffect(targetPanduanAktif, tabTerpilih) {
            if (tabTerpilih != ProductionTab.PRODUKSI.name) {
                return@LaunchedEffect
            }

            when {
                targetPanduanAktif == "nav:${ProductionTab.PRODUKSI.ordinal}" -> {
                    halamanProduksi = "menu"
                }

                targetPanduanAktif?.startsWith("produksi-menu-") == true -> {
                    halamanProduksi = "menu"
                }

                targetPanduanAktif == "bahan-list-header" ||
                        targetPanduanAktif == "bahan-list-tambah" -> {
                    halamanProduksi = "bahan"
                }

                targetPanduanAktif?.startsWith("produksi-hasil-") == true -> {
                    halamanProduksi = "hasil"
                }

                targetPanduanAktif?.startsWith("produksi-retur-form-") == true -> {
                    halamanProduksi = "tambah_retur"
                }

                targetPanduanAktif?.startsWith("produksi-retur-") == true -> {
                    halamanProduksi = "retur"
                }

                targetPanduanAktif?.startsWith("form-bahan-") == true -> {
                    halamanProduksi = "tambah_bahan"
                }
            }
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

            val sisa = hitungSisaLotBahanProduksi(
                bahan = bahan,
                daftarBatch = semuaBatch
            )

            if (sisa.compareTo(BigDecimal.ZERO) > 0) {
                bahan.copy(
                    beratKg = sisa.toDouble()
                )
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
            modifier = Modifier.latarPanduan(),
            containerColor = warna.background,
            contentColor = warna.onBackground,
            bottomBar = {
                val tabProduksi = ProductionTab.values()

                val menuPanduan = tabProduksi.map { tab ->
                    val penjelasan = when (tab) {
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

                    val targetIsi = when (tab) {
                        ProductionTab.BERANDA -> listOf(
                            TargetPanduanSirabas(
                                id = "beranda-header",
                                judul = "Beranda Produksi",
                                penjelasan = "Menampilkan identitas halaman, nama petugas, dan tanggal aktivitas."
                            ),
                            TargetPanduanSirabas(
                                id = "beranda-penerimaan-hari-ini",
                                judul = "Penerimaan Hari Ini",
                                penjelasan = "Menampilkan total bahan baku yang diterima hari ini, jumlah transaksi, dan stok bahan baku tersedia."
                            ),
                            TargetPanduanSirabas(
                                id = "beranda-tugas-label",
                                judul = "Tugas Label",
                                penjelasan = "Menampilkan jumlah tugas label atau lot yang perlu ditindaklanjuti. Ketuk kartu untuk membuka proses produksi."
                            ),
                            TargetPanduanSirabas(
                                id = "beranda-draf-penerimaan",
                                judul = "Draf Penerimaan",
                                penjelasan = "Menampilkan berat bahan baku dalam draf penerimaan. Ketuk kartu untuk membuka penerimaan bahan baku."
                            ),
                            TargetPanduanSirabas(
                                id = "beranda-grafik",
                                judul = "Grafik Produksi",
                                penjelasan = "Menampilkan perkembangan bahan baku, hasil utama, dan hasil samping selama tujuh hari terakhir. Sentuh grafik untuk melihat rincian per hari."
                            ),
                            TargetPanduanSirabas(
                                id = "beranda-pesanan",
                                judul = "Pesanan Perlu Disiapkan",
                                penjelasan = "Menampilkan bagian pesanan dari Penjualan yang perlu disiapkan oleh petugas Produksi."
                            ),
                            TargetPanduanSirabas(
                                id = "produksi-beranda-persiapan-pemindai",
                                judul = "Persiapan dan Pemindaian",
                                penjelasan = "Membuka daftar pesanan untuk memindai label setiap karung, memeriksa jumlah, dan menyiapkan barang untuk pengiriman."
                            )
                        )

                        ProductionTab.PRODUKSI -> listOf(
                            TargetPanduanSirabas(
                                id = "produksi-menu-header",
                                judul = "Menu Kegiatan Produksi",
                                penjelasan = "Halaman ini menyediakan pilihan kegiatan operasional produksi."
                            ),
                            TargetPanduanSirabas(
                                id = "produksi-menu-bahan",
                                judul = "Bahan Baku Masuk",
                                penjelasan = "Pilih bagian ini untuk melihat dan mencatat penerimaan beras atau gabah dari pemasok."
                            ),
                            TargetPanduanSirabas(
                                id = "bahan-list-header",
                                judul = "Daftar Bahan Baku",
                                penjelasan = "Halaman ini menampilkan catatan penerimaan bahan baku yang sudah dimasukkan."
                            ),
                            TargetPanduanSirabas(
                                id = "bahan-list-tambah",
                                judul = "Tambah Bahan Masuk",
                                penjelasan = "Tekan tombol ini untuk membuat catatan penerimaan bahan baku baru."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-header",
                                judul = "Form Penerimaan",
                                penjelasan = "Form ini digunakan untuk mencatat informasi bahan baku yang diterima."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-jenis",
                                judul = "Jenis Bahan Baku",
                                penjelasan = "Pilih jenis bahan baku yang diterima, yaitu Gabah atau Beras."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-pemasok",
                                judul = "Nama Pemasok",
                                penjelasan = "Masukkan nama pemasok atau pilih dari daftar pemasok yang tersedia."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-daerah",
                                judul = "Asal Daerah",
                                penjelasan = "Masukkan daerah asal bahan baku yang diterima."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-tanggal",
                                judul = "Tanggal Masuk",
                                penjelasan = "Catat tanggal penerimaan bahan baku dengan format yyyy-MM-dd."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-berat",
                                judul = "Berat Masuk",
                                penjelasan = "Masukkan berat bahan baku yang diterima dalam satuan kilogram."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-pengujian",
                                judul = "Pengujian Bahan Baku",
                                penjelasan = "Bagian ini digunakan untuk mencatat hasil pengujian kualitas bahan baku."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-kadar-air",
                                judul = "Kadar Air",
                                penjelasan = "Masukkan hasil pengujian kadar air dalam bentuk persentase."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-derajat-sosoh",
                                judul = "Derajat Sosoh",
                                penjelasan = "Masukkan hasil pengujian derajat sosoh dalam bentuk persentase."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-broken",
                                judul = "Broken",
                                penjelasan = "Masukkan persentase beras patah berdasarkan hasil pengujian."
                            ),
                            TargetPanduanSirabas(
                                id = "form-bahan-simpan",
                                judul = "Simpan Penerimaan",
                                penjelasan = "Setelah seluruh data wajib terisi dan valid, tekan tombol ini untuk menyimpan penerimaan bahan baku."
                            ),
                            TargetPanduanSirabas("produksi-menu-hasil", "Hasil produksi", "Buka pencatatan hasil pengolahan bahan baku."),
                            TargetPanduanSirabas("produksi-hasil-header", "Pencatatan hasil", "Pilih lot bahan baku untuk membuka kolom berat bahan, hasil utama dan hasil samping."),
                            TargetPanduanSirabas("produksi-hasil-lot", "Lot bahan baku", "Pilih lot yang tersedia sebelum mencatat hasil produksi."),
                            TargetPanduanSirabas("produksi-menu-retur", "Produk retur", "Buka daftar produk yang dikembalikan pelanggan."),
                            TargetPanduanSirabas("produksi-retur-header", "Daftar retur", "Lihat stok untuk produksi ulang dan riwayat retur."),
                            TargetPanduanSirabas("produksi-retur-tambah", "Catat retur", "Buka formulir pencatatan retur."),
                            TargetPanduanSirabas("produksi-retur-form-header", "Form retur", "Isi pelanggan dan data produk yang dikembalikan."),
                            TargetPanduanSirabas("produksi-retur-form-alasan", "Alasan retur", "Catat alasan barang dikembalikan sebelum menyimpan formulir.")
                        )

                        ProductionTab.STOK -> listOf(
                            TargetPanduanSirabas("produksi-stok-header", "Gudang", "Pantau stok bahan baku dan hasil produksi."),
                            TargetPanduanSirabas("produksi-stok-filter", "Filter stok", "Pilih kategori stok atau riwayat yang ingin ditampilkan.")
                        )

                        ProductionTab.LAPORAN -> listOf(
                            TargetPanduanSirabas("produksi-laporan-header", "Laporan produksi", "Buka laporan kegiatan produksi."),
                            TargetPanduanSirabas("produksi-laporan-jenis", "Jenis laporan", "Pilih data produksi yang ingin diunduh."),
                            TargetPanduanSirabas("produksi-laporan-periode", "Periode laporan", "Tentukan periode data yang ingin ditampilkan."),
                            TargetPanduanSirabas("produksi-laporan-unduh", "Unduh Excel", "Simpan laporan produksi sesuai periode yang dipilih.")
                        )

                        ProductionTab.AKUN -> emptyList()
                    }

                    MenuPanduanSirabas(
                        judul = tab.judul,
                        ikon = tab.ikon,
                        penjelasan = penjelasan,
                        targetIsi = targetIsi,
                        gunakanTargetIsiSaja = tab != ProductionTab.AKUN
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
                                                pesanProduksi = "Lot bahan tidak ditemukan."

                                                return@simpan
                                            }

                                            val sisaLot = hitungSisaLotBahanProduksi(
                                                bahan = bahan,
                                                daftarBatch = semuaBatch
                                            )

                                            val totalHasil =
                                                isian.beratUtama + isian.beratSamping

                                            val tidakValid =
                                                isian.beratInput.compareTo(BigDecimal.ZERO) <= 0 ||
                                                        isian.beratInput > sisaLot ||
                                                        isian.beratUtama.compareTo(BigDecimal.ZERO) < 0 ||
                                                        isian.beratSamping.compareTo(BigDecimal.ZERO) < 0 ||
                                                        totalHasil.compareTo(BigDecimal.ZERO) <= 0 ||
                                                        totalHasil > isian.beratInput

                                            if (tidakValid) {
                                                pesanProduksi = "Periksa sisa bahan dan berat hasil produksi."

                                                return@simpan
                                            }

                                            val nomorTerbesar = semuaBatch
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
                                                pesanProduksi = "Hasil produksi tersimpan."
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
}

private fun hitungSisaLotBahanProduksi(
    bahan: BahanBakuUi,
    daftarBatch: List<BatchProduksiUi>
): BigDecimal {

    val totalTerpakai = daftarBatch
        .filter { batch ->
            batch.kodeBahan == bahan.kode
        }
        .fold(BigDecimal.ZERO) { total, batch ->
            total + batch.beratInput
        }

    return bahan.beratKg.toBigDecimal() - totalTerpakai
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .panduanTarget("produksi-menu-header").pembatasHeader(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .panduanTarget("produksi-menu-bahan")
        ) {
            KartuMenuUtamaProduksi(
                nomor = "01",
                judul = "Bahan Baku Masuk",
                deskripsi = "Catat penerimaan beras atau gabah dari pemasok.",
                onClick = onBahanMasuk
            )
        }

        KartuMenuUtamaProduksi(
            nomor = "02",
            judul = "Hasil Produksi",
            deskripsi = "Catat pemakaian bahan, hasil utama, hasil samping, dan susut.",
            onClick = onHasilProduksi,
            modifier = Modifier.panduanTargetScroll("produksi-menu-hasil")
        )

        KartuMenuUtamaProduksi(
            nomor = "03",
            judul = "Retur",
            deskripsi = "Catat produk yang dikembalikan pelanggan.",
            onClick = onRetur,
            modifier = Modifier.panduanTargetScroll("produksi-menu-retur")
        )
    }
}

@Composable
private fun KartuMenuUtamaProduksi(
    nomor: String,
    judul: String,
    deskripsi: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val warna = MaterialTheme.colorScheme

    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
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
