package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FormBahanBakuScreen(
    kodeBaru: String,
    onKembali: () -> Unit,
    drafAwal: DrafPenerimaanUi? = null,
    daftarPemasokObj: List<com.stb.sirabas.data.remote.SupplierDto> = emptyList(),
    daftarPemasok: List<String> = emptyList(),
    daftarDaerah: List<String> = emptyList(),
    onSimpanDraf: ((DrafPenerimaanUi) -> Unit)? = null,
    sedangMenyimpan: Boolean = false,
    onSimpan: (BahanBakuUi) -> Unit
) {
    val idDraf = rememberSaveable(drafAwal?.id) {
        drafAwal?.id ?: java.util.UUID.randomUUID().toString()
    }

    var jenis by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.jenis ?: "Gabah") }
    var supplier by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.supplier.orEmpty()) }
    var daerah by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.daerah.orEmpty()) }
    var berat by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.berat.orEmpty()) }
    var tanggal by rememberSaveable(idDraf) {
        mutableStateOf(
            drafAwal?.tanggal
                ?: SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        )
    }
    var air by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.air.orEmpty()) }
    var sosoh by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.sosoh.orEmpty()) }
    var broken by rememberSaveable(idDraf) { mutableStateOf(drafAwal?.broken.orEmpty()) }
    var periksa by rememberSaveable(idDraf) { mutableStateOf(false) }

    var pemasokDropdownOpen by remember { mutableStateOf(false) }
    var daerahDropdownOpen by remember { mutableStateOf(false) }

    val pilihanPemasok = remember(daftarPemasok) {
        (daftarPemasok + listOf("Pak Haji Syamsul", "Kelompok Tani Berkah", "Koptan Sinar Tani", "Maju Jaya", "zul"))
            .filter { it.isNotBlank() }
            .distinct()
    }

    val pilihanDaerah = remember(daftarDaerah) {
        (daftarDaerah + listOf("Kab. Maros", "Kab. Sidrap", "Kab. Pinrang", "Kab. Bone", "Kab. Wajo"))
            .filter { it.isNotBlank() }
            .distinct()
    }

    // Requester membantu menggulir form ke target yang sedang dijelaskan.
    val targetRequesters = remember {
        listOf(
            "form-bahan-header",
            "form-bahan-jenis",
            "form-bahan-pemasok",
            "form-bahan-daerah",
            "form-bahan-tanggal",
            "form-bahan-berat",
            "form-bahan-pengujian",
            "form-bahan-kadar-air",
            "form-bahan-derajat-sosoh",
            "form-bahan-broken",
            "form-bahan-simpan"
        ).associateWith { BringIntoViewRequester() }
    }

    val targetPanduanAktif = LocalPanduanTargetAktif.current.value

    LaunchedEffect(targetPanduanAktif) {
        targetPanduanAktif?.let { idTarget ->
            targetRequesters[idTarget]?.bringIntoView()
        }
    }

    // Menerima angka desimal dengan koma maupun titik.
    val beratAngka = bacaAngkaBahan(berat)
    val airAngka = bacaAngkaBahan(air)
    val sosohAngka = bacaAngkaBahan(sosoh)
    val brokenAngka = bacaAngkaBahan(broken)

    val salahBerat = beratAngka == null || beratAngka <= 0.0
    val salahTanggal = !tanggalBahanValid(tanggal)

    fun persenSalah(isi: String, wajib: Boolean): Boolean {
        if (isi.isBlank()) return wajib
        val nilai = bacaAngkaBahan(isi) ?: return true
        return nilai !in 0.0..100.0
    }

    val salahAir = persenSalah(air, wajib = true)
    val salahSosoh = persenSalah(sosoh, wajib = jenis == "Beras")
    val salahBroken = persenSalah(broken, wajib = jenis == "Beras")

    val valid = supplier.isNotBlank() &&
            daerah.isNotBlank() &&
            !salahBerat &&
            !salahTanggal &&
            !salahAir &&
            !salahSosoh &&
            !salahBroken

    BackHandler(onBack = onKembali)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AccessColors.Background)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SirabasBackButton(onClick = onKembali, label = "Kembali ke daftar")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-header"))
                    .panduanTarget("form-bahan-header")
            ) {
                SirabasPageHeader(
                    section = "Produksi",
                    title = "Tambah bahan masuk",
                    description = "Nomor penerimaan · $kodeBaru",
                    badge = "Baru"
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-jenis"))
                    .panduanTarget("form-bahan-jenis")
            ) {
                AccessCard {
                    Text(
                        text = "Jenis bahan baku",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Gabah", "Beras").forEach { pilihan ->
                            FilterChip(
                                selected = jenis == pilihan,
                                onClick = { jenis = pilihan },
                                label = { Text(pilihan) }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Informasi penerimaan",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-pemasok"))
                    .panduanTarget("form-bahan-pemasok")
            ) {
                KolomPenerimaan(
                    judul = "Nama pemasok",
                    nilai = supplier,
                    ubah = { supplier = it },
                    petunjuk = "Pilih dari daftar atau ketik nama pemasok baru",
                    aksiTrailing = "Pilih ▾",
                    onAksiTrailing = { pemasokDropdownOpen = true },
                    error = if (periksa && supplier.isBlank()) {
                        "Masukkan nama pemasok."
                    } else null
                )

                DropdownMenu(
                    expanded = pemasokDropdownOpen,
                    onDismissRequest = { pemasokDropdownOpen = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    val opsiPemasok = (daftarPemasokObj.map { it.nama_pemasok } + pilihanPemasok)
                        .filter { it.isNotBlank() }
                        .distinct()

                    if (opsiPemasok.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Belum ada pemasok tersimpan di database") },
                            onClick = {},
                            enabled = false
                        )
                    } else {
                        opsiPemasok.forEach { nama ->
                            val obj = daftarPemasokObj.firstOrNull { it.nama_pemasok.equals(nama, ignoreCase = true) }
                            val daerahPemasok = obj?.asal_daerah.orEmpty()

                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(nama, fontWeight = FontWeight.Bold)
                                        if (daerahPemasok.isNotBlank()) {
                                            Text(
                                                "Asal daerah: $daerahPemasok",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AccessColors.Muted
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    supplier = nama
                                    if (daerahPemasok.isNotBlank()) {
                                        daerah = daerahPemasok
                                    }
                                    pemasokDropdownOpen = false
                                }
                            )
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                "+ Pemasok Baru (Lainnya...)",
                                fontWeight = FontWeight.Bold,
                                color = AccessColors.Green
                            )
                        },
                        onClick = {
                            supplier = ""
                            daerah = ""
                            pemasokDropdownOpen = false
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-daerah"))
                    .panduanTarget("form-bahan-daerah")
            ) {
                KolomPenerimaan(
                    judul = "Asal daerah",
                    nilai = daerah,
                    ubah = { daerah = it },
                    petunjuk = "Pilih daerah asal atau ketik daerah baru",
                    aksiTrailing = "Pilih ▾",
                    onAksiTrailing = { daerahDropdownOpen = true },
                    error = if (periksa && daerah.isBlank()) {
                        "Masukkan asal daerah bahan baku."
                    } else null
                )

                DropdownMenu(
                    expanded = daerahDropdownOpen,
                    onDismissRequest = { daerahDropdownOpen = false }
                ) {
                    pilihanDaerah.forEach { nama ->
                        DropdownMenuItem(
                            text = { Text(nama) },
                            onClick = {
                                daerah = nama
                                daerahDropdownOpen = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("+ Daerah Baru (Lainnya...)", fontWeight = FontWeight.Bold, color = AccessColors.Green) },
                        onClick = {
                            daerah = ""
                            daerahDropdownOpen = false
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-tanggal"))
                    .panduanTarget("form-bahan-tanggal")
            ) {
                KolomPenerimaan(
                    judul = "Tanggal masuk",
                    nilai = tanggal,
                    ubah = { tanggal = it },
                    petunjuk = "Format: tahun-bulan-tanggal, misalnya 2026-11-11.",
                    error = if (periksa && salahTanggal) {
                        "Masukkan tanggal yang valid dengan format yyyy-MM-dd."
                    } else null
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-berat"))
                    .panduanTarget("form-bahan-berat")
            ) {
                KolomPenerimaan(
                    judul = "Berat masuk (kg)",
                    nilai = berat,
                    ubah = { berat = it },
                    angka = true,
                    petunjuk = "Contoh: 500 atau 500,5. Tanpa pemisah ribuan.",
                    error = if (periksa && salahBerat) {
                        "Berat harus berupa angka lebih dari 0 kg."
                    } else null
                )
            }

            HorizontalDivider(color = AccessColors.Border)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-pengujian"))
                    .panduanTarget("form-bahan-pengujian")
            ) {
                Text(
                    text = "Pengujian bahan baku",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-kadar-air"))
                    .panduanTarget("form-bahan-kadar-air")
            ) {
                KolomPenerimaan(
                    judul = "Kadar air (%)",
                    nilai = air,
                    ubah = { air = it },
                    angka = true,
                    error = if (periksa && salahAir) {
                        "Masukkan kadar air antara 0 dan 100%."
                    } else null
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-derajat-sosoh"))
                    .panduanTarget("form-bahan-derajat-sosoh")
            ) {
                KolomPenerimaan(
                    judul = "Derajat sosoh (%)",
                    nilai = sosoh,
                    ubah = { sosoh = it },
                    angka = true,
                    petunjuk = if (jenis == "Gabah") {
                        "Kosongkan jika belum diuji."
                    } else null,
                    error = if (periksa && salahSosoh) {
                        "Masukkan derajat sosoh antara 0 dan 100%."
                    } else null
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-broken"))
                    .panduanTarget("form-bahan-broken")
            ) {
                KolomPenerimaan(
                    judul = "Broken (%)",
                    nilai = broken,
                    ubah = { broken = it },
                    angka = true,
                    petunjuk = if (jenis == "Gabah") {
                        "Kosongkan jika belum diuji."
                    } else null,
                    error = if (periksa && salahBroken) {
                        "Masukkan persentase broken antara 0 dan 100%."
                    } else null
                )
            }

            if (onSimpanDraf != null) {
                OutlinedButton(
                    enabled = !sedangMenyimpan,
                    onClick = {
                        onSimpanDraf(
                            DrafPenerimaanUi(
                                id = idDraf,
                                jenis = jenis,
                                supplier = supplier,
                                daerah = daerah,
                                tanggal = tanggal,
                                berat = berat,
                                air = air,
                                sosoh = sosoh,
                                broken = broken
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan sebagai draf")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(targetRequesters.getValue("form-bahan-simpan"))
                    .panduanTarget("form-bahan-simpan")
            ) {
                Button(
                    enabled = !sedangMenyimpan,
                    onClick = {
                        periksa = true

                        if (valid && beratAngka != null) {
                            onSimpan(
                                BahanBakuUi(
                                    kode = kodeBaru,
                                    tanggal = tanggal.trim(),
                                    jenis = jenis,
                                    supplier = supplier.trim(),
                                    asalDaerah = daerah.trim(),
                                    beratKg = beratAngka,
                                    kadarAir = airAngka,
                                    derajatSosoh = sosohAngka,
                                    broken = brokenAngka
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccessColors.Green,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Simpan penerimaan", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun KolomPenerimaan(
    judul: String,
    nilai: String,
    ubah: (String) -> Unit,
    angka: Boolean = false,
    petunjuk: String? = null,
    error: String? = null,
    aksiTrailing: String? = null,
    onAksiTrailing: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = nilai,
            onValueChange = ubah,
            label = { Text(judul) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = error != null,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = if (aksiTrailing != null && onAksiTrailing != null) {
                {
                    TextButton(
                        onClick = onAksiTrailing,
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Text(
                            text = aksiTrailing,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (angka) {
                    KeyboardType.Decimal
                } else {
                    KeyboardType.Text
                }
            )
        )

        val keterangan = error ?: petunjuk
        if (keterangan != null) {
            Text(
                text = keterangan,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    AccessColors.Muted
                }
            )
        }
    }
}

private fun bacaAngkaBahan(teks: String): Double? {
    val bersih = teks.trim()
    if (!Regex("[0-9]+([.,][0-9]+)?").matches(bersih)) return null
    return bersih.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

private fun tanggalBahanValid(teks: String): Boolean {
    val bersih = teks.trim()
    if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(bersih)) return false

    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        isLenient = false
    }
    return runCatching { format.parse(bersih) != null }.getOrDefault(false)
}
@androidx.compose.ui.tooling.preview.Preview(
    name = "Produksi · Penerimaan Bahan Baku",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun FormBahanBakuPreview() {
    com.stb.sirabas.ui.theme.SIRABASTheme {
        FormBahanBakuScreen(
            kodeBaru = "BM/026",
            onKembali = {},
            onSimpan = {}
        )
    }
}