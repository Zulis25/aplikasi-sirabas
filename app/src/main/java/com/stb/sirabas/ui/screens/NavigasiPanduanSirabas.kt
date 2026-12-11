package com.stb.sirabas.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import java.util.Locale
import kotlin.math.roundToInt

internal data class TargetPanduanSirabas(
    val id: String,
    val judul: String,
    val penjelasan: String
)

internal data class MenuPanduanSirabas(
    val judul: String,
    val ikon: Int,
    val penjelasan: String,
    val targetIsi: List<TargetPanduanSirabas> = emptyList(),
    val gunakanTargetIsiSaja: Boolean = false
)

private data class LangkahTurSirabas(
    val indeksMenu: Int,
    val targetId: String,
    val judul: String,
    val penjelasan: String
)

private const val UNDANGAN_TUR = -2
private const val TUR_SELESAI = -1

// =====================================================
// TARGET BAWAAN SETIAP MENU
// =====================================================

private fun targetBawaanUntukMenu(
    judulMenu: String
): List<TargetPanduanSirabas> {

    val nama = judulMenu.trim().lowercase(Locale.ROOT)

    return when {

        // BERANDA

        nama.contains("beranda") -> listOf(

            TargetPanduanSirabas(
                id = "beranda-header",
                judul = "Header Beranda",
                penjelasan = "Bagian ini menampilkan identitas halaman beranda penjualan."
            ),

            TargetPanduanSirabas(
                id = "beranda-grafik",
                judul = "Grafik Penjualan",
                penjelasan = "Grafik ini membantu melihat perkembangan penjualan harian."
            ),

            TargetPanduanSirabas(
                id = "beranda-filter-kategori",
                judul = "Filter Kategori",
                penjelasan = "Gunakan filter untuk melihat semua produk, hasil produksi, atau hasil samping."
            ),

            TargetPanduanSirabas(
                id = "beranda-katalog",
                judul = "Katalog Produk",
                penjelasan = "Bagian ini menampilkan produk yang dapat dipilih untuk dimasukkan ke keranjang."
            ),

            TargetPanduanSirabas(
                id = "beranda-keranjang",
                judul = "Keranjang dan Checkout",
                penjelasan = "Lihat pesanan dan lanjutkan proses checkout dari bagian ini."
            )
        )

        // LAPORAN HARUS SEBELUM PENJUALAN


        nama.contains("laporan") -> listOf(

            TargetPanduanSirabas(
                id = "laporan-header",
                judul = "Header Laporan",
                penjelasan = "Halaman ini menampilkan informasi laporan penjualan."
            ),

            TargetPanduanSirabas(
                id = "laporan-periode",
                judul = "Filter Periode",
                penjelasan = "Pilih bulan ini, tiga bulan terakhir, tahun ini, atau rentang tanggal."
            ),

            TargetPanduanSirabas(
                id = "laporan-total-penjualan",
                judul = "Total Penjualan",
                penjelasan = "Menampilkan total nilai seluruh invoice dalam periode yang dipilih."
            ),

            TargetPanduanSirabas(
                id = "laporan-ringkasan-pembayaran",
                judul = "Ringkasan Pembayaran",
                penjelasan = "Menampilkan total pembayaran yang sudah diterima dan sisa piutang."
            ),

            TargetPanduanSirabas(
                id = "laporan-ekspor",
                judul = "Unduh Excel",
                penjelasan = "Gunakan tombol ini untuk mengunduh laporan sesuai periode yang dipilih."
            ),

            TargetPanduanSirabas(
                id = "laporan-rincian-invoice",
                judul = "Rincian Invoice",
                penjelasan = "Melihat daftar invoice, pelanggan, tanggal, nominal, dan status pembayaran."
            )
        )


        // AKUN

        nama.contains("akun") || nama.contains("account") -> listOf(

            TargetPanduanSirabas(
                id = "akun-header",
                judul = "Header Akun",
                penjelasan = "Halaman ini digunakan untuk mengelola profil dan pengaturan aplikasi."
            ),

            TargetPanduanSirabas(
                id = "akun-profil",
                judul = "Profil Pengguna",
                penjelasan = "Menampilkan nama pengguna, username, dan peran akun yang sedang digunakan."
            ),

            TargetPanduanSirabas(
                id = "akun-data-pengguna",
                judul = "Data Pengguna",
                penjelasan = "Bagian ini menampilkan informasi profil pengguna."
            ),

            TargetPanduanSirabas(
                id = "akun-nomor-whatsapp",
                judul = "Nomor WhatsApp",
                penjelasan = "Menampilkan nomor WhatsApp yang terhubung dengan akun."
            ),

            TargetPanduanSirabas(
                id = "akun-edit-profil",
                judul = "Edit Profil",
                penjelasan = "Gunakan tombol ini untuk mengubah informasi profil pengguna."
            ),

            TargetPanduanSirabas(
                id = "akun-perusahaan",
                judul = "Identitas Perusahaan",
                penjelasan = "Menampilkan nama, alamat, dan nomor telepon perusahaan."
            ),

            TargetPanduanSirabas(
                id = "akun-pengaturan",
                judul = "Pengaturan",
                penjelasan = "Bagian ini menyediakan pengaturan tampilan dan preferensi aplikasi."
            ),

            TargetPanduanSirabas(
                id = "akun-bahasa",
                judul = "Bahasa",
                penjelasan = "Digunakan untuk melihat dan memilih bahasa aplikasi yang tersedia."
            ),

            TargetPanduanSirabas(
                id = "akun-mode-gelap",
                judul = "Mode Gelap",
                penjelasan = "Aktifkan atau nonaktifkan mode gelap sesuai kenyamanan pengguna."
            ),

            TargetPanduanSirabas(
                id = "akun-ukuran-teks",
                judul = "Ukuran Teks",
                penjelasan = "Atur ukuran tulisan agar informasi lebih nyaman dibaca."
            ),

            TargetPanduanSirabas(
                id = "akun-tentang",
                judul = "Tentang Aplikasi",
                penjelasan = "Menampilkan informasi mengenai aplikasi SIRABAS."
            ),

            TargetPanduanSirabas(
                id = "akun-logout",
                judul = "Keluar dari Akun",
                penjelasan = "Gunakan tombol ini untuk keluar dari akun. Aplikasi akan meminta konfirmasi sebelum logout."
            )
        )

        // PENJUALAN

        nama.contains("penjualan") || nama.contains("riwayat") -> listOf(

            TargetPanduanSirabas(
                id = "penjualan-header",
                judul = "Header Riwayat Penjualan",
                penjelasan = "Halaman ini digunakan untuk melihat dan mengelola invoice penjualan."
            ),

            TargetPanduanSirabas(
                id = "penjualan-pencarian",
                judul = "Pencarian Invoice",
                penjelasan = "Gunakan kolom ini untuk mencari invoice berdasarkan nomor invoice atau nama pelanggan."
            ),

            TargetPanduanSirabas(
                id = "penjualan-filter",
                judul = "Filter Pembayaran",
                penjelasan = "Pilih Semua, Lunas, atau Piutang untuk menyaring daftar invoice."
            ),

            TargetPanduanSirabas(
                id = "penjualan-daftar-invoice",
                judul = "Daftar Invoice",
                penjelasan = "Bagian ini menampilkan invoice beserta pelanggan, tanggal, nominal, dan status pembayaran."
            )
        )

        else -> emptyList()
    }
}

