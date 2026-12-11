package com.stb.sirabas.ui

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.stb.sirabas.util.NotifikasiPesananProduksi
import android.content.pm.ApplicationInfo
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.stb.sirabas.data.remote.InvoiceDto
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import com.stb.sirabas.R
import com.stb.sirabas.ui.screens.*
import com.stb.sirabas.ui.screens.akun.AkunScreen
import com.stb.sirabas.ui.screens.akun.EditProfilScreen
import com.stb.sirabas.ui.screens.akun.ProfilAkunUi
import com.stb.sirabas.ui.screens.akun.TentangAplikasiScreen
import com.stb.sirabas.ui.screens.auth.LoginScreen
import com.stb.sirabas.ui.screens.auth.OnboardingScreen
import com.stb.sirabas.ui.screens.auth.PendingActivationScreen
import com.stb.sirabas.ui.screens.auth.RegisterScreen
import com.stb.sirabas.ui.screens.auth.SplashScreen
import com.stb.sirabas.ui.theme.SIRABASTheme
import com.stb.sirabas.ui.theme.UkuranTeks
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.stb.sirabas.ui.screens.LaporanPenjualanDenganExcel

import com.stb.sirabas.data.remote.ApiClient
import com.stb.sirabas.data.remote.TokenManager
import com.stb.sirabas.data.repository.AuthRepository
import com.stb.sirabas.data.repository.AuthResult
import com.stb.sirabas.data.repository.ApiResult
import com.stb.sirabas.data.repository.PenjualanRepository
import com.stb.sirabas.data.repository.ProduksiRepository
import kotlinx.coroutines.launch

private fun com.stb.sirabas.data.remote.InvoicePaymentDto.kePembayaranUi(
    riwayatLokal: List<PembayaranInvoiceUi>
): PembayaranInvoiceUi {
    val lokal = id?.let { paymentId -> riwayatLokal.firstOrNull { it.paymentId == paymentId } }
    return PembayaranInvoiceUi(
        waktu = tanggal?.takeIf { it.isNotBlank() } ?: lokal?.waktu.orEmpty(),
        nominal = jumlah,
        metode = metode_bayar ?: lokal?.metode ?: "TUNAI",
        buktiTransfer = lokal?.buktiTransfer,
        paymentId = id,
        buktiTransferTersedia = bukti_transfer_tersedia
    )
}

private fun InvoiceDto.itemPesanan(
    katalog: Map<String, ProdukPenjualanUi>
): List<ItemPesananUi> = items.orEmpty().mapNotNull { item ->
    val kode = item.kode_produk.orEmpty()
    val produkKatalog = katalog[kode]
    val nama = item.nama_produk.orEmpty().ifBlank { produkKatalog?.nama.orEmpty() }.ifBlank { kode }
    if (nama.isBlank()) return@mapNotNull null

    val satuan = item.satuan?.trim()?.takeIf { it.isNotEmpty() }
        ?: if ((item.jumlah_kg ?: 0.0) > 0 && (item.jumlah ?: 0) <= 0) "kg" else produkKatalog?.satuanJual ?: "kemasan"
    val jumlah = item.jumlah ?: 0
    val jumlahKg = item.jumlah_kg ?: if (satuan.equals("kg", true)) jumlah.toDouble() else 0.0
    val kuantitas = if (satuan.equals("kg", true)) jumlahKg else jumlah.toDouble()
    val harga = item.harga_satuan ?: item.harga
        ?: item.subtotal?.takeIf { kuantitas > 0 }?.let { (it / kuantitas).toLong() } ?: 0L

    ItemPesananUi(
        produk = ProdukPenjualanUi(
            kode = kode,
            nama = nama,
            kemasan = item.kemasan?.takeIf { it.isNotBlank() } ?: produkKatalog?.kemasan,
            satuanJual = satuan,
            jenisProduk = item.jenis_produk ?: produkKatalog?.jenisProduk
        ),
        jumlah = jumlah,
        jumlahKg = jumlahKg,
        hargaSatuan = harga,
        subtotalTersimpan = item.subtotal
    )
}

private fun InvoiceDto.gabungRiwayatPembayaran(invoice: InvoicePenjualanUi): InvoicePenjualanUi {
    val histori = pembayaran.orEmpty().map { it.kePembayaranUi(invoice.riwayatPembayaran) }
    val nominalTercatat = histori.sumOf { it.nominal }
    val nominalDibayar = maxOf(invoice.jumlahDibayar, jumlah_dibayar, nominalTercatat)
    val riwayat = if (histori.isNotEmpty() &&
        nominalTercatat >= invoice.riwayatPembayaran.sumOf { it.nominal }
    ) {
        histori
    } else {
        invoice.riwayatPembayaran
    }
    return invoice.copy(
        jumlahDibayar = nominalDibayar,
        riwayatPembayaran = riwayat,
        metodePembayaran = riwayat.lastOrNull()?.metode ?: invoice.metodePembayaran
    )
}

private const val PERUSAHAAN = "PT. Sri Tani Berkah"
private const val ALAMAT_KANTOR = "Jl. Poros Makassar - Maros Km. 20, Kab. Maros, Sulawesi Selatan"
private const val TELEPON_KANTOR = "0812-4211-8888"

