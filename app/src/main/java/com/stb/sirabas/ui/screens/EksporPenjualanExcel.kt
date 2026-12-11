package com.stb.sirabas.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val MIME_EXCEL =
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

private data class LaporanExcelPenjualan(
    val periode: String,
    val invoice: List<InvoicePenjualanUi>
)

@Composable
fun LaporanPenjualanDenganExcel(
    daftarInvoice: List<InvoicePenjualanUi>,
    onPesan: (String) -> Unit,
    lengkapiRiwayat: suspend (InvoicePenjualanUi) -> InvoicePenjualanUi = { it }
) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var laporanDipilih by remember {
        mutableStateOf<LaporanExcelPenjualan?>(null)
    }

    val pilihLokasi = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MIME_EXCEL)
    ) { uri ->
        val laporan = laporanDipilih
        laporanDipilih = null

        if (uri != null && laporan == null) {
            onPesan("Silakan pilih periode dan unduh laporan kembali.")
        } else if (uri != null && laporan != null) {
            scope.launch {
                try {
                    val invoice = laporan.invoice.map { lengkapiRiwayat(it) }
                    withContext(Dispatchers.IO) {
                        val output = resolver.openOutputStream(uri, "wt")
                            ?: error("Lokasi penyimpanan tidak dapat dibuka.")

                        output.use { tulisExcelPenjualan(it, laporan.copy(invoice = invoice)) }
                    }
                    onPesan("Laporan penjualan berhasil disimpan.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onPesan("Laporan belum bisa disimpan. Coba pilih lokasi lain.")
                }
            }
        }
    }

    LaporanPenjualanScreen(
        daftarInvoice = daftarInvoice,
        onUnduhExcel = { mulai, akhir, invoiceTerpilih ->
            val formatNama = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            val formatTampil = SimpleDateFormat(
                "d MMMM yyyy",
                Locale.forLanguageTag("id-ID")
            )

            laporanDipilih = LaporanExcelPenjualan(
                periode = "${formatTampil.format(mulai)} – ${formatTampil.format(akhir)}",
                invoice = invoiceTerpilih.toList()
            )

            val namaFile = "Penjualan_SIRABAS_Rincian_Transaksi_" +
                    "${formatNama.format(mulai)}_${formatNama.format(akhir)}.xlsx"

            pilihLokasi.launch(namaFile)
        }
    )
}

private data class LembarSirabas(
    val nama: String,
    val barisHeader: Int,
    val lebarKolom: List<Int> = List(10) { 28 },
    val barisHeaderTotal: Int? = null,
    val kolomRupiah: Set<Int> = emptySet(),
    val kolomTotalRupiah: Set<Int> = emptySet(),
    val kolomBerat: Set<Int> = emptySet(),
    val kolomTotalBerat: Set<Int> = emptySet(),
    val isi: ((List<Any>) -> Unit) -> Unit
)

internal fun tulisLembarSirabas(
    output: OutputStream,
    namaLembar: String,
    kolomBerat: Set<Int>,
    kolomTotalBerat: Set<Int>,
    isiLembar: ((List<Any>) -> Unit) -> Unit
) = tulisBukuSirabas(output, LembarSirabas(
    namaLembar, 7, barisHeaderTotal = 4, kolomBerat = kolomBerat,
    kolomTotalBerat = kolomTotalBerat, isi = isiLembar
))

