package com.stb.sirabas.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

private data class DataEksporProduksi(
    val permintaan: PermintaanLaporanProduksiUi,
    val penerimaan: List<BahanBakuUi>,
    val batch: List<BatchProduksiUi>
)

@Composable
fun LaporanProduksiDenganExcel(
    penerimaan: List<BahanBakuUi>,
    batchProduksi: List<BatchProduksiUi>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pilihan by remember { mutableStateOf<DataEksporProduksi?>(null) }

    var pesanEkspor by remember { mutableStateOf<String?>(null) }
    pesanEkspor?.let { pesan ->
        DialogPesanSirabas("Unduh laporan produksi", pesan, onTutup = { pesanEkspor = null })
    }

    val pilihLokasi = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        val data = pilihan
        pilihan = null

        if (uri != null && data == null) {
            pesanEkspor = "Pilih kembali periode dan tekan Unduh Excel."
        } else if (uri != null && data != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri, "wt")
                            ?: error("Lokasi penyimpanan tidak dapat dibuka.")

                        output.use { tulisLaporanProduksi(it, data) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    pesanEkspor = "Laporan belum bisa disimpan. Coba pilih lokasi lain."
                }

            }
        }
    }

    LaporanProduksiScreen(
        onUnduhExcel = { permintaan ->
            pilihan = DataEksporProduksi(
                permintaan = permintaan,
                penerimaan = penerimaan.toList(),
                batch = batchProduksi.toList()
            )

            val jenis = permintaan.jenis.replace(' ', '_')
            pilihLokasi.launch(
                "SIRABAS_Produksi_Rincian_${jenis}_${permintaan.tanggalMulai}_${permintaan.tanggalAkhir}.xlsx"
            )
        }
    )
}

