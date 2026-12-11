
package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R
import com.stb.sirabas.ui.theme.SIRABASTheme

private enum class MenuPetugasPenjualan(
    val judul: String,
    val ikon: Int
) {
    BERANDA("Beranda", R.drawable.ic_nav_beranda),
    PENJUALAN("Penjualan", R.drawable.ic_nav_penjualan),
    LAPORAN("Laporan", R.drawable.ic_nav_laporan),
    AKUN("Akun", R.drawable.ic_nav_akun)
}

@Composable
fun PenjualanMainScreen(
    beranda: @Composable () -> Unit,
    penjualan: @Composable () -> Unit,
    laporan: @Composable () -> Unit,
    akun: @Composable () -> Unit,
    usernamePanduan: String = ""
) {
    var menuAktif by rememberSaveable {
        mutableStateOf(MenuPetugasPenjualan.BERANDA.name)
    }

    val stateHalaman = rememberSaveableStateHolder()
    val warna = MaterialTheme.colorScheme

    val tabPenjualan = MenuPetugasPenjualan.values()

    // DAFTAR SELURUH LANGKAH ONBOARDING PENJUALAN
    val menuPanduan = remember {

        listOf(

            // =====================================
            // 1. BERANDA
            // =====================================
            MenuPanduanSirabas(
                judul = "Beranda",
                ikon = R.drawable.ic_nav_beranda,
                penjelasan =
                    "Beranda merupakan halaman utama untuk melihat " +
                            "aktivitas penjualan, memantau grafik, memilih produk, " +
                            "dan membuat pesanan.",

                targetIsi = listOf(

                    TargetPanduanSirabas(
                        id = "beranda-header",
                        judul = "Informasi Beranda",
                        penjelasan =
                            "Bagian ini menampilkan identitas petugas " +
                                    "dan informasi halaman yang sedang dibuka."
                    ),

                    TargetPanduanSirabas(
                        id = "beranda-grafik",
                        judul = "Grafik Penjualan",
                        penjelasan =
                            "Grafik membantu melihat perkembangan " +
                                    "penjualan, pembayaran yang diterima, " +
                                    "dan sisa piutang."
                    ),

                    TargetPanduanSirabas(
                        id = "beranda-filter-kategori",
                        judul = "Filter Kategori Produk",
                        penjelasan =
                            "Gunakan filter ini untuk menampilkan " +
                                    "semua produk, hasil produksi, atau hasil samping."
                    ),

                    TargetPanduanSirabas(
                        id = "beranda-katalog",
                        judul = "Katalog Produk",
                        penjelasan =
                            "Bagian ini menampilkan katalog produk " +
                                    "yang tersedia untuk dijual. Pilih produk " +
                                    "dan masukkan jumlah pesanan."
                    ),

                    TargetPanduanSirabas(
                        id = "beranda-keranjang",
                        judul = "Keranjang dan Checkout",
                        penjelasan =
                            "Produk yang dipilih akan masuk ke keranjang. " +
                                    "Periksa jumlah dan total harga sebelum " +
                                    "melanjutkan ke proses Checkout."
                    )
                )
            ),

            // =====================================
            // 2. PENJUALAN
            // =====================================
            MenuPanduanSirabas(
                judul = "Penjualan",
                ikon = R.drawable.ic_nav_penjualan,
                penjelasan =
                    "Menu Penjualan digunakan untuk mengelola invoice, " +
                            "memeriksa pembayaran, dan memantau piutang pelanggan.",

                targetIsi = listOf(

                    TargetPanduanSirabas(
                        id = "penjualan-header",
                        judul = "Halaman Penjualan",
                        penjelasan =
                            "Halaman ini digunakan untuk melihat " +
                                    "dan mengelola transaksi penjualan."
                    ),

                    TargetPanduanSirabas(
                        id = "penjualan-pencarian",
                        judul = "Pencarian Invoice",
                        penjelasan =
                            "Gunakan pencarian untuk menemukan invoice " +
                                    "berdasarkan nomor invoice atau informasi pelanggan."
                    ),

                    TargetPanduanSirabas(
                        id = "penjualan-filter",
                        judul = "Filter Pembayaran",
                        penjelasan =
                            "Filter digunakan untuk membedakan invoice " +
                                    "yang lunas, belum lunas, atau masih memiliki piutang."
                    ),

                    TargetPanduanSirabas(
                        id = "penjualan-daftar-invoice",
                        judul = "Daftar Invoice",
                        penjelasan =
                            "Area ini menampilkan daftar transaksi. " +
                                    "Pilih salah satu invoice untuk melihat " +
                                    "rincian transaksi dan pembayaran."
                    )
                )
            ),

            // =====================================
            // 3. LAPORAN
            // =====================================
            MenuPanduanSirabas(
                judul = "Laporan",
                ikon = R.drawable.ic_nav_laporan,
                penjelasan =
                    "Menu Laporan digunakan untuk melihat ringkasan " +
                            "penjualan dan kondisi pembayaran dalam periode tertentu.",

                targetIsi = listOf(

                    TargetPanduanSirabas(
                        id = "laporan-header",
                        judul = "Halaman Laporan",
                        penjelasan =
                            "Halaman ini menyajikan informasi " +
                                    "dan ringkasan aktivitas penjualan."
                    ),

                    TargetPanduanSirabas(
                        id = "laporan-filter-periode",
                        judul = "Filter Periode",
                        penjelasan =
                            "Pilih periode laporan untuk melihat " +
                                    "transaksi berdasarkan rentang waktu tertentu."
                    ),

                    TargetPanduanSirabas(
                        id = "laporan-ringkasan",
                        judul = "Ringkasan Penjualan",
                        penjelasan =
                            "Bagian ini memperlihatkan ringkasan " +
                                    "nilai penjualan dan pembayaran."
                    ),

                    TargetPanduanSirabas(
                        id = "laporan-grafik",
                        judul = "Grafik Penjualan",
                        penjelasan =
                            "Gunakan grafik untuk memahami perkembangan " +
                                    "penjualan, pembayaran lunas, dan piutang."
                    ),

                    TargetPanduanSirabas(
                        id = "laporan-ekspor",
                        judul = "Ekspor Laporan",
                        penjelasan =
                            "Fitur ini digunakan untuk mengunduh " +
                                    "laporan penjualan dalam format Excel."
                    )
                )
            ),

            // =====================================
            // 4. AKUN
            // =====================================
            MenuPanduanSirabas(
                judul = "Akun",
                ikon = R.drawable.ic_nav_akun,
                penjelasan =
                    "Menu Akun digunakan untuk mengelola profil " +
                            "dan pengaturan aplikasi.",

                targetIsi = listOf(

                    TargetPanduanSirabas(
                        id = "akun-profil",
                        judul = "Profil Pengguna",
                        penjelasan =
                            "Bagian ini menampilkan identitas pengguna " +
                                    "yang sedang masuk ke aplikasi."
                    ),

                    TargetPanduanSirabas(
                        id = "akun-perusahaan",
                        judul = "Identitas Perusahaan",
                        penjelasan =
                            "Informasi nama, alamat, dan nomor telepon " +
                                    "perusahaan ditampilkan di bagian ini."
                    ),

                    TargetPanduanSirabas(
                        id = "akun-pengaturan",
                        judul = "Pengaturan Aplikasi",
                        penjelasan =
                            "Atur bahasa, mode gelap, dan ukuran teks " +
                                    "sesuai kebutuhan."
                    ),

                    TargetPanduanSirabas(
                        id = "akun-logout",
                        judul = "Keluar dari Akun",
                        penjelasan =
                            "Gunakan tombol ini untuk keluar dari akun " +
                                    "SIRABAS dengan konfirmasi terlebih dahulu."
                    )
                )
            )
        )
    }

    // Tombol kembali Android.
    BackHandler(
        enabled = menuAktif != MenuPetugasPenjualan.BERANDA.name
    ) {
        menuAktif = MenuPetugasPenjualan.BERANDA.name
    }

    // Provider membungkus seluruh halaman dan navigasi
    // agar posisi setiap komponen dapat dibaca oleh onboarding.
    PanduanTargetsProvider {

        Scaffold(
            modifier = Modifier.latarPanduan(),
            containerColor = warna.background,
            contentColor = warna.onBackground,

            bottomBar = {

                NavigasiPanduanSirabas(
                    username = usernamePanduan,
                    peran = "penjualan",
                    daftarMenu = menuPanduan,

                    indeksAktif = tabPenjualan.indexOfFirst {
                        it.name == menuAktif
                    },

                    onPilihMenu = { indeks ->
                        if (indeks in tabPenjualan.indices) {
                            menuAktif = tabPenjualan[indeks].name
                        }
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

                stateHalaman.SaveableStateProvider(
                    key = menuAktif
                ) {

                    when (menuAktif) {

                        MenuPetugasPenjualan.BERANDA.name -> {
                            beranda()
                        }

                        MenuPetugasPenjualan.PENJUALAN.name -> {
                            penjualan()
                        }

                        MenuPetugasPenjualan.LAPORAN.name -> {
                            laporan()
                        }

                        MenuPetugasPenjualan.AKUN.name -> {
                            akun()
                        }
                    }
                }
            }
        }
    }
}

// =============================================
// PREVIEW
// =============================================

@Composable
private fun ContohNavigasiPenjualan() {

    PenjualanMainScreen(
        beranda = {
            IsiPreviewNavigasi("Beranda Penjualan")
        },

        penjualan = {
            IsiPreviewNavigasi("Penjualan")
        },

        laporan = {
            IsiPreviewNavigasi("Laporan Penjualan")
        },

        akun = {
            IsiPreviewNavigasi("Akun")
        }
    )
}

@Composable
private fun IsiPreviewNavigasi(
    judul: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),

        contentAlignment = Alignment.TopStart
    ) {

        Text(
            text = judul,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(
    name = "Navigasi Penjualan - Terang",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PenjualanTerangPreview() {

    SIRABASTheme(darkTheme = false) {
        ContohNavigasiPenjualan()
    }
}

@Preview(
    name = "Navigasi Penjualan - Gelap",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PenjualanGelapPreview() {

    SIRABASTheme(darkTheme = true) {
        ContohNavigasiPenjualan()
    }
}