private fun tulisBukuSirabas(output: OutputStream, vararg lembar: LembarSirabas) {
    val nsLembar = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    val nsRelasi = "http://schemas.openxmlformats.org/package/2006/relationships"
    val relDokumen =
        "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    val tipe = "application/vnd.openxmlformats-officedocument"

    ZipOutputStream(output.buffered()).use { zip ->
        fun bagian(nama: String, isi: String) {
            zip.putNextEntry(ZipEntry(nama))
            zip.write(isi.trimIndent().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val daftarLembar = lembar.mapIndexed { indeks, halaman -> (indeks + 1) to halaman }
        val jenisLembar = daftarLembar.joinToString("\n") { (id, _) ->
            """<Override PartName="/xl/worksheets/sheet$id.xml" ContentType="$tipe.spreadsheetml.worksheet+xml"/>"""
        }
        val namaLembar = daftarLembar.joinToString("\n") { (id, halaman) ->
            """<sheet name="${halaman.nama}" sheetId="$id" r:id="rId$id"/>"""
        }
        val relasiLembar = daftarLembar.joinToString("\n") { (id, _) ->
            """<Relationship Id="rId$id" Type="$relDokumen/worksheet" Target="worksheets/sheet$id.xml"/>"""
        }

        bagian(
            "[Content_Types].xml",
            """
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/xl/workbook.xml" ContentType="$tipe.spreadsheetml.sheet.main+xml"/>
              $jenisLembar
              <Override PartName="/xl/styles.xml" ContentType="$tipe.spreadsheetml.styles+xml"/>
            </Types>
            """
        )

        bagian(
            "_rels/.rels",
            """
            <Relationships xmlns="$nsRelasi">
              <Relationship Id="rId1" Type="$relDokumen/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
            """
        )

        bagian(
            "xl/workbook.xml",
            """
            <workbook xmlns="$nsLembar" xmlns:r="$relDokumen">
              <bookViews><workbookView/></bookViews>
              <sheets>$namaLembar</sheets>
            </workbook>
            """
        )

        bagian(
            "xl/_rels/workbook.xml.rels",
            """
            <Relationships xmlns="$nsRelasi">
              $relasiLembar
              <Relationship Id="rIdStyles" Type="$relDokumen/styles" Target="styles.xml"/>
            </Relationships>
            """
        )

        bagian("xl/styles.xml", """
            <styleSheet xmlns="$nsLembar">
              <numFmts count="1"><numFmt numFmtId="164" formatCode="&quot;Rp &quot;#,##0"/></numFmts>
              <fonts count="3"><font><sz val="11"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                <font><b/><sz val="15"/><color rgb="FF174D38"/><name val="Calibri"/></font></fonts>
              <fills count="4"><fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FF176344"/><bgColor indexed="64"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFF0F6F2"/><bgColor indexed="64"/></patternFill></fill></fills>
              <borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border>
                <border><left style="thin"><color rgb="FF94AA9B"/></left><right style="thin"><color rgb="FF94AA9B"/></right>
                  <top style="thin"><color rgb="FF94AA9B"/></top><bottom style="thin"><color rgb="FF94AA9B"/></bottom><diagonal/></border></borders>
              <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
              <cellXfs count="11"><xf xfId="0" numFmtId="0" fontId="0" fillId="0" borderId="0"/>
                <xf xfId="0" numFmtId="0" fontId="1" fillId="2" borderId="1" applyBorder="1" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
                <xf xfId="0" numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1">
                  <alignment vertical="top" wrapText="1"/>
                </xf>
                <xf xfId="0" numFmtId="164" fontId="0" fillId="0" borderId="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
                <xf xfId="0" numFmtId="4" fontId="0" fillId="0" borderId="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
                <xf xfId="0" numFmtId="0" fontId="0" fillId="3" borderId="1" applyBorder="1" applyFill="1" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>
                <xf xfId="0" numFmtId="164" fontId="0" fillId="3" borderId="1" applyBorder="1" applyFill="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
                <xf xfId="0" numFmtId="4" fontId="0" fillId="3" borderId="1" applyBorder="1" applyFill="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
                <xf xfId="0" numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1"/>
                <xf xfId="0" numFmtId="164" fontId="2" fillId="3" borderId="1" applyBorder="1" applyFont="1" applyFill="1" applyNumberFormat="1"/>
                <xf xfId="0" numFmtId="4" fontId="2" fillId="3" borderId="1" applyBorder="1" applyFont="1" applyFill="1" applyNumberFormat="1"/>
              </cellXfs>
              <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
            </styleSheet>
        """)

        daftarLembar.forEach { (id, halaman) ->
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet$id.xml"))
            val penulis = zip.bufferedWriter(Charsets.UTF_8)

            fun teksXml(teks: String): String = teks
                .filter { it >= ' ' || it == '\n' || it == '\r' || it == '\t' }
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")

            var nomorBaris = 0

            fun baris(vararg nilai: Any) {
                nomorBaris++
                val tinggi = when {
                    nomorBaris == halaman.barisHeader || nomorBaris == halaman.barisHeaderTotal -> 32
                    nomorBaris == halaman.barisHeaderTotal?.plus(1) -> 24
                    nomorBaris > halaman.barisHeader || nomorBaris in 1..2 -> 26
                    else -> 20
                }
                penulis.write("""<row r="$nomorBaris" ht="$tinggi" customHeight="1">""")

                nilai.forEachIndexed { indeks, isi ->
                    val gayaSel = when {
                        nomorBaris == halaman.barisHeader || nomorBaris == halaman.barisHeaderTotal -> 1
                        nomorBaris == halaman.barisHeaderTotal?.plus(1) -> when (indeks) {
                            in halaman.kolomTotalRupiah -> 9
                            in halaman.kolomTotalBerat -> 10
                            else -> 5
                        }
                        nomorBaris > halaman.barisHeader -> {
                            val selangSeling = nomorBaris % 2 == 0
                            when {
                                indeks in halaman.kolomRupiah -> if (selangSeling) 6 else 3
                                indeks in halaman.kolomBerat -> if (selangSeling) 7 else 4
                                else -> if (selangSeling) 5 else 2
                            }
                        }
                        nomorBaris == 1 || nomorBaris == 2 -> 8
                        else -> 0
                    }
                    val gaya = " s=\"$gayaSel\""
                    val alamat = "${'A' + indeks}$nomorBaris"
                    val teks = isi.toString()

                    // Excel menyimpan maksimal 15 digit secara presisi.
                    val angka = when (isi) {
                        is java.math.BigDecimal -> isi.stripTrailingZeros().precision() <= 15
                        is BigInteger, is Long, is Int ->
                            teks.removePrefix("-").length <= 15
                        else -> false
                    }
                    if (angka) {
                        penulis.write("""<c r="$alamat"$gaya><v>$teks</v></c>""")
                    } else {
                        penulis.write(
                            """<c r="$alamat"$gaya t="inlineStr"><is><t xml:space="preserve">"""
                        )
                        penulis.write(teksXml(teks))
                        penulis.write("</t></is></c>")
                    }
                }

                penulis.write("</row>")
            }

            penulis.write("""<worksheet xmlns="$nsLembar">""")
            penulis.write(
                """
                <sheetViews><sheetView workbookViewId="0" showGridLines="0">
                  <pane ySplit="${halaman.barisHeader}" topLeftCell="A${halaman.barisHeader + 1}" activePane="bottomLeft" state="frozen"/>
                </sheetView></sheetViews>
                <cols>
                  ${halaman.lebarKolom.mapIndexed { indeks, lebar ->
                      val kolom = indeks + 1
                      """<col min="$kolom" max="$kolom" width="$lebar" customWidth="1"/>"""
                  }.joinToString("\n")}
                </cols>
                <sheetData>
                """.trimIndent()
            )

            halaman.isi { kolom ->
                baris(*kolom.toTypedArray())
            }
            penulis.write("</sheetData></worksheet>")
            penulis.flush()
            zip.closeEntry()
        }
    }
}

private fun InvoicePenjualanUi.pembayaranLaporan(): List<BarisPembayaranInvoice> {
    val idTercatat = mutableSetOf<Long>()
    val histori = riwayatPembayaran.filter { bayar -> bayar.paymentId?.let(idTercatat::add) ?: true }
    return rincianPembayaranInvoice(total, jumlahDibayar, histori)
}

private fun tanggalPembayaranLaporan(bayar: BarisPembayaranInvoice): String {
    if (bayar.waktu == null || !bayar.tanggal.contains(':')) return bayar.tanggal
    return SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID")).format(bayar.waktu)
}

private fun keteranganPembayaranLaporan(bayar: BarisPembayaranInvoice): String =
    when {
        bayar.nominal == null -> bayar.keterangan
        bayar.sisaSetelahBayar == BigInteger.ZERO -> "Pelunasan"
        bayar.sisaSetelahBayar != null -> "Cicilan piutang"
        else -> bayar.keterangan
    }

private fun tulisExcelPenjualan(
    output: OutputStream,
    laporan: LaporanExcelPenjualan
) {
    val pembayaranPerInvoice = laporan.invoice.associate { it.nomor to it.pembayaranLaporan() }
    val ringkasan = LembarSirabas(
        nama = "Penjualan",
        barisHeader = 7,
        lebarKolom = listOf(20, 20, 31, 14, 26, 27, 18, 19, 19, 15),
        barisHeaderTotal = 4,
        kolomRupiah = setOf(6, 7, 8),
        kolomTotalRupiah = setOf(1, 2, 3)
    ) { baris ->
        baris(listOf("PT. Sri Tani Berkah"))
        baris(listOf("Laporan penjualan"))
        baris(listOf("Periode", laporan.periode))
        baris(listOf("Jumlah invoice", "Total penjualan (Rp)", "Total dibayar (Rp)", "Total piutang (Rp)"))
        baris(listOf(
            laporan.invoice.size,
            laporan.invoice.sumOf { it.total },
            laporan.invoice.sumOf { it.jumlahDibayar.toBigInteger() },
            laporan.invoice.sumOf { it.sisaPiutang }
        ))
        baris(listOf("Total invoice dan status akhir ditampilkan sekali per nomor invoice."))
        baris(listOf(
            "Nomor invoice", "Tanggal pemesanan", "Pelanggan", "Jenis produk", "Tanggal pembayaran",
            "Keterangan pembayaran", "Nominal pembayaran", "Total invoice", "Sisa setelah bayar", "Status invoice"
        ))

        laporan.invoice.forEach { invoice ->
            val jenisProduk = invoice.daftarItem.map { it.produk.nama }.distinct().size
            val pembayaran = pembayaranPerInvoice.getValue(invoice.nomor)
                .ifEmpty { listOf(BarisPembayaranInvoice("Belum ada pembayaran", "", "", null)) }
            pembayaran.forEachIndexed { indeks, bayar ->
                baris(listOf(
                    invoice.nomor,
                    formatTanggalPesananInvoice(invoice.tanggal),
                    invoice.pelanggan,
                    if (indeks == 0 && invoice.daftarItem.isNotEmpty()) jenisProduk else "",
                    tanggalPembayaranLaporan(bayar),
                    keteranganPembayaranLaporan(bayar),
                    bayar.nominal ?: "",
                    if (indeks == 0) invoice.total else "",
                    bayar.sisaSetelahBayar ?: if (invoice.jumlahDibayar == 0L) invoice.sisaPiutang else "",
                    if (indeks != 0) "" else if (invoice.lunas) "Lunas" else "Piutang"
                ))
            }
        }
    }
    val pembayaran = LembarSirabas(
        "Pembayaran", 4, lebarKolom = listOf(20, 20, 31, 26, 27, 19, 17, 19, 20),
        kolomRupiah = setOf(7, 8)
    ) { baris ->
        baris(listOf("Riwayat pembayaran invoice"))
        baris(listOf("Periode tanggal pesanan", laporan.periode))
        baris(listOf("Pembayaran untuk invoice pada periode pesanan, diurutkan berdasarkan waktu pembayaran."))
        baris(listOf("Nomor invoice", "Tanggal pemesanan", "Pelanggan", "Tanggal pembayaran", "Keterangan",
            "Metode pembayaran", "ID pembayaran", "Nominal pembayaran", "Sisa setelah bayar"))
        laporan.invoice.flatMap { invoice ->
            pembayaranPerInvoice.getValue(invoice.nomor).map { invoice to it }
        }.sortedWith(compareBy({ it.second.waktu == null }, { it.second.waktu }, { it.first.nomor }, { it.second.id }))
            .forEach { (invoice, bayar) ->
                baris(listOf(invoice.nomor, formatTanggalPesananInvoice(invoice.tanggal), invoice.pelanggan,
                    tanggalPembayaranLaporan(bayar), keteranganPembayaranLaporan(bayar), bayar.metode,
                    bayar.id ?: "", bayar.nominal ?: "", bayar.sisaSetelahBayar ?: ""))
            }
    }
    val produk = LembarSirabas(
        "Produk Pesanan", 4, lebarKolom = listOf(20, 20, 31, 28, 20, 18, 12, 14, 19, 19),
        kolomRupiah = setOf(8, 9), kolomBerat = setOf(6)
    ) { baris ->
        baris(listOf("Rincian produk per pesanan"))
        baris(listOf("Periode tanggal pesanan", laporan.periode))
        baris(listOf("Kuantitas dicatat sesuai satuan pada invoice."))
        baris(listOf("Nomor invoice", "Tanggal pemesanan", "Pelanggan", "Produk", "Jenis produk",
            "Kemasan", "Qty", "Satuan", "Harga satuan", "Subtotal"))
        laporan.invoice.forEach { invoice ->
            val identitas = listOf(invoice.nomor, formatTanggalPesananInvoice(invoice.tanggal), invoice.pelanggan)
            if (invoice.daftarItem.isEmpty()) {
                baris(identitas + listOf("Rincian produk belum tersedia", "", "", "", "", "", ""))
            }
            invoice.daftarItem.forEach { item ->
                val produkPesanan = item.produk
                val jenis = produkPesanan.jenisProduk.orEmpty().replace('_', ' ').ifBlank { "—" }
                val qty = if (produkPesanan.isHasilSampingPerKg) item.jumlahKg.toBigDecimal() else item.jumlah.toBigDecimal()
                baris(identitas + listOf(produkPesanan.nama, jenis, produkPesanan.kemasan.orEmpty(),
                    qty, produkPesanan.satuanJual, item.hargaSatuan, item.subtotal.toBigInteger()))
            }
        }
    }
    tulisBukuSirabas(output, ringkasan, pembayaran, produk)
}
