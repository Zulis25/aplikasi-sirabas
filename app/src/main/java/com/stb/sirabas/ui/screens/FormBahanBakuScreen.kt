package com.stb.sirabas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TextButton(onClick = onKembali) {
                Text("← Kembali ke daftar", color = AccessColors.Green)
            }

            Text(
                text = "Tambah bahan masuk",
                color = AccessColors.Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Nomor penerimaan: $kodeBaru",
                color = AccessColors.Green,
                fontWeight = FontWeight.SemiBold
            )

            Text("Jenis bahan baku", color = AccessColors.Ink)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Gabah", "Beras").forEach { pilihan ->
                    FilterChip(
                        selected = jenis == pilihan,
                        onClick = { jenis = pilihan },
                        label = { Text(pilihan) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                KolomPenerimaan(
                    judul = "Nama pemasok",
                    nilai = supplier,
                    ubah = { supplier = it },
                    petunjuk = "Pilih dari daftar atau ketik nama pemasok baru",
                    error = if (periksa && supplier.isBlank()) {
                        "Masukkan nama pemasok."
                    } else null
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 8.dp, top = 2.dp)
                ) {
                    TextButton(onClick = { pemasokDropdownOpen = true }) {
                        Text("Pilih Pemasok ▾", color = AccessColors.Green, fontWeight = FontWeight.Bold)
                    }
                }

                DropdownMenu(
                    expanded = pemasokDropdownOpen,
                    onDismissRequest = { pemasokDropdownOpen = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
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
                                                fontSize = 12.sp,
                                                color = Color.Gray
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

            Box(modifier = Modifier.fillMaxWidth()) {
                KolomPenerimaan(
                    judul = "Asal daerah",
                    nilai = daerah,
                    ubah = { daerah = it },
                    petunjuk = "Pilih daerah asal atau ketik daerah baru",
                    error = if (periksa && daerah.isBlank()) {
                        "Masukkan asal daerah bahan baku."
                    } else null
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 8.dp, top = 2.dp)
                ) {
                    TextButton(onClick = { daerahDropdownOpen = true }) {
                        Text("Pilih Daerah ▾", color = AccessColors.Green, fontWeight = FontWeight.Bold)
                    }
                }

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

            KolomPenerimaan(
                judul = "Tanggal masuk",
                nilai = tanggal,
                ubah = { tanggal = it },
                petunjuk = "Format: tahun-bulan-tanggal, misalnya 2026-11-11.",
                error = if (periksa && salahTanggal) {
                    "Masukkan tanggal yang valid dengan format yyyy-MM-dd."
                } else null
            )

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

            HorizontalDivider(color = AccessColors.Border)

            Text(
                text = "Pengujian bahan baku",
                color = AccessColors.Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            KolomPenerimaan(
                judul = "Kadar air (%)",
                nilai = air,
                ubah = { air = it },
                angka = true,
                error = if (periksa && salahAir) {
                    "Masukkan kadar air antara 0 dan 100%."
                } else null
            )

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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan sebagai draf")
                }
            }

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
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccessColors.Green,
                    contentColor = Color.White
                )
            ) {
                Text("Simpan penerimaan", fontWeight = FontWeight.SemiBold)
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
    error: String? = null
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
                fontSize = 12.sp,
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