// =====================================================
// MENGGABUNGKAN TARGET BAWAAN DAN TARGET CUSTOM
// =====================================================


private fun gabungkanTargetMenu(
    menu: MenuPanduanSirabas
): List<TargetPanduanSirabas> {

    // Beberapa menu, seperti Beranda Produksi, memiliki target khusus
    // yang harus dipakai tanpa dicampur dengan target bawaan Beranda Penjualan.
    if (menu.gunakanTargetIsiSaja) {
        return menu.targetIsi.distinctBy { it.id }
    }

    val isLaporan = menu.judul.contains(
        "laporan",
        ignoreCase = true
    )

    // Hapus ID onboarding laporan versi lama.
    val idLaporanUsang = setOf(
        "laporan-ringkasan",
        "laporan-grafik",
        "laporan-grafik-pembayaran"
    )

    val targetCustomValid = menu.targetIsi.filterNot {
        isLaporan && it.id in idLaporanUsang
    }

    val targetBawaan = targetBawaanUntukMenu(
        menu.judul
    )

    if (targetBawaan.isEmpty()) {
        return targetCustomValid.distinctBy { it.id }
    }

    val targetCustom = targetCustomValid.associateBy {
        it.id
    }

    val hasil = targetBawaan.map { bawaan ->
        targetCustom[bawaan.id] ?: bawaan
    }.toMutableList()

    targetCustomValid.forEach { custom ->
        if (hasil.none { it.id == custom.id }) {
            hasil.add(custom)
        }
    }

    return hasil
}