private fun tulisLaporanProduksi(
    output: OutputStream,
    data: DataEksporProduksi
) {
    val permintaan = data.permintaan
    val mulai = permintaan.tanggalMulai
    val akhir = permintaan.tanggalAkhir

    // Tanggal dari formulir laporan dan data produksi memakai yyyy-MM-dd.
    val formatTanggal = Regex("""^\d{4}-\d{2}-\d{2}""")
    fun tanggal(nilai: String) = formatTanggal.find(nilai)?.value.orEmpty()

    val (kolomBerat, kolomTotalBerat) = when (permintaan.jenis) {
        "Bahan baku masuk" -> setOf(5, 6, 7, 8) to setOf(1)
        "Hasil produksi" -> setOf(6) to setOf(0, 1, 2, 3)
        else -> setOf(3) to setOf(0, 1, 2)
    }

    tulisLembarSirabas(output, permintaan.jenis, kolomBerat, kolomTotalBerat) { baris ->
        baris(listOf("PT. Sri Tani Berkah"))
        baris(listOf(permintaan.jenis))

        when (permintaan.jenis) {
            "Bahan baku masuk" -> {
                baris(listOf("Periode", mulai, akhir))
                val penerimaanPeriode = data.penerimaan
                    .filter { tanggal(it.tanggal) in mulai..akhir }
                    .sortedBy { it.tanggal }
                baris(listOf("Jumlah penerimaan", "Total berat masuk (kg)"))
                baris(listOf(penerimaanPeriode.size, penerimaanPeriode.sumOf { it.beratKg.toBigDecimal() }))
                baris(emptyList())
                baris(
                    listOf(
                        "Kode lot", "Tanggal masuk", "Jenis bahan",
                        "Pemasok", "Daerah asal", "Berat masuk (kg)",
                        "Kadar air (%)", "Derajat sosoh (%)", "Broken (%)", "Petugas"
                    )
                )

                penerimaanPeriode.forEach { bahan ->
                    baris(
                        listOf(
                            bahan.kode, tanggal(bahan.tanggal), bahan.jenis,
                            bahan.supplier, bahan.asalDaerah, bahan.beratKg.toBigDecimal(),
                            bahan.kadarAir?.toBigDecimal() ?: "", bahan.derajatSosoh?.toBigDecimal() ?: "",
                            bahan.broken?.toBigDecimal() ?: "", bahan.petugas
                        )
                    )
                }

            }

            "Hasil produksi" -> {
                baris(listOf("Periode", mulai, akhir))
                val batchPeriode = data.batch
                    .filter { tanggal(it.tanggal) in mulai..akhir }
                    .sortedBy { it.tanggal }
                baris(listOf("Total bahan dipakai (kg)", "Total hasil utama (kg)", "Total hasil samping (kg)", "Total susut (kg)"))
                baris(listOf(
                    batchPeriode.sumOf { it.beratInput },
                    batchPeriode.sumOf { it.rincian.totalUtamaKg },
                    batchPeriode.sumOf { it.rincian.totalSampingKg },
                    batchPeriode.sumOf { it.susut }
                ))
                baris(emptyList())
                baris(
                    listOf(
                        "Nomor batch", "Tanggal produksi", "Kode lot bahan", "Kategori",
                        "Produk", "Kemasan", "Berat (kg)", "Qty karung penuh"
                    )
                )

                if (batchPeriode.isEmpty()) {
                    baris(listOf("Belum ada produksi pada periode ini."))
                }

                batchPeriode.forEach { batch ->
                    baris(
                        listOf(
                            batch.kode, tanggal(batch.tanggal), batch.kodeBahan,
                            "Bahan dipakai", "", "", batch.beratInput, ""
                        )
                    )

                    batch.rincian.hasilUtama.forEach { hasil ->
                        baris(
                            listOf(
                                batch.kode, tanggal(batch.tanggal), batch.kodeBahan,
                                "Hasil utama", hasil.namaProduk,
                                hasil.kemasan, hasil.beratKg, jumlahKarungLabel(hasil) ?: ""
                            )
                        )
                    }

                    batch.rincian.hasilSamping.forEach { hasil ->
                        baris(
                            listOf(
                                batch.kode, tanggal(batch.tanggal), batch.kodeBahan,
                                "Hasil samping", hasil.namaProduk,
                                "Curah", hasil.beratKg, ""
                            )
                        )
                    }

                    baris(
                        listOf(
                            batch.kode, tanggal(batch.tanggal), batch.kodeBahan,
                            "Susut", "", "", batch.susut, ""
                        )
                    )
                }
            }

            "Stok gudang" -> {
                baris(listOf("Posisi per tanggal", akhir))

                // Stok akhir juga mencakup penerimaan dan batch sebelum tanggal mulai.
                val batchSampaiAkhir = data.batch.filter { tanggal(it.tanggal) in "0000-01-01"..akhir }
                val lotSampaiAkhir = data.penerimaan.filter { tanggal(it.tanggal) in "0000-01-01"..akhir }
                    .sortedBy { it.tanggal }

                val utama = batchSampaiAkhir
                    .flatMap { it.rincian.hasilUtama }
                    .groupBy { it.namaProduk to it.kemasan }

                val samping = batchSampaiAkhir
                    .flatMap { it.rincian.hasilSamping }
                    .groupBy { it.namaProduk }

                baris(listOf("Sisa bahan baku (kg)", "Hasil utama kumulatif (kg)", "Hasil samping kumulatif (kg)"))
                baris(listOf(
                    lotSampaiAkhir.sumOf { sisaLotKg(it, batchSampaiAkhir) },
                    utama.values.sumOf { hasil -> hasil.sumOf { it.beratKg } },
                    samping.values.sumOf { hasil -> hasil.sumOf { it.beratKg } }
                ))
                baris(emptyList())
                baris(listOf("Kategori", "Kode lot atau produk", "Jenis bahan / kemasan", "Berat (kg)", "Dasar angka", "Tanggal masuk lot"))

                lotSampaiAkhir.forEach { bahan ->
                    baris(
                        listOf(
                            "Bahan baku", bahan.kode, bahan.jenis,
                            sisaLotKg(bahan, batchSampaiAkhir), "Sisa setelah pemakaian", tanggal(bahan.tanggal)
                        )
                    )
                }

                utama.forEach { (produk, hasil) ->
                    baris(
                        listOf(
                            "Hasil utama", produk.first, produk.second,
                            hasil.sumOf { it.beratKg }, "Kumulatif sebelum pengeluaran", ""
                        )
                    )
                }

                samping.forEach { (nama, hasil) ->
                    baris(
                        listOf(
                            "Hasil samping", nama, "Curah",
                            hasil.sumOf { it.beratKg }, "Kumulatif sebelum pengeluaran", ""
                        )
                    )
                }
            }

            else -> error("Jenis laporan tidak dikenali: ${permintaan.jenis}")
        }
    }
}