@Composable
fun SirabasApp(onKeluarAplikasi: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val buildDebug =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // Network & Repository Instances
    val tokenManager = remember(context) { TokenManager(context) }
    val api = remember(tokenManager) { ApiClient.getApi(tokenManager) }
    val authRepository = remember(api, tokenManager) { AuthRepository(api, tokenManager) }
    val produksiRepository = remember(api) { ProduksiRepository(api) }
    val penjualanRepository = remember(api) { PenjualanRepository(api) }

    val temaSistemGelap = isSystemInDarkTheme()

    val preferensiTema = remember(context) {
        context.getSharedPreferences(
            "pengaturan_tampilan_sirabas",
            android.content.Context.MODE_PRIVATE
        )
    }

    var pilihanModeGelap by remember(preferensiTema) {
        mutableStateOf<Boolean?>(
            if (preferensiTema.contains("mode_gelap")) {
                preferensiTema.getBoolean("mode_gelap", false)
            } else {
                null
            }
        )
    }

    val modeGelap = pilihanModeGelap ?: temaSistemGelap
    var ukuranTeks by remember(preferensiTema) {
        mutableStateOf(
            UkuranTeks.values().firstOrNull {
                it.name == preferensiTema.getString("ukuran_teks", null)
            } ?: UkuranTeks.STANDAR
        )
    }

    val konteksSesi = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val sesiLogin = remember(konteksSesi) {
        konteksSesi.getSharedPreferences(
            "sirabas_sesi_login",
            android.content.Context.MODE_PRIVATE
        )
    }

    val pengajuan = remember(context) {
        context.getSharedPreferences(
            "sirabas_pengajuan_akun",
            android.content.Context.MODE_PRIVATE
        )
    }

    var layar by rememberSaveable {
        val usernameTersimpan = sesiLogin.getString("username", "")
        val peranTersimpan = sesiLogin.getString("peran", "")

        val layarAwal = when {
            buildDebug && !usernameTersimpan.isNullOrBlank() &&
                    peranTersimpan == "produksi" -> "produksi"

            buildDebug && !usernameTersimpan.isNullOrBlank() &&
                    peranTersimpan == "penjualan" -> "penjualan"

            pengajuan.contains("username") ||
                    sesiLogin.getBoolean("pernah_masuk", false) -> "login"

            else -> "onboarding"
        }

        mutableStateOf(layarAwal)
    }

    fun masukKeDashboard(username: String, peran: String) {
        sesiLogin.edit()
            .putString("username", username.trim())
            .putString("peran", peran)
            .putBoolean("pernah_masuk", true)
            .apply()

        layar = peran
    }
    var tampilkanSplash by rememberSaveable { mutableStateOf(true) }
    var pesan by rememberSaveable { mutableStateOf<String?>(null) }
    var authSubmitting by remember { mutableStateOf(false) }

    var namaPengajuan by remember {
        mutableStateOf(pengajuan.getString("nama", "").orEmpty())
    }
    var usernamePengajuan by remember {
        mutableStateOf(pengajuan.getString("username", "").orEmpty())
    }
    var whatsappPengajuan by remember {
        mutableStateOf(pengajuan.getString("whatsapp", "").orEmpty())
    }
    var statusAktivasiAkun by remember {
        mutableStateOf(
            pengajuan.getString("status", "MENUNGGU_AKTIVASI")
                ?: "MENUNGGU_AKTIVASI"
        )
    }

// Hanya dipakai selama aplikasi masih terbuka.
    var lastPassword by remember { mutableStateOf("") }

    fun simpanPengajuan(
        nama: String,
        username: String,
        whatsapp: String,
        status: String
    ) {
        namaPengajuan = nama
        usernamePengajuan = username.trim()
        whatsappPengajuan = whatsapp
        statusAktivasiAkun = status

        pengajuan.edit()
            .putString("nama", namaPengajuan)
            .putString("username", usernamePengajuan)
            .putString("whatsapp", whatsappPengajuan)
            .putString("status", statusAktivasiAkun)
            .apply()
    }

    fun hapusPengajuanJikaMilik(username: String) {
        if (usernamePengajuan == username.trim()) {
            pengajuan.edit().clear().apply()
            namaPengajuan = ""
            usernamePengajuan = ""
            whatsappPengajuan = ""
            statusAktivasiAkun = "MENUNGGU_AKTIVASI"
            lastPassword = ""
        }
    }

    // Data frontend untuk sesi aplikasi ini.
    val daftarInvoice = remember { mutableStateListOf<InvoicePenjualanUi>() }
    val profilPerRole = remember { mutableStateMapOf<String, ProfilAkunUi>() }

    val kembaliKeLogin: () -> Unit = {
        pesan = null
        layar = "login"
    }

    LaunchedEffect(tampilkanSplash) {
        if (tampilkanSplash) {
            delay(3000)
            tampilkanSplash = false
        }
    }

    BackHandler(
        enabled = !tampilkanSplash &&
                !authSubmitting &&
                (layar == "register" || layar == "menunggu_aktivasi")
    ) {
        kembaliKeLogin()
    }

    var konfirmasiKeluarAplikasi by rememberSaveable { mutableStateOf(false) }
    BackHandler(
        enabled = onKeluarAplikasi != null && !tampilkanSplash && !authSubmitting &&
                layar != "register" && layar != "menunggu_aktivasi"
    ) {
        konfirmasiKeluarAplikasi = true
    }

    val sedangDiDashboard = layar == "produksi" || layar == "penjualan"

    SIRABASTheme(
        darkTheme = sedangDiDashboard && modeGelap,
        dynamicColor = false,
        fontScale = ukuranTeks.faktorSkala
    ) {
        if (tampilkanSplash) {
            SplashScreen()
        } else {
            when (layar) {
                "onboarding" -> OnboardingScreen(
                    onSelesai = { layar = "login" }
                )

                "login" -> LoginScreen(
                    isSubmitting = authSubmitting,
                    onDaftar = {
                        layar = if (usernamePengajuan.isBlank()) {
                            "register"
                        } else {
                            "menunggu_aktivasi"
                        }
                    },
                    onMasuk = { username, sandi ->
                        if (!authSubmitting) {
                            authSubmitting = true
                            val nama = username.trim()

                            when {
                                buildDebug && nama == "Dedi" && sandi == "Produksi123" -> {
                                    masukKeDashboard(nama, "produksi")
                                    authSubmitting = false
                                }

                                buildDebug && nama == "Rina" && sandi == "Penjualan123" -> {
                                    masukKeDashboard(nama, "penjualan")
                                    authSubmitting = false
                                }

                                else -> {
                                    scope.launch {
                                        try {
                                            when (val res = authRepository.login(nama, sandi)) {
                                                is AuthResult.Success -> {
                                                    val pengguna = res.data
                                                    val usernameServer = pengguna.username
                                                    val peranServer = pengguna.role.orEmpty()
                                                        .trim()
                                                        .lowercase(Locale.ROOT)

                                                    when {
                                                        peranServer !in setOf("produksi", "penjualan") -> {
                                                            authRepository.logout()
                                                            pesan = "Akses aplikasi mobile tersedia untuk petugas Produksi dan Penjualan."
                                                        }

                                                        usernamePengajuan.equals(usernameServer, ignoreCase = true) &&
                                                                statusAktivasiAkun == "MENUNGGU_AKTIVASI" -> {
                                                            authRepository.logout()

                                                            simpanPengajuan(
                                                                nama = pengguna.nama_lengkap ?: namaPengajuan,
                                                                username = usernameServer,
                                                                whatsapp = whatsappPengajuan,
                                                                status = "AKTIF"
                                                            )
                                                            lastPassword = ""
                                                            layar = "menunggu_aktivasi"
                                                        }

                                                        else -> {
                                                            sesiLogin.edit()
                                                                .putString(
                                                                    "nama_lengkap",
                                                                    pengguna.nama_lengkap ?: usernameServer
                                                                )
                                                                .apply()

                                                            hapusPengajuanJikaMilik(usernameServer)
                                                            masukKeDashboard(usernameServer, peranServer)
                                                        }
                                                    }
                                                }

                                                is AuthResult.PendingActivation -> {
                                                    val pengajuanYangSama = usernamePengajuan == nama

                                                    simpanPengajuan(
                                                        nama = if (pengajuanYangSama) namaPengajuan else "",
                                                        username = nama,
                                                        whatsapp = if (pengajuanYangSama) whatsappPengajuan else "",
                                                        status = "MENUNGGU_AKTIVASI"
                                                    )

                                                    lastPassword = sandi
                                                    layar = "menunggu_aktivasi"
                                                }

                                                is AuthResult.Error -> {
                                                    if (res.statusCode == 403) {
                                                        usernamePengajuan = nama
                                                        lastPassword = sandi
                                                        statusAktivasiAkun = "NON_AKTIF"
                                                        layar = "menunggu_aktivasi"
                                                    } else {
                                                        pesan = parseApiErrorMessage(res.message)
                                                    }
                                                }
                                            }
                                        } finally {
                                            authSubmitting = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                )

                "register" -> RegisterScreen(
                    isSubmitting = authSubmitting,
                    onMasuk = {
                        if (!authSubmitting) kembaliKeLogin()
                    },
                    onPendaftaranDiajukan = { nama, username, whatsapp, password ->
                        if (!authSubmitting) {
                            authSubmitting = true
                            scope.launch {
                                try {
                                    when (val res = authRepository.register(username, password, nama, whatsapp, PERUSAHAAN)) {
                                        is AuthResult.Success -> {
                                            simpanPengajuan(
                                                nama = nama,
                                                username = username,
                                                whatsapp = whatsapp,
                                                status = "MENUNGGU_AKTIVASI"
                                            )
                                            lastPassword = password
                                            layar = "menunggu_aktivasi"
                                        }

                                        is AuthResult.Error -> {
                                            pesan = parseApiErrorMessage(res.message)
                                        }

                                        else -> {}
                                    }
                                } finally {
                                    authSubmitting = false
                                }
                            }
                        }
                    }
                )

                "menunggu_aktivasi" -> {
                    var permintaanCek by remember { mutableStateOf(0) }
                    val jendelaAktif = androidx.compose.ui.platform.LocalWindowInfo
                        .current.isWindowFocused

                    LaunchedEffect(
                        usernamePengajuan,
                        lastPassword,
                        statusAktivasiAkun,
                        permintaanCek,
                        jendelaAktif
                    ) {
                        if (
                            !jendelaAktif ||
                            usernamePengajuan.isBlank() ||
                            lastPassword.isBlank() ||
                            statusAktivasiAkun != "MENUNGGU_AKTIVASI"
                        ) {
                            return@LaunchedEffect
                        }

                        // Saat halaman pertama dibuka, beri jeda sebelum memeriksa.
                        // Tombol "Cek status aktivasi" memicu pemeriksaan langsung.
                        if (permintaanCek == 0) delay(15_000L)

                        while (true) {
                            when (
                                val hasil = authRepository.login(
                                    usernamePengajuan,
                                    lastPassword
                                )
                            ) {
                                is AuthResult.Success -> {
                                    // Pemeriksaan status menggunakan endpoint login.
                                    // Sesi dashboard dimulai saat pengguna login sendiri.
                                    authRepository.logout()

                                    simpanPengajuan(
                                        nama = hasil.data.nama_lengkap ?: namaPengajuan,
                                        username = hasil.data.username,
                                        whatsapp = whatsappPengajuan,
                                        status = "AKTIF"
                                    )
                                    lastPassword = ""
                                    break
                                }

                                is AuthResult.PendingActivation -> {
                                    // Server masih menyatakan pengajuan menunggu.
                                }

                                is AuthResult.Error -> {
                                    // Pertahankan status terakhir jika koneksi gagal.
                                    pesan = parseApiErrorMessage(hasil.message)
                                    break
                                }
                            }

                            delay(15_000L)
                        }
                    }

                    PendingActivationScreen(
                        nama = namaPengajuan,
                        username = usernamePengajuan,
                        whatsapp = whatsappPengajuan,
                        statusAktivasi = statusAktivasiAkun,
                        onCekStatus = {
                            if (lastPassword.isBlank()) {
                                kembaliKeLogin()
                                pesan = "Masukkan username dan kata sandi untuk memeriksa aktivasi akun."
                            } else {
                                permintaanCek++
                            }
                        },
                        onMasuk = kembaliKeLogin
                    )
                }

                "produksi", "penjualan" -> {
                    val role = layar
                    val produksi = role == "produksi"
                    val namaAwal = if (produksi) "Dedi" else "Rina"

                    val usernameTersimpan = sesiLogin.getString("username", namaAwal) ?: namaAwal
                    val namaLengkapTersimpan = sesiLogin.getString("nama_lengkap", namaAwal) ?: namaAwal

                    val profil = profilPerRole[role] ?: ProfilAkunUi(
                        namaLengkap = namaLengkapTersimpan,
                        username = usernameTersimpan,
                        nomorWhatsApp = "",
                        role = if (produksi) "Petugas Produksi" else "Petugas Penjualan",
                        namaPerusahaan = PERUSAHAAN,
                        alamatPerusahaan = "",
                        teleponPerusahaan = ""
                    )

                    val halamanAkun: @Composable () -> Unit = {
                        MenuAkunSirabas(
                            profilAwal = profil,
                            authRepository = authRepository,
                            modeGelap = modeGelap,
                            ukuranTeks = ukuranTeks,
                            onModeGelap = { gelap ->
                                pilihanModeGelap = gelap
                                preferensiTema.edit()
                                    .putBoolean("mode_gelap", gelap)
                                    .apply()
                            },
                            onUbahUkuranTeks = { pilihan ->
                                ukuranTeks = pilihan
                                preferensiTema.edit()
                                    .putString("ukuran_teks", pilihan.name)
                                    .apply()
                            },
                            onKeluar = {
                                authRepository.logout()
                                NotifikasiPesananProduksi.bersihkan(konteksSesi)
                                sesiLogin.edit()
                                    .remove("username")
                                    .remove("nama_lengkap")
                                    .remove("peran")
                                    .putBoolean("pernah_masuk", false)
                                    .apply()

                                kembaliKeLogin()
                            },
                            onPesan = { pesan = it }
                        )
                    }

                    if (produksi) {
                        DashboardProduksiSirabas(
                            profil = profil,
                            produksiRepository = produksiRepository,
                            penjualanRepository = penjualanRepository,
                            daftarInvoice = daftarInvoice,
                            halamanAkun = halamanAkun,
                            onPesan = { pesan = parseApiErrorMessage(it) }
                        )
                    } else {
                        DashboardPenjualanSirabas(
                            profil = profil,
                            penjualanRepository = penjualanRepository,
                            daftarInvoice = daftarInvoice,
                            onInvoiceBaru = { invoice ->
                                daftarInvoice.add(0, invoice)
                            },
                            onInvoiceDiperbarui = { invoiceBaru ->
                                val indeks = daftarInvoice.indexOfFirst { it.nomor == invoiceBaru.nomor }
                                if (indeks >= 0) {
                                    daftarInvoice[indeks] = invoiceBaru
                                }
                            },
                            halamanAkun = halamanAkun,
                            onPesan = { pesan = it }
                        )
                    }
                }
            }
        }

        if (konfirmasiKeluarAplikasi) {
            DialogKonfirmasiKeluar(
                judul = "Keluar dari aplikasi?",
                pesan = "Apakah kamu yakin ingin menutup SIRABAS?",
                label = "Keluar aplikasi",
                onBatal = { konfirmasiKeluarAplikasi = false },
                onKonfirmasi = {
                    konfirmasiKeluarAplikasi = false
                    onKeluarAplikasi?.invoke()
                }
            )
        }

        pesan?.let { isi ->
            DialogPesanSirabas(
                judul = "Pemberitahuan",
                pesan = isi,
                onTutup = { pesan = null }
            )
        }
    }
}

@Composable
private fun MenuAkunSirabas(
    profilAwal: ProfilAkunUi,
    authRepository: AuthRepository,
    modeGelap: Boolean,
    ukuranTeks: UkuranTeks,
    onModeGelap: (Boolean) -> Unit,
    onUbahUkuranTeks: (UkuranTeks) -> Unit,
    onKeluar: () -> Unit,
    onPesan: (String) -> Unit
) {
    var profil by remember { mutableStateOf(profilAwal) }
    var halaman by rememberSaveable { mutableStateOf("akun") }
    var bukaBahasa by rememberSaveable { mutableStateOf(false) }
    var konfirmasiLogout by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            when (val res = authRepository.getProfile()) {
                is AuthResult.Success -> {
                    val p = res.data
                    val roleLabel = if (p.role.equals("produksi", true)) "Petugas Produksi" else "Petugas Penjualan"
                    profil = ProfilAkunUi(
                        namaLengkap = p.nama_lengkap ?: p.username,
                        username = p.username,
                        nomorWhatsApp = p.nomor_whatsapp ?: "",
                        role = roleLabel,
                        namaPerusahaan = p.nama_perusahaan?.ifBlank { null } ?: PERUSAHAAN,
                        alamatPerusahaan = ALAMAT_KANTOR,
                        teleponPerusahaan = TELEPON_KANTOR
                    )
                }
                else -> {}
            }
        }
    }

    BackHandler(enabled = halaman != "akun") { halaman = "akun" }

    when (halaman) {
        "tentang" -> TentangAplikasiScreen(
            onKembali = { halaman = "akun" }
        )

        "edit" -> EditProfilScreen(
            profil = profil,
            onKembali = { halaman = "akun" },
            onSimpan = { hasilBaru ->
                scope.launch {
                    when (val res = authRepository.updateProfile(
                        namaLengkap = hasilBaru.namaLengkap,
                        nomorWhatsapp = hasilBaru.nomorWhatsApp,
                        namaPerusahaan = hasilBaru.namaPerusahaan
                    )) {
                        is AuthResult.Success -> {
                            val p = res.data
                            val roleLabel = if (p.role.equals("produksi", true)) "Petugas Produksi" else "Petugas Penjualan"
                            profil = ProfilAkunUi(
                                namaLengkap = p.nama_lengkap ?: p.username,
                                username = p.username,
                                nomorWhatsApp = p.nomor_whatsapp ?: "",
                                role = roleLabel,
                                namaPerusahaan = p.nama_perusahaan?.ifBlank { null } ?: PERUSAHAAN,
                                alamatPerusahaan = ALAMAT_KANTOR,
                                teleponPerusahaan = TELEPON_KANTOR
                            )
                            halaman = "akun"
                            onPesan("Perubahan profil berhasil disimpan.")
                        }
                        is AuthResult.Error -> {
                            onPesan(parseApiErrorMessage(res.message))
                        }
                        else -> {}
                    }
                }
            }
        )

        else -> AkunScreen(
            profil = profil,
            bahasa = "Bahasa Indonesia",
            modeGelap = modeGelap,
            ukuranTeks = ukuranTeks,
            onEditProfil = { halaman = "edit" },
            onPilihBahasa = { bukaBahasa = true },
            onUbahModeGelap = onModeGelap,
            onUbahUkuranTeks = onUbahUkuranTeks,
            onTentang = { halaman = "tentang" },
            onKeluar = { konfirmasiLogout = true }
        )
    }

    if (konfirmasiLogout) {
        DialogKonfirmasiKeluar(
            judul = "Keluar dari akun?",
            pesan = "Kamu perlu masuk kembali untuk menggunakan akun ini.",
            label = "Logout",
            onBatal = { konfirmasiLogout = false },
            onKonfirmasi = {
                konfirmasiLogout = false
                onKeluar()
            }
        )
    }

    if (bukaBahasa) {
        AlertDialog(
            onDismissRequest = { bukaBahasa = false },
            title = { Text("Bahasa aplikasi") },
            text = { Text("Bahasa Indonesia") },
            confirmButton = {
                TextButton(onClick = { bukaBahasa = false }) {
                    Text("Selesai")
                }
            }
        )
    }
}

@Composable
private fun DialogKonfirmasiKeluar(
    judul: String,
    pesan: String,
    label: String,
    onBatal: () -> Unit,
    onKonfirmasi: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = { Text(pesan) },
        confirmButton = { TextButton(onClick = onKonfirmasi) { Text(label) } },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } }
    )
}

@Composable
private fun DashboardPenjualanSirabas(
    profil: ProfilAkunUi,
    penjualanRepository: PenjualanRepository,
    daftarInvoice: MutableList<InvoicePenjualanUi>,
    onInvoiceBaru: (InvoicePenjualanUi) -> Unit,
    onInvoiceDiperbarui: (InvoicePenjualanUi) -> Unit,
    halamanAkun: @Composable () -> Unit,
    onPesan: (String) -> Unit
) {
    val context = LocalContext.current
    val konteksSesi = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var produkUtama by remember { mutableStateOf<List<ProdukPenjualanUi>>(emptyList()) }
    var produkSamping by remember { mutableStateOf<List<ProdukPenjualanUi>>(emptyList()) }
    var daftarPelangganState by remember { mutableStateOf<List<String>>(emptyList()) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val refreshMutex = remember(penjualanRepository) { Mutex() }
    val cacheRincian = remember(context, profil.username) {
        context.getSharedPreferences("sirabas_rincian_invoice_${profil.username}", Context.MODE_PRIVATE)
    }
    val gsonRincian = remember { Gson() }

    fun bacaRincian(nomor: String): List<ItemPesananUi> {
        val json = cacheRincian.getString(nomor, null) ?: return emptyList()
        return try {
            gsonRincian.fromJson(json, Array<ItemPesananUi>::class.java)?.toList().orEmpty()
        } catch (_: JsonParseException) {
            emptyList()
        }
    }

    fun simpanRincian(nomor: String, item: List<ItemPesananUi>) {
        if (item.isNotEmpty()) {
            cacheRincian.edit().putString(nomor, gsonRincian.toJson(item)).apply()
        }
    }

    suspend fun loadData(showIndicator: Boolean = false) {
        refreshMutex.withLock {
            if (showIndicator) isRefreshing = true
            try {
                when (val resCust = penjualanRepository.getCustomers()) {
                    is ApiResult.Success -> {
                        val custNames = resCust.data.orEmpty().map { it.nama_pelanggan }.filter { it.isNotBlank() }
                        val invCustNames = daftarInvoice.map { it.pelanggan }.filter { it.isNotBlank() }
                        daftarPelangganState = (custNames + invCustNames + listOf("MBG A", "MBG B", "Toko Sinar Jaya", "CV. Berkah Utama")).distinct()
                    }
                    is ApiResult.Error -> {
                        val invCustNames = daftarInvoice.map { it.pelanggan }.filter { it.isNotBlank() }
                        daftarPelangganState = (invCustNames + listOf("MBG A", "MBG B", "Toko Sinar Jaya", "CV. Berkah Utama")).distinct()
                    }
                }

                when (val res = penjualanRepository.getProducts()) {
                    is ApiResult.Success -> {
                        val list = res.data.orEmpty()
                        val (samping, utama) = list.partition { p ->
                            val jenis = p.jenis_produk.orEmpty().lowercase(Locale.ROOT)
                            val satuan = p.satuan.orEmpty().lowercase(Locale.ROOT)
                            val kemasan = p.kemasan.orEmpty().lowercase(Locale.ROOT)
                            jenis.contains("samping") || jenis == "hasil_samping" || satuan == "kg" || kemasan == "curah" || p.kode.uppercase(Locale.ROOT).startsWith("SIDE-")
                        }

                        produkUtama = utama.map { p ->
                            val code = p.kode.uppercase(Locale.ROOT)
                            val name = p.nama.uppercase(Locale.ROOT)
                            val pack = p.kemasan.orEmpty().lowercase(Locale.ROOT)

                            val foto = when {
                                code.contains("PREMIUM-5") || (name.contains("PREMIUM") && pack.contains("5") && !pack.contains("25")) -> R.drawable.premium_5kg
                                code.contains("PREMIUM-10") || (name.contains("PREMIUM") && pack.contains("10")) -> R.drawable.premium_10kg
                                code.contains("HIJAU") || (name.contains("PREMIUM") && pack.contains("hijau")) -> R.drawable.premium_25kg_hijau
                                code.contains("BIRU") || (name.contains("PREMIUM") && pack.contains("biru")) -> R.drawable.premium_25kg_biru
                                code.contains("MEDIUM") || name.contains("MEDIUM") -> R.drawable.medium_25kg
                                code.contains("BERAS-50") || code.contains("50") -> R.drawable.beras_50kg
                                else -> R.drawable.premium_25kg_hijau
                            }
                            val imgUrl = resolveImageUrl("https://aryaganteng.sovereigns.my.id", p.gambar_path)
                            ProdukPenjualanUi(
                                kode = p.kode,
                                nama = p.nama,
                                kemasan = p.kemasan,
                                satuanJual = if (p.satuan.orEmpty().isNotBlank()) p.satuan!! else "karung",
                                jenisProduk = p.jenis_produk,
                                stokTersedia = p.stok_tersedia ?: 0,
                                hargaKatalog = p.harga_katalog,
                                fotoRes = foto,
                                fotoUrl = imgUrl
                            )
                        }

                        val sampingParsed = samping.map { p ->
                            val stockKg = (p.stok_kg_tersedia ?: p.stok_kg ?: p.stok_tersedia?.toDouble()) ?: 0.0
                            val stokKgYangBisaDijual = p.stok_kg_belum_dikemas_tersedia ?: 0.0
                            val produkTerkemas = p.ukuran_kemasan_kg != null
                            val imgUrl = resolveImageUrl("https://aryaganteng.sovereigns.my.id", p.gambar_path)
                            ProdukPenjualanUi(
                                kode = p.kode,
                                nama = p.nama,
                                kemasan = p.kemasan,
                                satuanJual = if (produkTerkemas) "karung" else "kg",
                                jenisProduk = p.jenis_produk ?: "hasil_samping",
                                stokTersedia = if (produkTerkemas) {
                                    p.stok_tersedia ?: 0
                                } else {
                                    stokKgYangBisaDijual.toInt().coerceAtLeast(0)
                                },
                                stokKg = if (produkTerkemas) stockKg else stokKgYangBisaDijual,
                                hargaKatalog = p.harga_katalog,
                                fotoUrl = imgUrl
                            )
                        }

                        produkSamping = sampingParsed
                    }
                    is ApiResult.Error -> {
                        onPesan(parseApiErrorMessage(res.message))
                        produkUtama = emptyList()
                        produkSamping = emptyList()
                    }
                }

                when (val resInv = penjualanRepository.getInvoices()) {
                    is ApiResult.Success -> {
                        val sebelumnya = daftarInvoice.associateBy { it.nomor }
                        val katalog = (produkUtama + produkSamping).associateBy { it.kode }
                        val invs = resInv.data.orEmpty().map { inv ->
                            val lama = sebelumnya[inv.nomor_invoice]
                            val item = lama?.daftarItem.orEmpty().ifEmpty { bacaRincian(inv.nomor_invoice) }
                                .ifEmpty { inv.itemPesanan(katalog) }
                            inv.gabungRiwayatPembayaran(
                                InvoicePenjualanUi(
                                    nomor = inv.nomor_invoice,
                                    tanggal = inv.tanggal?.takeIf { it.isNotBlank() } ?: lama?.tanggal.orEmpty(),
                                    pelanggan = inv.pelanggan?.takeIf { it.isNotBlank() } ?: lama?.pelanggan.orEmpty(),
                                    daftarItem = item,
                                    jumlahDibayar = lama?.jumlahDibayar ?: 0L,
                                    metodePembayaran = lama?.metodePembayaran,
                                    riwayatPembayaran = lama?.riwayatPembayaran.orEmpty(),
                                    totalTersimpan = inv.total_tagihan ?: inv.total ?: lama?.totalTersimpan
                                )
                            )
                        }
                        daftarInvoice.clear()
                        daftarInvoice.addAll(invs)
                    }
                    is ApiResult.Error -> {}
                }
            } finally {
                if (showIndicator) isRefreshing = false
            }
        }
    }

    LaunchedEffect(penjualanRepository) {
        loadData(showIndicator = true)
        while (true) {
            delay(30_000L)
            loadData()
        }
    }

    val tren = buatTrenPenjualan7Hari(daftarInvoice.toList(), Date())

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { scope.launch { loadData(showIndicator = true) } },
        modifier = Modifier.fillMaxSize()
    ) {
        PenjualanMainScreen(
        usernamePanduan = profil.username,
        beranda = {
            AlurPenjualanScreen(
                namaPetugas = profil.namaLengkap,
                namaPt = profil.namaPerusahaan,
                alamatPt = profil.alamatPerusahaan,
                teleponPt = profil.teleponPerusahaan,
                trenHarian = tren,
                hasilProduksi = produkUtama,
                hasilSamping = produkSamping,
                daftarPelanggan = if (daftarPelangganState.isNotEmpty()) daftarPelangganState else listOf("MBG A", "MBG B"),
                onKonfirmasiInvoice = { newInv ->
                    scope.launch {
                        val req = com.stb.sirabas.data.remote.InvoiceRequest(
                            nomor_invoice = newInv.nomor,
                            pelanggan = newInv.pelanggan,
                            items = newInv.daftarItem.map { itm ->
                                com.stb.sirabas.data.remote.InvoiceItemRequest(
                                    kode_produk = itm.produk.kode,
                                    jumlah = itm.jumlah.takeUnless { itm.produk.isHasilSampingPerKg },
                                    jumlah_kg = itm.jumlahKg.takeIf { itm.produk.isHasilSampingPerKg },
                                    harga = itm.hargaSatuan
                                )
                            },
                            jumlah_dibayar = newInv.jumlahDibayar,
                            metode_bayar = toApiMetode(newInv.metodePembayaran)
                        )
                        when (val res = penjualanRepository.createInvoice(req)) {
                            is ApiResult.Success -> {
                                simpanRincian(newInv.nomor, newInv.daftarItem)
                                val paymentWithProof = newInv.riwayatPembayaran
                                    .lastOrNull()
                                    ?.takeIf { it.buktiTransfer != null }
                                val paymentId = res.data.payment_id
                                var invoiceUntukUi = newInv.copy(
                                    riwayatPembayaran = newInv.riwayatPembayaran.map { it.copy(paymentId = paymentId) }
                                )
                                var pesanSimpan = "Invoice ${newInv.nomor} berhasil dibuat."

                                if (paymentWithProof != null) {
                                    if (paymentId == null) {
                                        pesanSimpan =
                                            "Invoice tersimpan. Bukti transfer belum tersimpan."
                                    } else {
                                        val upload = penjualanRepository.uploadPaymentProof(
                                            nomorInvoice = newInv.nomor,
                                            paymentId = paymentId,
                                            resolver = context.contentResolver,
                                            uri = paymentWithProof.buktiTransfer!!
                                        )
                                        invoiceUntukUi = newInv.copy(
                                            riwayatPembayaran = newInv.riwayatPembayaran.mapIndexed {
                                                    index,
                                                    payment ->
                                                if (index == newInv.riwayatPembayaran.lastIndex) {
                                                    payment.copy(
                                                        paymentId = paymentId,
                                                        buktiTransferTersedia =
                                                            upload is ApiResult.Success
                                                    )
                                                } else {
                                                    payment
                                                }
                                            }
                                        )
                                        if (upload is ApiResult.Error) {
                                            pesanSimpan =
                                                "Invoice tersimpan. Bukti transfer belum tersimpan. Buka riwayat pembayaran untuk mencoba lagi."
                                        } else {
                                            pesanSimpan =
                                                "Invoice dan bukti transfer berhasil disimpan."
                                        }
                                    }
                                }

                                com.stb.sirabas.util.SoundUtils.playSound(konteksSesi, "money_sound")
                                onInvoiceBaru(invoiceUntukUi)
                                onPesan(pesanSimpan)
                                loadData()
                            }
                            is ApiResult.Error -> {
                                onPesan(parseApiErrorMessage(res.message))
                            }
                        }
                    }
                }
            )
        },
        penjualan = {
            RiwayatPenjualanScreen(
                daftarInvoice = daftarInvoice,
                namaPt = profil.namaPerusahaan,
                alamatPt = profil.alamatPerusahaan,
                teleponPt = profil.teleponPerusahaan,
                onUnggahBuktiTransfer = { nomor, paymentId, uri ->
                    scope.launch {
                        when (
                            val res = penjualanRepository.uploadPaymentProof(
                                nomorInvoice = nomor,
                                paymentId = paymentId,
                                resolver = context.contentResolver,
                                uri = uri
                            )
                        ) {
                            is ApiResult.Success -> {
                                val index = daftarInvoice.indexOfFirst {
                                    it.nomor == nomor
                                }
                                if (index >= 0) {
                                    val invoice = daftarInvoice[index]
                                    daftarInvoice[index] = invoice.copy(
                                        riwayatPembayaran =
                                            invoice.riwayatPembayaran.map { payment ->
                                                if (payment.paymentId == paymentId) {
                                                    payment.copy(
                                                        buktiTransferTersedia = true
                                                    )
                                                } else {
                                                    payment
                                                }
                                            }
                                    )
                                }
                                onPesan("Bukti transfer berhasil disimpan.")
                                loadData()
                            }
                            is ApiResult.Error -> {
                                onPesan(parseApiErrorMessage(res.message))
                            }
                        }
                    }
                },
                onAmbilRincianInvoice = { nomor ->
                    val hasil = penjualanRepository.getInvoiceDetail(nomor)
                    if (hasil is ApiResult.Success && hasil.data.nomor_invoice == nomor) {
                        val indeks = daftarInvoice.indexOfFirst { it.nomor == nomor }
                        val terbaru = daftarInvoice.getOrNull(indeks)
                        if (terbaru != null) {
                            val detail = hasil.data
                            val katalog = (produkUtama + produkSamping + terbaru.daftarItem.map { it.produk })
                                .associateBy { it.kode }
                            val item = detail.itemPesanan(katalog).ifEmpty { terbaru.daftarItem }
                            val invoiceRinci = detail.gabungRiwayatPembayaran(terbaru).copy(
                                daftarItem = item,
                                tanggal = detail.tanggal?.takeIf { it.isNotBlank() } ?: terbaru.tanggal,
                                pelanggan = detail.pelanggan?.takeIf { it.isNotBlank() } ?: terbaru.pelanggan,
                                totalTersimpan = detail.total_tagihan ?: detail.total ?: terbaru.totalTersimpan
                            )
                            daftarInvoice[indeks] = invoiceRinci
                            simpanRincian(nomor, item)
                        }
                    }
                },
                onAmbilBuktiTransfer = { nomor, paymentId ->
                    penjualanRepository.getPaymentProof(nomor, paymentId)
                },
                onInvoiceDiperbarui = { invoiceBaru ->
                    val indeks = daftarInvoice.indexOfFirst { it.nomor == invoiceBaru.nomor }
                    if (indeks >= 0) {
                        val invoiceLama = daftarInvoice[indeks]
                        val selisih = invoiceBaru.jumlahDibayar - invoiceLama.jumlahDibayar
                        if (selisih > 0) {
                            scope.launch {
                                when (val res = penjualanRepository.addPayment(
                                    nomorInvoice = invoiceBaru.nomor,
                                    jumlah = selisih,
                                    metodeBayar = toApiMetode(invoiceBaru.metodePembayaran)
                                )) {
                                    is ApiResult.Success -> {
                                        val paymentWithProof = invoiceBaru.riwayatPembayaran
                                            .lastOrNull()
                                            ?.takeIf { it.buktiTransfer != null }
                                        val paymentId = res.data.payment_id
                                        var pesanSimpan =
                                            "Pembayaran untuk ${invoiceBaru.nomor} berhasil dicatat."
                                        var invoiceTersimpan = invoiceBaru.copy(
                                            riwayatPembayaran =
                                                invoiceBaru.riwayatPembayaran.mapIndexed {
                                                        index,
                                                        payment ->
                                                    if (index == invoiceBaru.riwayatPembayaran.lastIndex) {
                                                        payment.copy(
                                                            waktu = res.data.tanggal?.takeIf { it.isNotBlank() } ?: payment.waktu,
                                                            nominal = res.data.jumlah
                                                                ?: payment.nominal,
                                                            metode = res.data.metode_bayar
                                                                ?: payment.metode,
                                                            paymentId = paymentId
                                                                ?: payment.paymentId
                                                        )
                                                    } else {
                                                        payment
                                                    }
                                                }
                                        )

                                        if (paymentWithProof != null && paymentId != null) {
                                            val upload =
                                                penjualanRepository.uploadPaymentProof(
                                                    nomorInvoice = invoiceBaru.nomor,
                                                    paymentId = paymentId,
                                                    resolver = context.contentResolver,
                                                    uri = paymentWithProof.buktiTransfer!!
                                                )
                                            invoiceTersimpan = invoiceTersimpan.copy(
                                                riwayatPembayaran =
                                                    invoiceTersimpan.riwayatPembayaran.mapIndexed {
                                                            index,
                                                            payment ->
                                                        if (index == invoiceTersimpan.riwayatPembayaran.lastIndex) {
                                                            payment.copy(
                                                                paymentId = paymentId,
                                                                buktiTransferTersedia =
                                                                    upload is ApiResult.Success
                                                            )
                                                        } else {
                                                            payment
                                                        }
                                                    }
                                            )
                                            pesanSimpan = if (upload is ApiResult.Error) {
                                                "Pembayaran tercatat. Bukti transfer belum tersimpan. Buka riwayat pembayaran untuk mencoba lagi."
                                            } else {
                                                "Pembayaran dan bukti transfer berhasil disimpan."
                                            }
                                        } else if (paymentWithProof != null) {
                                            pesanSimpan =
                                                "Pembayaran tercatat. Bukti transfer belum tersimpan."
                                        }

                                        val indeksTerkini = daftarInvoice.indexOfFirst { it.nomor == invoiceTersimpan.nomor }
                                        val terkini = daftarInvoice.getOrNull(indeksTerkini)
                                        if (terkini != null && terkini.jumlahDibayar <= invoiceTersimpan.jumlahDibayar) {
                                            daftarInvoice[indeksTerkini] = invoiceTersimpan.copy(
                                                daftarItem = terkini.daftarItem.ifEmpty { invoiceTersimpan.daftarItem },
                                                totalTersimpan = terkini.totalTersimpan ?: invoiceTersimpan.totalTersimpan
                                            )
                                        }
                                        onPesan(pesanSimpan)
                                        loadData()
                                    }
                                    is ApiResult.Error -> {
                                        onPesan(parseApiErrorMessage(res.message))
                                    }
                                }
                            }
                        } else {
                            daftarInvoice[indeks] = invoiceBaru
                        }
                    }
                }
            )
        },
        laporan = {
            LaporanPenjualanDenganExcel(
                daftarInvoice = daftarInvoice,
                onPesan = onPesan,
                lengkapiRiwayat = { invoice ->
                    val riwayat = invoice.riwayatPembayaran
                    val pembayaranLengkap = invoice.jumlahDibayar <= 0 ||
                        (riwayat.distinctBy { it.paymentId ?: it }.sumOf { it.nominal } >= invoice.jumlahDibayar &&
                            riwayat.none { it.waktu.isBlank() })
                    if (invoice.daftarItem.isNotEmpty() && pembayaranLengkap) {
                        invoice
                    } else {
                        when (val hasil = penjualanRepository.getInvoiceDetail(invoice.nomor)) {
                            is ApiResult.Success -> {
                                val detail = hasil.data
                                if (detail.nomor_invoice != invoice.nomor) {
                                    invoice
                                } else {
                                    val katalog = (produkUtama + produkSamping + invoice.daftarItem.map { it.produk })
                                        .associateBy { it.kode }
                                    val item = invoice.daftarItem.ifEmpty { detail.itemPesanan(katalog) }
                                    val pembayaran = detail.pembayaran.orEmpty().map { it.kePembayaranUi(riwayat) }
                                    val nominalDetail = pembayaran.distinctBy { it.paymentId ?: it }.sumOf { it.nominal }
                                    val nominalLokal = riwayat.distinctBy { it.paymentId ?: it }.sumOf { it.nominal }
                                    val histori = if (pembayaran.isNotEmpty() &&
                                        nominalDetail in nominalLokal..invoice.jumlahDibayar
                                    ) pembayaran else riwayat
                                    invoice.copy(daftarItem = item, riwayatPembayaran = histori)
                                }
                            }
                            is ApiResult.Error -> invoice
                        }
                    }
                }
            )
        },
            akun = halamanAkun
        )
    }
}

@Composable
private fun DashboardProduksiSirabas(
    profil: ProfilAkunUi,
    produksiRepository: ProduksiRepository,
    penjualanRepository: PenjualanRepository,
    daftarInvoice: List<InvoicePenjualanUi>,
    halamanAkun: @Composable () -> Unit,
    onPesan: (String) -> Unit
) {
    val konteksSesi = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val notifikasiPesanan = remember(konteksSesi, profil.username) {
        NotifikasiPesananProduksi(konteksSesi, profil.username)
    }
    val izinNotifikasi = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(notifikasiPesanan) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(konteksSesi, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            notifikasiPesanan.perluMemintaIzin()
        ) {
            izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    var daftarBahan by remember { mutableStateOf<List<BahanBakuUi>>(emptyList()) }
    var daftarBatch by remember { mutableStateOf<List<BatchProduksiUi>>(emptyList()) }
    var pesananProduksi by remember { mutableStateOf<List<ProductionOrderUi>?>(null) }
    var pemindaianPending by remember {
        mutableStateOf<List<com.stb.sirabas.data.remote.PendingProductionScanDto>>(emptyList())
    }
    var katalogProduk by remember { mutableStateOf<List<com.stb.sirabas.data.remote.ProductDto>>(emptyList()) }
    var daftarPemasokApi by remember { mutableStateOf<List<com.stb.sirabas.data.remote.SupplierDto>>(emptyList()) }
    var daftarPelangganState by remember { mutableStateOf<List<String>>(emptyList()) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val refreshMutex = remember(produksiRepository, penjualanRepository) { Mutex() }

    suspend fun loadData(showIndicator: Boolean = false) {
        refreshMutex.withLock {
            if (showIndicator) isRefreshing = true
            try {
            when (val resSupp = produksiRepository.getSuppliers()) {
                is ApiResult.Success -> {
                    daftarPemasokApi = resSupp.data.orEmpty()
                }
                is ApiResult.Error -> {}
            }

            when (val resCust = penjualanRepository.getCustomers()) {
                is ApiResult.Success -> {
                    daftarPelangganState = resCust.data.orEmpty().map { it.nama_pelanggan }.filter { it.isNotBlank() }.distinct()
                }
                else -> {}
            }

            when (val resProd = penjualanRepository.getProducts()) {
                is ApiResult.Success -> {
                    katalogProduk = resProd.data.orEmpty()
                }
                is ApiResult.Error -> {
                    onPesan(parseApiErrorMessage(resProd.message))
                }
            }

            when (val resOrders = produksiRepository.getProductionOrders()) {
                is ApiResult.Success -> {
                    val rawOrders = resOrders.data.orEmpty()
                    notifikasiPesanan.periksa(rawOrders)
                    pesananProduksi = rawOrders.map { item ->
                        val (namaProd, kemasanProd) = uraiKodeProduk(item.kode_produk.orEmpty(), katalogProduk)
                        mapProductionOrder(item, namaProd, kemasanProd)
                    }
                }
                is ApiResult.Error -> {}
            }

            when (val resScans = produksiRepository.getPendingProductionScans()) {
                is ApiResult.Success -> {
                    pemindaianPending = resScans.data.orEmpty()
                }
                is ApiResult.Error -> {
                    onPesan(parseApiErrorMessage(resScans.message))
                }
            }

            when (val res = produksiRepository.getRawMaterials()) {
                is ApiResult.Success -> {
                    daftarBahan = res.data.orEmpty().map { raw ->
                        BahanBakuUi(
                            kode = raw.nomor_penerimaan,
                            tanggal = raw.tanggal,
                            jenis = raw.jenis,
                            supplier = raw.supplier,
                            asalDaerah = raw.asal_daerah,
                            beratKg = raw.berat_masuk_kg ?: 0.0,
                            sisaKg = raw.sisa_kg,
                            kadarAir = raw.kadar_air,
                            derajatSosoh = raw.derajat_sosoh,
                            broken = raw.broken,
                            petugas = profil.username
                        )
                    }
                }
                is ApiResult.Error -> {
                    onPesan(parseApiErrorMessage(res.message))
                }
            }

            when (val resBatch = produksiRepository.getProductionBatches()) {
                is ApiResult.Success -> {
                    daftarBatch = resBatch.data.orEmpty().map { b ->
                        val listUtama = b.hasil_utama.orEmpty()
                        val totalUtama = b.total_hasil_utama_kg ?: 0.0

                        val hasilUtamaParsed = if (listUtama.isEmpty() && totalUtama > 0) {
                            listOf(
                                HasilUtamaProduksiUi(
                                    namaProduk = "Beras Premium",
                                    kemasan = "25 kg hijau",
                                    beratKg = totalUtama.toBigDecimal()
                                )
                            )
                        } else {
                            listUtama.map { hu ->
                                val kodeProduk = hu.kode_produk.orEmpty().trim()
                                val (namaProduk, kemasan) = uraiKodeProduk(kodeProduk, katalogProduk)

                                HasilUtamaProduksiUi(
                                    namaProduk = namaProduk,
                                    kemasan = if (kemasan.isBlank()) "25 kg" else kemasan,
                                    beratKg = hu.berat_kg?.toBigDecimal()
                                        ?: java.math.BigDecimal.ZERO
                                )
                            }
                        }

                        val listSamping = b.hasil_samping.orEmpty()
                        val totalSamping = b.total_hasil_samping_kg ?: 0.0

                        val hasilSampingParsed = if (listSamping.isEmpty() && totalSamping > 0) {
                            listOf(
                                HasilSampingProduksiUi(
                                    namaProduk = "Dedak halus",
                                    beratKg = totalSamping.toBigDecimal()
                                )
                            )
                        } else {
                            listSamping.map { hs ->
                                HasilSampingProduksiUi(
                                    namaProduk = hs.nama_produk ?: "Dedak halus",
                                    beratKg = hs.berat_kg?.toBigDecimal() ?: java.math.BigDecimal.ZERO
                                )
                            }
                        }

                        BatchProduksiUi(
                            kode = b.kode_batch,
                            tanggal = b.tanggal ?: "",
                            kodeBahan = b.nomor_penerimaan ?: "",
                            beratInput = b.berat_input_kg?.toBigDecimal() ?: java.math.BigDecimal.ZERO,
                            rincian = RincianHasilProduksiUi(
                                hasilUtama = hasilUtamaParsed,
                                hasilSamping = hasilSampingParsed
                            )
                        )
                    }
                }
                is ApiResult.Error -> {}
            }
            } finally {
                if (showIndicator) isRefreshing = false
            }
        }
    }

    LaunchedEffect(produksiRepository, penjualanRepository) {
        loadData(showIndicator = true)
        while (true) {
            delay(30_000L)
            loadData()
        }
    }

    val tanggal = remember {
        SimpleDateFormat(
            "dd MMMM yyyy",
            Locale.forLanguageTag("id-ID")
        ).format(Date())
    }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { scope.launch { loadData(showIndicator = true) } },
        modifier = Modifier.fillMaxSize()
    ) {
        ProductionMainScreen(
            usernamePanduan = profil.username,
            dataBahanBaku = daftarBahan,
            dataBatch = daftarBatch,
            dataProduk = katalogProduk,
            dataScanPending = pemindaianPending,
            daftarPemasokObj = daftarPemasokApi,
            daftarPelanggan = daftarPelangganState,
            onScanBerhasil = { nomorPesanan, kodeKarung ->
                when (val res = produksiRepository.scanOrderLabel(nomorPesanan, kodeKarung)) {
                    is ApiResult.Success -> {
                        com.stb.sirabas.util.SoundUtils.playSound(konteksSesi, "sirabas_scan_berhasil")
                        onPesan("Karung berhasil dipindai. Stok akan diperbarui setelah pengiriman dikonfirmasi.")
                        loadData()
                        true
                    }
                    is ApiResult.Error -> {
                        onPesan(parseApiErrorMessage(res.message))
                        false
                    }
                }
            },
            onKonfirmasiBarangKeluar = { nomorPesanan, kodeKarung ->
                when (
                    val res = produksiRepository.confirmOrderLabels(
                        nomorPesanan,
                        kodeKarung
                    )
                ) {
                    is ApiResult.Success -> {
                        onPesan(
                            "Pengiriman $nomorPesanan dikonfirmasi untuk ${kodeKarung.size} karung."
                        )
                        loadData()
                        true
                    }
                    is ApiResult.Error -> {
                        onPesan(parseApiErrorMessage(res.message))
                        false
                    }
                }
            },
            onSimpanBahanBaku = { b ->
                scope.launch {
                    try {
                        val req = com.stb.sirabas.data.remote.RawMaterialRequest(
                            tanggal = b.tanggal,
                            jenis = b.jenis,
                            supplier = b.supplier,
                            asal_daerah = b.asalDaerah,
                            berat_masuk_kg = b.beratKg,
                            kadar_air = b.kadarAir,
                            derajat_sosoh = b.derajatSosoh,
                            broken = b.broken
                        )
                        when (val res = produksiRepository.createRawMaterial(req)) {
                            is ApiResult.Success -> {
                                onPesan("Penerimaan bahan baku ${res.data.nomor_penerimaan} berhasil dicatat.")
                                loadData()
                            }
                            is ApiResult.Error -> {
                                onPesan(parseApiErrorMessage(res.message))
                            }
                        }
                    } catch (e: java.io.IOException) {
                        onPesan("Koneksi terputus. Periksa riwayat penerimaan sebelum mencoba lagi.")
                    }
                }
            },
            onSimpanBatch = { batch ->
                scope.launch {
                    val req = com.stb.sirabas.data.remote.ProductionRequest(
                        kode_batch = null,
                        tanggal = batch.tanggal,
                        nomor_penerimaan = batch.kodeBahan,
                        berat_input_kg = batch.beratInput.toDouble(),
                        hasil_utama = batch.rincian.hasilUtama.map { hu ->
                            val realKode = cariKodeProdukKatalog(hu.namaProduk, hu.kemasan, katalogProduk)
                            com.stb.sirabas.data.remote.ProductionOutputRequest(
                                kode_produk = realKode,
                                berat_kg = hu.beratKg.toDouble()
                            )
                        },
                        hasil_samping = batch.rincian.hasilSamping.map { hs ->
                            com.stb.sirabas.data.remote.SideOutputRequest(
                                nama_produk = when {
                                    hs.namaProduk.trim().equals("Dedak Halus", ignoreCase = true) -> "Dedak halus"
                                    hs.namaProduk.trim().equals("Dedak Kasar", ignoreCase = true) -> "Dedak kasar"
                                    else -> hs.namaProduk.trim()
                                },
                                berat_kg = hs.beratKg.toDouble()
                            )
                        }
                    )
                    when (val res = produksiRepository.createProductionBatch(req)) {
                        is ApiResult.Success -> {
                            val serverKode = res.data["kode_batch"]?.toString() ?: batch.kode
                            onPesan("Hasil produksi $serverKode berhasil dicatat.")
                            loadData()
                        }
                        is ApiResult.Error -> {
                            onPesan(parseApiErrorMessage(res.message))
                        }
                    }
                }
            },
            dataBeranda = run {
                val hariIniIso = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                val penerimaanHariIni = daftarBahan.filter { it.tanggal == hariIniIso }

                ProductionHomeUi(
                    namaPetugas = profil.namaLengkap,
                    tanggal = tanggal,
                    penerimaanHariIniKg = penerimaanHariIni.sumOf { it.beratKg },
                    jumlahPenerimaan = penerimaanHariIni.size,
                    stokBahanBakuKg = daftarBahan.sumOf { it.sisaLot },
                    jumlahTugasLabel = daftarBatch.size,
                    drafPenerimaanKg = 0.0,
                    pesanan = pesananProduksi ?: daftarInvoice.flatMap { invoice ->
                            invoice.daftarItem.mapNotNull { item ->
                                val produk = item.produk

                                if (!produk.satuanJual.equals("karung", ignoreCase = true)) {
                                    return@mapNotNull null
                                }

                                val beratKg = produk.kemasan.orEmpty()
                                    .trim()
                                    .substringBefore(" ")
                                    .toIntOrNull()
                                    ?: return@mapNotNull null

                                ProductionOrderUi(
                                    nomorPesanan = invoice.nomor,
                                    namaPelanggan = invoice.pelanggan,
                                    namaProduk = produk.nama,
                                    beratPerKarungKg = beratKg,
                                    jumlahKarung = item.jumlah ?: 1,
                                    kemasan = produk.kemasan.orEmpty(),
                                    tanggalPesanan = invoice.tanggal
                                )
                            }
                        }
                )
            },
            halamanAkun = halamanAkun
        )
    }
}

private fun cariKodeProdukKatalog(
    nama: String,
    kemasan: String,
    katalog: List<com.stb.sirabas.data.remote.ProductDto>
): String {
    val cleanNama = nama.trim()
    val cleanKemasan = kemasan.trim().lowercase()

    val exactMatch = katalog.firstOrNull { p ->
        p.nama.contains(cleanNama, ignoreCase = true) &&
                p.kemasan.orEmpty().trim().lowercase() == cleanKemasan
    }
    if (exactMatch != null) return exactMatch.kode

    val variantMatch = katalog.firstOrNull { p ->
        p.nama.contains(cleanNama, ignoreCase = true) &&
                (
                    (cleanKemasan.contains("hijau") && p.kemasan.orEmpty().lowercase().contains("hijau")) ||
                    (cleanKemasan.contains("biru") && p.kemasan.orEmpty().lowercase().contains("biru")) ||
                    p.kemasan.orEmpty().contains(cleanKemasan, ignoreCase = true)
                )
    }
    if (variantMatch != null) return variantMatch.kode

    val fallback = katalog.firstOrNull { p -> p.nama.contains(cleanNama, ignoreCase = true) }
    if (fallback != null) return fallback.kode

    return when {
        cleanNama.contains("PREMIUM", ignoreCase = true) && cleanKemasan.contains("hijau") -> "PREMIUM-25KG-HIJAU"
        cleanNama.contains("PREMIUM", ignoreCase = true) && cleanKemasan.contains("biru") -> "PREMIUM-25KG-BIRU"
        cleanNama.contains("PREMIUM", ignoreCase = true) && cleanKemasan.contains("5") -> "PREMIUM-5KG"
        cleanNama.contains("PREMIUM", ignoreCase = true) && cleanKemasan.contains("10") -> "PREMIUM-10KG"
        cleanNama.contains("MEDIUM", ignoreCase = true) -> "MEDIUM-25KG"
        cleanNama.contains("BERAS", ignoreCase = true) -> "BERAS-50KG"
        else -> cleanNama.uppercase().replace(" ", "-") + "-25KG"
    }
}

private fun uraiKodeProduk(
    kodeProduk: String,
    katalog: List<com.stb.sirabas.data.remote.ProductDto>
): Pair<String, String> {
    val cleanKode = kodeProduk.trim().uppercase()
    val matched = katalog.firstOrNull { it.kode.trim().equals(cleanKode, ignoreCase = true) }
    if (matched != null) {
        return matched.nama to (matched.kemasan ?: "25 kg")
    }
    return when {
        cleanKode.contains("HIJAU") -> "Beras Premium" to "25 kg hijau"
        cleanKode.contains("BIRU") -> "Beras Premium" to "25 kg biru"
        cleanKode.contains("PREMIUM-5") -> "Beras Premium" to "5 kg"
        cleanKode.contains("PREMIUM-10") -> "Beras Premium" to "10 kg"
        cleanKode.contains("MEDIUM") -> "Beras Medium" to "25 kg"
        cleanKode.contains("BERAS-50") -> "Beras" to "50 kg"
        else -> cleanKode to "25 kg"
    }
}

private fun parseApiErrorMessage(msg: String): String {
    if (msg.startsWith("Gagal terhubung", ignoreCase = true)) {
        return "Koneksi sedang bermasalah. Periksa internet kamu, lalu coba lagi."
    }

    val ringkasan = msg.substringBefore('{').substringBefore('[')
        .substringBefore(':').replace(Regex("""\s*\(\d{3}\)\s*$"""), "").trim()
    val isiJson = msg.indexOf('{')
    val detail = if (isiJson >= 0) {
        runCatching {
            com.google.gson.JsonParser.parseString(msg.substring(isiJson)).asJsonObject
                .get("detail")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        }.getOrNull()
    } else {
        null
    }
    val bahasaTeknis = Regex(
        """\b(server|api|sql|exception|backend|stack|endpoint|localhost|constraint|foreign.?key)\b""",
        RegexOption.IGNORE_CASE
    )
    fun layakTampil(teks: String?) =
        !teks.isNullOrBlank() && teks.length <= 180 && !bahasaTeknis.containsMatchIn(teks) &&
            !teks.contains("://") && !teks.contains('<')

    return when {
        layakTampil(detail) -> detail!!
        layakTampil(ringkasan) -> ringkasan
        else -> "Tindakan belum berhasil. Silakan coba lagi."
    }
}

fun resolveImageUrl(baseUrl: String, path: String?): String? {
    val cleanPath = path?.trim() ?: return null
    if (cleanPath.isEmpty()) return null
    if (cleanPath.startsWith("http://", ignoreCase = true) || cleanPath.startsWith("https://", ignoreCase = true)) {
        return cleanPath
    }
    val formattedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    val formattedPath = if (cleanPath.startsWith("/")) cleanPath.substring(1) else cleanPath
    return formattedBase + formattedPath
}

private fun toApiMetode(metode: String?): String {
    val m = metode.orEmpty().trim().lowercase(Locale.ROOT)
    return if (m.contains("transfer") || m.contains("bank")) "TRANSFER" else "TUNAI"
}