// =====================================================
// PENYIMPAN POSISI FITUR
// =====================================================

private val LocalPanduanTargets =
    staticCompositionLocalOf<MutableMap<String, Rect>> {
        mutableStateMapOf()
    }

internal val LocalPanduanTargetAktif =
    staticCompositionLocalOf<MutableState<String?>> {
        mutableStateOf(null)
    }

// =====================================================
// PROVIDER PANDUAN
// =====================================================

@Composable
internal fun PanduanTargetsProvider(
    content: @Composable () -> Unit
) {

    val registry = remember {
        mutableStateMapOf<String, Rect>()
    }

    val targetAktif = remember {
        mutableStateOf<String?>(null)
    }

    CompositionLocalProvider(
        LocalPanduanTargets provides registry,
        LocalPanduanTargetAktif provides targetAktif,
        content = content
    )
}

// =====================================================
// MODIFIER TARGET SOROTAN
// =====================================================

@Composable
internal fun Modifier.panduanTarget(
    id: String
): Modifier {

    val registry = LocalPanduanTargets.current
    val targetAktif = LocalPanduanTargetAktif.current

    DisposableEffect(id, registry) {
        onDispose {
            registry.remove(id)
        }
    }

    return this
        .drawBehind {
            if (targetAktif.value == id) {
                drawRoundRect(
                    color = Color(0x3316A36A),
                    cornerRadius = CornerRadius(
                        14.dp.toPx()
                    )
                )

                drawRoundRect(
                    color = Color(0xFF16A36A),
                    cornerRadius = CornerRadius(
                        14.dp.toPx()
                    ),
                    style = Stroke(
                        width = 3.dp.toPx()
                    )
                )
            }
        }
        .onGloballyPositioned { koordinat ->

            val batas = koordinat.boundsInWindow()
            if (batas.width > 0 && batas.height > 0) {
                registry[id] = batas
            } else {
                registry.remove(id)
            }
        }
}

@Composable
internal fun Modifier.latarPanduan(): Modifier {
    val targetAktif = LocalPanduanTargetAktif.current
    val registry = LocalPanduanTargets.current
    val asal = remember { mutableStateOf(Offset.Zero) }
    val monokrom = remember {
        Paint().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
    }
    return onGloballyPositioned { asal.value = it.localToWindow(Offset.Zero) }
        .drawWithContent {
            val id = targetAktif.value
            if (id == null) {
                drawContent()
                return@drawWithContent
            }

            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), monokrom)
            try {
                drawContent()
            } finally {
                canvas.restore()
            }

            registry[id]?.let { batas ->
                val posisi = batas.translate(-asal.value.x, -asal.value.y)
                clipRect(posisi.left, posisi.top, posisi.right, posisi.bottom) {
                    this@drawWithContent.drawContent()
                }
            }
        }
}

