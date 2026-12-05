package com.stb.sirabas.ui.screens

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Locale

data class KarungDipindaiUi(
    val nomorPesanan: String,
    val namaProduk: String,
    val kemasan: String
)

private fun namaUntukPindai(nama: String): String =
    nama.trim().lowercase(Locale.ROOT).removePrefix("beras ").trim()

private fun samaProduk(
    namaPertama: String,
    kemasanPertama: String,
    namaKedua: String,
    kemasanKedua: String
): Boolean =
    namaUntukPindai(namaPertama) == namaUntukPindai(namaKedua) &&
            kemasanPertama.trim().equals(kemasanKedua.trim(), ignoreCase = true)

private data class LabelKarungServer(
    val kode: String,
    val produk: HasilUtamaProduksiUi
)

private fun labelServerDariQr(
    kode: String,
    batchProduksi: List<BatchProduksiUi>
): LabelKarungServer? {
    val kodeApi = kodeKarungApiDariQr(kode, batchProduksi) ?: return null
    val matchApi = Regex("""^(.+)-K(\d+)$""").matchEntire(kodeApi) ?: return null
    val (kodeBatch, teksNomor) = matchApi.destructured
    val batch = batchProduksi.firstOrNull { it.kode == kodeBatch } ?: return null
    val nomor = teksNomor.toBigIntegerOrNull() ?: return null
    val indeksProduk = indeksProdukUntukNomorKarung(batch, nomor) ?: return null
    val produk = batch.rincian.hasilUtama.getOrNull(indeksProduk) ?: return null
    return LabelKarungServer(kodeApi, produk)
}

@Composable
fun PersiapanDenganPemindai(
    daftarPesanan: List<NotifikasiPesananProduksiUi>,
    batchProduksi: List<BatchProduksiUi>,
    hasilPindai: MutableMap<String, KarungDipindaiUi>,
    onScanBerhasil: (suspend (nomorPesanan: String, kodeKarung: String) -> Boolean)? = null,
    onPeriksaPengiriman: (NotifikasiPesananProduksiUi) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = remember(context) {
        val opsi = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()

        GmsBarcodeScanning.getClient(context, opsi)
    }

    var sedangMemindai by remember { mutableStateOf(false) }
    var sedangMengirim by remember { mutableStateOf(false) }
    val pesananKini by rememberUpdatedState(daftarPesanan)
    val batchKini by rememberUpdatedState(batchProduksi)

    fun beriPesan(teks: String) {
        Toast.makeText(context, teks, Toast.LENGTH_LONG).show()
    }

    fun jumlahUntuk(nomor: String, item: ItemPersiapanProduksiUi): Int =
        hasilPindai.values.count { karung ->
            karung.nomorPesanan == nomor &&
                    samaProduk(
                        karung.namaProduk, karung.kemasan,
                        item.namaProduk, item.kemasan
                    )
        }

    fun catatQr(nomorPesanan: String, isiQr: String?) {
        val kode = isiQr.orEmpty().trim()
        if (kode.isBlank()) {
            beriPesan("QR tidak berisi kode karung.")
            return
        }

        val pesanan = pesananKini.firstOrNull { it.nomorPesanan == nomorPesanan }

        if (pesanan == null) {
            beriPesan("Pesanan ini sudah tidak tersedia.")
            return
        }

        val label = labelServerDariQr(kode, batchKini)
        if (label == null) {
            beriPesan("QR tidak cocok dengan label batch yang tersedia.")
            return
        }

        val sudahAda = hasilPindai[label.kode]
        if (sudahAda != null) {
            beriPesan("Karung ini sudah dipindai untuk ${sudahAda.nomorPesanan}.")
            return
        }

        val namaProduk = label.produk.namaProduk
        val kemasanProduk = label.produk.kemasan

        val kirimScan = onScanBerhasil
        if (kirimScan == null) {
            beriPesan("Layanan server tidak tersedia. QR belum dicatat.")
            return
        }

        sedangMengirim = true
        scope.launch {
            try {
                if (kirimScan(nomorPesanan, label.kode)) {
                    hasilPindai[label.kode] = KarungDipindaiUi(
                        nomorPesanan = nomorPesanan,
                        namaProduk = namaProduk,
                        kemasan = kemasanProduk
                    )
                    beriPesan("${label.kode} berhasil diverifikasi server.")
                } else {
                    beriPesan("${label.kode} belum diproses server. Periksa pesan error lalu pindai ulang.")
                }
            } finally {
                sedangMengirim = false
            }
        }
    }

    val pesananUntukLayar = daftarPesanan.map { pesanan ->
        pesanan.copy(
            daftarItem = pesanan.daftarItem.map { item ->
                item.copy(
                    jumlahDipindai = item.jumlahDipindai +
                            jumlahUntuk(pesanan.nomorPesanan, item)
                )
            }
        )
    }

    AlurPersiapanPesananScreen(
        daftarPesanan = pesananUntukLayar,
        onPindaiKarung = { pesanan ->
            if (!sedangMemindai && !sedangMengirim) {
                sedangMemindai = true
                try {
                    scanner.startScan()
                        .addOnSuccessListener { barcode ->
                            catatQr(pesanan.nomorPesanan, barcode.rawValue)
                        }
                        .addOnFailureListener {
                            beriPesan("Pemindai belum bisa dibuka. Periksa Google Play services dan coba lagi.")
                        }
                        .addOnCompleteListener {
                            sedangMemindai = false
                        }
                } catch (e: RuntimeException) {
                    sedangMemindai = false
                    beriPesan("Pemindai tidak tersedia pada perangkat ini.")
                }
            }
        },
        onPeriksaPengiriman = onPeriksaPengiriman
    )
}