package com.stb.sirabas.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.stb.sirabas.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun rememberSimpanGambarInvoice(
    invoice: InvoicePenjualanUi,
    namaPt: String,
    alamatPt: String,
    teleponPt: String
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pesanUnduh by remember { mutableStateOf<String?>(null) }
    pesanUnduh?.let { pesan ->
        DialogPesanSirabas("Unduh invoice", pesan, onTutup = { pesanUnduh = null })
    }

    val pilihLokasi = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { tujuan ->
        if (tujuan != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        tulisGambarInvoice(
                            context = context,
                            tujuan = tujuan,
                            invoice = invoice,
                            namaPt = namaPt,
                            alamatPt = alamatPt,
                            teleponPt = teleponPt
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("SIRABAS", "Gagal menyimpan PNG invoice", e)
                    pesanUnduh = "Gambar invoice belum bisa disimpan. Coba pilih lokasi lain."
                }

            }
        }
    }

    return {
        val namaFile = invoice.nomor.replace(Regex("[^A-Za-z0-9_-]"), "-")
        pilihLokasi.launch("$namaFile.png")
    }
}

private fun tulisGambarInvoice(
    context: Context,
    tujuan: Uri,
    invoice: InvoicePenjualanUi,
    namaPt: String,
    alamatPt: String,
    teleponPt: String
) {
    val formatAngka = NumberFormat.getIntegerInstance(
        Locale.forLanguageTag("id-ID")
    )

    fun rupiah(nilai: BigInteger): String = "Rp${formatAngka.format(nilai)}"

    val hijau = Color.rgb(23, 99, 68)
    val tinta = Color.rgb(32, 48, 40)
    val abu = Color.rgb(83, 99, 90)

    val lebarGambar = 1000
    val margin = 60
    val lebarTeks = lebarGambar - 2 * margin

    val logo = requireNotNull(context.getDrawable(R.drawable.logo_stb)) {
        "Logo Sri Tani tidak ditemukan."
    }.mutate()

    // Pertahankan proporsi asli logo.
    val lebarAsli = logo.intrinsicWidth.coerceAtLeast(1)
    val tinggiAsli = logo.intrinsicHeight.coerceAtLeast(1)
    val skala = 120f / maxOf(lebarAsli, tinggiAsli)
    val lebarLogo = (lebarAsli * skala).roundToInt().coerceAtLeast(1)
    val tinggiLogo = (tinggiAsli * skala).roundToInt().coerceAtLeast(1)

    // Ukur semua teks sebelum membuat PNG agar baris terakhir tidak terpotong.
    data class Baris(
        val kolom: List<StaticLayout>,
        val lebar: List<Int>,
        val jarak: Int,
        val latar: Int?,
        val tabel: Boolean
    ) {
        val tinggi: Int get() = kolom.maxOf { it.height } + jarak
    }
    val daftarBaris = mutableListOf<Baris>()

    fun layoutTeks(
        teks: String,
        lebar: Int,
        ukuran: Float,
        warna: Int,
        tebal: Boolean,
        rataKanan: Boolean = false
    ): StaticLayout {
        val pena = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            color = warna
            textSize = ukuran
            typeface = if (tebal) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        return StaticLayout.Builder
            .obtain(teks, 0, teks.length, pena, lebar)
            .setAlignment(if (rataKanan) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()

    }

    fun tambahTeks(
        teks: String,
        ukuran: Float = 30f,
        warna: Int = tinta,
        tebal: Boolean = false,
        jarakBawah: Int = 12
    ) {
        daftarBaris.add(Baris(listOf(layoutTeks(teks, lebarTeks, ukuran, warna, tebal)),
            listOf(lebarTeks), jarakBawah, null, false))
    }

    fun tambahBarisTabel(teks: List<String>, lebar: List<Int>, header: Boolean = false) {
        val sel = teks.mapIndexed { indeks, nilai ->
            layoutTeks(nilai, lebar[indeks] - 24, 24f, if (header) hijau else tinta,
                header, rataKanan = indeks == teks.lastIndex)
        }
        daftarBaris.add(Baris(sel, lebar, 24, if (header) Color.rgb(232, 242, 235) else null, true))
    }

    tambahTeks(namaPt, ukuran = 40f, warna = hijau, tebal = true)

    if (alamatPt.isNotBlank()) {
        tambahTeks(alamatPt, ukuran = 25f, warna = abu)
    }
    if (teleponPt.isNotBlank()) {
        tambahTeks("Telp. $teleponPt", ukuran = 25f, warna = abu)
    }

    tambahTeks("INVOICE", ukuran = 48f, tebal = true)
    tambahTeks(invoice.nomor, warna = hijau, tebal = true)
    tambahTeks("Tanggal pesanan: ${formatTanggalPesananInvoice(invoice.tanggal)}")
    tambahTeks("Pelanggan: ${invoice.pelanggan}", jarakBawah = 32)
    tambahTeks("Rincian pesanan", ukuran = 32f, tebal = true)

    val kolomProduk = listOf(340, 130, 200, 210)
    tambahBarisTabel(listOf("Produk", "Jumlah", "Harga satuan", "Subtotal"), kolomProduk, header = true)
    if (invoice.daftarItem.isEmpty()) tambahTeks("Rincian produk belum tersedia.", warna = abu)
    invoice.daftarItem.forEach { item ->
        val produk = item.produk
        tambahBarisTabel(listOf("${produk.nama} · ${produk.kemasan}",
            "${item.jumlahUntukInvoice()} ${produk.satuanJual}", rupiah(item.hargaSatuan.toBigInteger()),
            rupiah(item.subtotal.toBigInteger())), kolomProduk)
    }
    tambahTeks("", jarakBawah = 4)

    tambahTeks(
        teks = "Total invoice: ${rupiah(invoice.total)}",
        ukuran = 36f,
        warna = hijau,
        tebal = true
    )
    tambahTeks("Sudah dibayar: ${rupiah(invoice.jumlahDibayar.toBigInteger())}")
    tambahTeks("Status: ${if (invoice.lunas) "Lunas" else "Piutang"}")

    if (invoice.jumlahDibayar > 0L && !invoice.metodePembayaran.isNullOrBlank()) {
        tambahTeks("Metode pembayaran terakhir: ${invoice.metodePembayaran}")
    }

    if (!invoice.lunas) {
        tambahTeks("Sisa piutang: ${rupiah(invoice.sisaPiutang)}", tebal = true)
    }

    tambahTeks("", jarakBawah = 4)
    tambahTeks("Riwayat pembayaran", ukuran = 32f, warna = hijau, tebal = true)
    val pembayaran = invoice.rincianPembayaran()
    if (pembayaran.isEmpty()) {
        tambahTeks("Belum ada pembayaran tercatat.", warna = abu)
    } else {
        val kolomBayar = listOf(205, 260, 190, 225)
        tambahBarisTabel(listOf("Pembayaran", "Tanggal", "Metode", "Nominal"), kolomBayar, header = true)
        pembayaran.forEach { bayar ->
            val nominal = bayar.nominal?.toBigInteger()?.let(::rupiah) ?: "—"
            tambahBarisTabel(listOf(bayar.keterangan, bayar.tanggal, bayar.metode.ifBlank { "—" }, nominal),
                kolomBayar)
        }
    }

    tambahTeks("", jarakBawah = 16)
    val awalBagianTransfer = daftarBaris.size
    tambahTeks("Transfer bank $REKENING_BANK", warna = hijau, tebal = true)
    tambahTeks(REKENING_NOMOR, ukuran = 36f, tebal = true)
    tambahTeks("a.n. $REKENING_PEMILIK", warna = abu)

    val awalTeks = margin + tinggiLogo + 16
    val tinggiGambar = awalTeks + margin + daftarBaris.sumOf { it.tinggi }

    val bitmap = Bitmap.createBitmap(
        lebarGambar,
        tinggiGambar,
        Bitmap.Config.ARGB_8888
    )

    try {
        val kanvas = Canvas(bitmap)
        kanvas.drawColor(Color.WHITE)

        logo.setBounds(margin, margin, margin + lebarLogo, margin + tinggiLogo)
        logo.draw(kanvas)

        val kuas = Paint(Paint.ANTI_ALIAS_FLAG)
        var posisiY = awalTeks
        daftarBaris.forEachIndexed { indeks, baris ->
            if (indeks == awalBagianTransfer) {
                kuas.color = hijau
                kuas.strokeWidth = 3f
                kanvas.drawLine(margin.toFloat(), posisiY - 14f, (lebarGambar - margin).toFloat(), posisiY - 14f, kuas)
            }
            baris.latar?.let { warna ->
                kuas.color = warna
                kanvas.drawRect(margin.toFloat(), posisiY.toFloat(), (lebarGambar - margin).toFloat(),
                    (posisiY + baris.tinggi).toFloat(), kuas)
            }

            var posisiX = margin
            baris.kolom.forEachIndexed { kolom, layout ->
                val inset = if (baris.tabel) 12 else 0
                kanvas.save()
                kanvas.translate((posisiX + inset).toFloat(), (posisiY + inset).toFloat())
                layout.draw(kanvas)
                kanvas.restore()
                posisiX += baris.lebar[kolom]
            }
            posisiY += baris.tinggi
            if (baris.tabel) {
                kuas.color = Color.rgb(204, 216, 206)
                kuas.strokeWidth = 1f
                kanvas.drawLine(margin.toFloat(), posisiY.toFloat(), (lebarGambar - margin).toFloat(), posisiY.toFloat(), kuas)
            }
        }

        val output = context.contentResolver.openOutputStream(tujuan, "wt")
            ?: throw IOException("File tujuan tidak dapat dibuka.")

        output.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IOException("Gambar PNG gagal ditulis.")
            }
        }
    } finally {
        bitmap.recycle()
    }
}