private class PosisiKartuPanduan(
    private val target: Rect?,
    private val jarak: Int,
    private val margin: Int
) : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {

        if (target == null) {

            val x = (
                    windowSize.width - popupContentSize.width
                    ).coerceAtLeast(0) / 2

            val y = (
                    windowSize.height - popupContentSize.height
                    ).coerceAtLeast(0) / 2

            return IntOffset(x, y)
        }

        val kartuDiBawah =
            target.center.y < windowSize.height / 2f

        val xDiinginkan = (
                target.center.x -
                        popupContentSize.width / 2f
                ).roundToInt()

        val xMaksimal = (
                windowSize.width -
                        popupContentSize.width -
                        margin
                ).coerceAtLeast(margin)

        val x = xDiinginkan.coerceIn(
            margin,
            xMaksimal
        )

        val yDiinginkan = if (kartuDiBawah) {

            (
                    target.bottom + jarak
                    ).roundToInt()

        } else {

            (
                    target.top -
                            popupContentSize.height -
                            jarak
                    ).roundToInt()
        }

        val yMaksimal = (
                windowSize.height -
                        popupContentSize.height -
                        margin
                ).coerceAtLeast(margin)

        val y = yDiinginkan.coerceIn(
            margin,
            yMaksimal
        )

        return IntOffset(x, y)
    }
}

// =====================================================
// NAVIGASI DAN PANDUAN UTAMA
// =====================================================

@Composable
internal fun NavigasiPanduanSirabas(
    username: String,
    peran: String,
    daftarMenu: List<MenuPanduanSirabas>,
    indeksAktif: Int,
    onPilihMenu: (Int) -> Unit
) {

    val warna = MaterialTheme.colorScheme

    val context = LocalContext.current.applicationContext

    val registry = LocalPanduanTargets.current

    val targetAktif = LocalPanduanTargetAktif.current

    // MENYUSUN SELURUH LANGKAH

    val semuaLangkah = remember(daftarMenu) {

        buildList {

            daftarMenu.forEachIndexed { indeks, menu ->

                add(
                    LangkahTurSirabas(
                        indeksMenu = indeks,
                        targetId = "nav:$indeks",
                        judul = "Menu ${menu.judul}",
                        penjelasan = menu.penjelasan
                    )
                )

                val targetMenu = gabungkanTargetMenu(menu)

                targetMenu.forEach { target ->

                    add(
                        LangkahTurSirabas(
                            indeksMenu = indeks,
                            targetId = target.id,
                            judul = target.judul,
                            penjelasan = target.penjelasan
                        )
                    )
                }
            }
        }
    }

    // IDENTITAS PENGGUNA

    val identitas = username.trim()

    val versiPanduan = if (peran == "produksi") ":2" else ""
    val kunciAkun = "$peran:$identitas$versiPanduan"

    val preferensi = remember(context) {
        context.getSharedPreferences(
            "panduan_menu_sirabas",
            Context.MODE_PRIVATE
        )
    }

    // STATUS PANDUAN

    var langkah by rememberSaveable(kunciAkun) {

        mutableIntStateOf(
            if (
                identitas.isBlank() ||
                preferensi.getBoolean(kunciAkun, false)
            ) {
                TUR_SELESAI
            } else {
                UNDANGAN_TUR
            }
        )
    }

    val pilihMenuTerbaru by rememberUpdatedState(
        onPilihMenu
    )

    // MENYELESAIKAN PANDUAN

    fun selesaikanPanduan() {

        preferensi.edit()
            .putBoolean(kunciAkun, true)
            .apply()

        langkah = TUR_SELESAI

        targetAktif.value = null
    }

    // PINDAH LANGKAH

    fun bukaLangkah(indeks: Int) {

        if (indeks in semuaLangkah.indices) {
            langkah = indeks
        }
    }

    // MEMINDAHKAN PENGGUNA KE HALAMAN TUJUAN

    LaunchedEffect(langkah, semuaLangkah) {

        val tujuan = semuaLangkah.getOrNull(langkah)

        if (tujuan != null) {

            targetAktif.value = tujuan.targetId

            if (indeksAktif != tujuan.indeksMenu) {
                pilihMenuTerbaru(
                    tujuan.indeksMenu
                )
            }

        } else {
            targetAktif.value = null
        }
    }

    // MENANGANI JUMLAH LANGKAH YANG BERUBAH

    LaunchedEffect(semuaLangkah.size, langkah) {

        if (
            langkah >= 0 &&
            langkah >= semuaLangkah.size
        ) {
            selesaikanPanduan()
        }
    }

    // NAVIGASI BAWAH

    Column {

        HorizontalDivider(
            color = warna.outlineVariant
        )

        NavigationBar(
            containerColor = warna.surface,
            contentColor = warna.onSurface,
            tonalElevation = 0.dp
        ) {

            daftarMenu.forEachIndexed { indeks, menu ->

                val aktif = indeks == indeksAktif

                NavigationBarItem(
                    selected = aktif,

                    onClick = {

                        onPilihMenu(indeks)

                        if (langkah >= 0) {

                            val langkahMenu =
                                semuaLangkah.indexOfFirst {
                                    it.targetId == "nav:$indeks"
                                }

                            if (langkahMenu >= 0) {
                                bukaLangkah(langkahMenu)
                            }
                        }
                    },

                    modifier = Modifier.panduanTarget(
                        "nav:$indeks"
                    ),

                    icon = {
                        Icon(
                            painter = painterResource(menu.ikon),
                            contentDescription = menu.judul,
                            modifier = Modifier.size(24.dp)
                        )
                    },

                    label = {
                        Text(
                            text = menu.judul,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 12.sp,
                            fontWeight = if (aktif) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    },

                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = warna.onSecondaryContainer,
                        selectedTextColor = warna.primary,
                        indicatorColor = warna.secondaryContainer,
                        unselectedIconColor = warna.onSurfaceVariant,
                        unselectedTextColor = warna.onSurfaceVariant
                    )
                )
            }
        }
    }

    // DIALOG MULAI PANDUAN

    if (langkah == UNDANGAN_TUR) {

        val namaPeran = if (
            peran.contains("produksi", ignoreCase = true)
        ) {
            "Produksi"
        } else {
            "Penjualan"
        }

        AlertDialog(
            onDismissRequest = {
                selesaikanPanduan()
            },

            title = {
                Text(
                    "Kenali fitur SIRABAS",
                    fontWeight = FontWeight.Bold
                )
            },

            text = {
                Text(
                    "Panduan ini akan menunjukkan lokasi menu " +
                            "dan fitur-fitur di dalam halaman $namaPeran."
                )
            },

            confirmButton = {
                Button(
                    onClick = {
                        if (semuaLangkah.isNotEmpty()) {
                            bukaLangkah(0)
                        } else {
                            selesaikanPanduan()
                        }
                    }
                ) {
                    Text("Mulai panduan")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        selesaikanPanduan()
                    }
                ) {
                    Text("Lewati")
                }
            }
        )
    }

    // KARTU PANDUAN

    val langkahSekarang = semuaLangkah.getOrNull(
        langkah
    )

    if (langkahSekarang != null) {

        val target = registry[langkahSekarang.targetId]

        SorotanMenuSirabas(
            judul = langkahSekarang.judul,
            penjelasan = langkahSekarang.penjelasan,
            targetId = langkahSekarang.targetId,
            target = target,
            nomorLangkah = langkah + 1,
            jumlahLangkah = semuaLangkah.size,
            terakhir = langkah == semuaLangkah.lastIndex,

            onKembali = {
                if (langkah > 0) {
                    bukaLangkah(langkah - 1)
                } else {
                    langkah = UNDANGAN_TUR
                }
            },

            onLanjut = {
                if (langkah < semuaLangkah.lastIndex) {
                    bukaLangkah(langkah + 1)
                } else {
                    selesaikanPanduan()
                }
            },

            onLewati = {
                selesaikanPanduan()
            }
        )
    }
}

// =====================================================
// SEGITIGA PENUNJUK
// =====================================================

@Composable
private fun SegitigaPenunjuk(
    menghadapAtas: Boolean,
    warna: Color
) {

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(13.dp)
    ) {

        val tengah = size.width / 2f

        val setengahLebar = 11.dp.toPx()

        val path = Path().apply {

            if (menghadapAtas) {

                moveTo(tengah, 0f)

                lineTo(
                    tengah - setengahLebar,
                    size.height
                )

                lineTo(
                    tengah + setengahLebar,
                    size.height
                )

            } else {

                moveTo(
                    tengah,
                    size.height
                )

                lineTo(
                    tengah - setengahLebar,
                    0f
                )

                lineTo(
                    tengah + setengahLebar,
                    0f
                )
            }

            close()
        }

        drawPath(
            path = path,
            color = warna
        )
    }
}

// =====================================================
// KARTU PENJELASAN DAN PANAH
// =====================================================

@Composable
private fun SorotanMenuSirabas(
    judul: String,
    penjelasan: String,
    targetId: String,
    target: Rect?,
    nomorLangkah: Int,
    jumlahLangkah: Int,
    terakhir: Boolean,
    onKembali: () -> Unit,
    onLanjut: () -> Unit,
    onLewati: () -> Unit
) {

    val warna = MaterialTheme.colorScheme

    val density = LocalDensity.current

    val tinggiLayar = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }

    val kartuDiBawah = target?.let {
        it.center.y < tinggiLayar / 2f
    } ?: false

    val provider = remember(target, density) {

        PosisiKartuPanduan(
            target = target,
            jarak = with(density) {
                12.dp.roundToPx()
            },
            margin = with(density) {
                8.dp.roundToPx()
            }
        )
    }

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = {},
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {

        Column(
            modifier = Modifier
                .widthIn(
                    min = 280.dp,
                    max = 380.dp
                )
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            if (target != null && kartuDiBawah) {
                SegitigaPenunjuk(
                    menghadapAtas = true,
                    warna = warna.surface
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = warna.surface,
                contentColor = warna.onSurface,
                shadowElevation = 10.dp
            ) {

                Column(
                    modifier = Modifier
                        .verticalScroll(
                            rememberScrollState()
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {

                    Text(
                        text = "PANDUAN SIRABAS · $nomorLangkah/$jumlahLangkah",
                        color = warna.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = judul,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = penjelasan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = warna.onSurfaceVariant
                    )

                    if (target == null) {

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = warna.surfaceVariant
                        ) {

                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {

                                Text(
                                    text = "Target fitur belum ditemukan",
                                    color = warna.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium
                                )

                                Text(
                                    text = "ID: $targetId",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text(
                                    text = "Pastikan komponen halaman sudah menggunakan Modifier.panduanTarget dengan ID tersebut. Kamu tetap bisa melanjutkan panduan.",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onLanjut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (terakhir) {
                                "Selesai"
                            } else {
                                "Lanjut ke fitur berikutnya"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        TextButton(
                            onClick = onKembali
                        ) {
                            Text("Kembali")
                        }

                        TextButton(
                            onClick = onLewati
                        ) {
                            Text("Lewati")
                        }
                    }
                }
            }

            if (target != null && !kartuDiBawah) {
                SegitigaPenunjuk(
                    menghadapAtas = false,
                    warna = warna.surface
                )
            }
        }
    }
}
