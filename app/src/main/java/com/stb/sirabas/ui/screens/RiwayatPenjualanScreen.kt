
package com.stb.sirabas.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.stb.sirabas.data.repository.ApiResult
import com.stb.sirabas.ui.theme.SIRABASTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import java.text.NumberFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class PembayaranInvoiceUi(
    val waktu: String,
    val nominal: Long,
    val metode: String,
    val buktiTransfer: Uri? = null,
    val paymentId: Long? = null,
    val buktiTransferTersedia: Boolean = false
)

data class InvoicePenjualanUi(
    val nomor: String,
    val tanggal: String,
    val pelanggan: String,
    val daftarItem: List<ItemPesananUi>,
    val jumlahDibayar: Long,
    val metodePembayaran: String?,
    val riwayatPembayaran: List<PembayaranInvoiceUi> = emptyList(),
    val totalTersimpan: Long? = null
) {
    val total: BigInteger
        get() = totalTersimpan?.toBigInteger()
            ?: daftarItem.fold(BigInteger.ZERO) { subtotal, item ->
                subtotal + item.subtotal.toBigInteger()
            }

    val sisaPiutang: BigInteger
        get() = (total - jumlahDibayar.toBigInteger()).max(BigInteger.ZERO)

    val lunas: Boolean
        get() = sisaPiutang == BigInteger.ZERO
}

internal fun formatWaktuPembayaran(value: String, locale: Locale): String {
    val tanggal = bacaWaktuPembayaran(value) ?: return value
    val pola = if (value.length == 10) "dd MMMM yyyy" else "dd MMMM yyyy, HH:mm"
    return SimpleDateFormat(pola, locale).format(tanggal)
}

internal fun bacaWaktuPembayaran(value: String): java.util.Date? {
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss.SSS",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd"
    )

    for (pattern in patterns) {
        val parser = SimpleDateFormat(pattern, Locale.US).apply {
            isLenient = false
            if (pattern.endsWith("'Z'")) {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        val position = ParsePosition(0)
        val date = parser.parse(value, position)

        if (date != null && position.index == value.length) {
            return date
        }
    }

    return null
}

private fun decodePaymentProof(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }

    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
    var sampleSize = 1

    while (maxDimension / sampleSize > 1600) {
        sampleSize *= 2
    }

    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
    )
}

@Composable
fun RiwayatPenjualanScreen(
    daftarInvoice: List<InvoicePenjualanUi>,
    namaPt: String,
    alamatPt: String,
    teleponPt: String,
    onUnduhGambar: ((InvoicePenjualanUi) -> Unit)? = null,
    onCetak: ((InvoicePenjualanUi) -> Unit)? = null,
    onUnggahBuktiTransfer: (String, Long, Uri) -> Unit = { _, _, _ -> },
    onAmbilBuktiTransfer: suspend (String, Long) -> ApiResult<ByteArray> =
        { _, _ -> ApiResult.Error("Bukti transfer tidak tersedia.") },
    onAmbilRincianInvoice: suspend (String) -> Unit = {},
    onInvoiceDiperbarui: (InvoicePenjualanUi) -> Unit
) {
    val context = LocalContext.current
    val warna = MaterialTheme.colorScheme
    val locale = remember { Locale.forLanguageTag("id-ID") }
    val formatAngka = remember { NumberFormat.getIntegerInstance(locale) }

    var pencarian by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Semua") }
    var nomorTerpilih by rememberSaveable { mutableStateOf<String?>(null) }
    var halaman by rememberSaveable { mutableStateOf("detail") }
    var pesan by rememberSaveable { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // =================================================
    // SISTEM ONBOARDING PENJUALAN
    // =================================================

    val listState = rememberLazyListState()
    val targetAktif = LocalPanduanTargetAktif.current.value

    LaunchedEffect(targetAktif, halaman, nomorTerpilih) {

        if (nomorTerpilih == null && halaman == "detail") {

            val indeksTujuan = when (targetAktif) {
                "penjualan-header" -> 0
                "penjualan-pencarian" -> 1
                "penjualan-filter" -> 2
                "penjualan-daftar-invoice" -> 3
                else -> -1
            }

            if (indeksTujuan >= 0) {
                listState.animateScrollToItem(indeksTujuan)
            }
        }
    }

    // =================================================
    // DATA INVOICE
    // =================================================

    val invoice = daftarInvoice.firstOrNull {
        it.nomor == nomorTerpilih
    }

    val nomorInvoiceAktif = invoice?.nomor
    var memuatRincian by remember(nomorInvoiceAktif) { mutableStateOf(nomorInvoiceAktif != null) }
    LaunchedEffect(nomorInvoiceAktif) {
        if (nomorInvoiceAktif != null) {
            try {
                onAmbilRincianInvoice(nomorInvoiceAktif)
            } finally {
                memuatRincian = false
            }
        }
    }

    var buktiTampil by remember(invoice?.nomor) {
        mutableStateOf<Bitmap?>(null)
    }

    var sedangMemuatBukti by remember(invoice?.nomor) {
        mutableStateOf(false)
    }

    fun rupiah(nilai: Number): String =
        "Rp${formatAngka.format(nilai)}"

    fun kembali() {
        if (halaman == "detail") {
            nomorTerpilih = null
        } else {
            halaman = "detail"
        }
    }

    BackHandler(enabled = invoice != null) {
        kembali()
    }

    if (pesan != null) {
        DialogPesanSirabas(
            judul = "Pemberitahuan",
            pesan = pesan.orEmpty(),
            onTutup = { pesan = null }
        )
    }

    // =================================================
    // DETAIL INVOICE
    // =================================================

    if (invoice != null) {

        fun lihatBuktiTransfer(pembayaran: PembayaranInvoiceUi) {

            val uri = pembayaran.buktiTransfer

            if (uri != null && !pembayaran.buktiTransferTersedia) {

                val intent = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "image/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    pesan = "Aplikasi pembuka gambar tidak tersedia."
                } catch (_: SecurityException) {
                    pesan = "Akses ke bukti transfer sudah berakhir."
                }

                return
            }

            val paymentId = pembayaran.paymentId

            if (paymentId == null || !pembayaran.buktiTransferTersedia) {
                pesan = "Bukti transfer belum tersedia."
                return
            }

            scope.launch {

                buktiTampil = null
                sedangMemuatBukti = true

                when (
                    val result = onAmbilBuktiTransfer(
                        invoice.nomor,
                        paymentId
                    )
                ) {

                    is ApiResult.Success -> {

                        val bitmap = withContext(Dispatchers.IO) {
                            decodePaymentProof(result.data)
                        }

                        if (bitmap == null) {
                            pesan = "Bukti transfer tidak dapat ditampilkan."
                        } else {
                            buktiTampil = bitmap
                        }
                    }

                    is ApiResult.Error -> {
                        pesan = result.message
                    }
                }

                sedangMemuatBukti = false
            }
        }

        when (halaman) {

            // =========================================
            // CATAT PEMBAYARAN
            // =========================================

            "bayar" -> {

                fun simpan(
                    nominal: Long,
                    metode: String,
                    bukti: Uri?
                ) {

                    if (halaman != "bayar") return

                    if (
                        nominal <= 0L ||
                        nominal.toBigInteger() > invoice.sisaPiutang
                    ) {
                        pesan = "Periksa nominal dan sisa piutang invoice."
                        return
                    }

                    if (
                        invoice.jumlahDibayar >
                        Long.MAX_VALUE - nominal
                    ) {
                        pesan = "Jumlah pembayaran melebihi batas pencatatan."
                        return
                    }

                    val catatan = PembayaranInvoiceUi(
                        waktu = waktuPencatatanPembayaran(),
                        nominal = nominal,
                        metode = metode,
                        buktiTransfer = if (metode == "Transfer Bank") {
                            bukti
                        } else {
                            null
                        }
                    )

                    val invoiceBaru = invoice.copy(
                        jumlahDibayar = invoice.jumlahDibayar + nominal,
                        metodePembayaran = metode,
                        riwayatPembayaran =
                            invoice.riwayatPembayaran + catatan
                    )

                    onInvoiceDiperbarui(invoiceBaru)
                    halaman = "detail"
                }

                CatatPembayaranScreen(
                    invoice = invoice,
                    onKembali = { kembali() },
                    onSimpan = { nominal, metode ->
                        simpan(nominal, metode, null)
                    },
                    onSimpanDenganBukti = { nominal, metode, uri ->
                        simpan(nominal, metode, uri)
                    }
                )
            }

            // =========================================
            // RIWAYAT PEMBAYARAN
            // =========================================

            "riwayat" -> {

                val totalRinci = invoice.riwayatPembayaran.fold(
                    BigInteger.ZERO
                ) { total, bayar ->
                    total + bayar.nominal.toBigInteger()
                }

                val saldoAwal =
                    invoice.jumlahDibayar.toBigInteger() - totalRinci

                var dibayarBerjalan = saldoAwal.max(BigInteger.ZERO)

                val pembayaranTerurut = invoice.riwayatPembayaran
                    .mapIndexed { index, bayar ->

                        dibayarBerjalan += bayar.nominal.toBigInteger()

                        Triple(
                            index + 1,
                            bayar,
                            (invoice.total - dibayarBerjalan)
                                .max(BigInteger.ZERO)
                        )
                    }
                    .asReversed()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = warna.background,
                    contentColor = warna.onBackground
                ) {

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        item {
                            SirabasBackButton(
                                onClick = { kembali() },
                                label = "Kembali ke invoice"
                            )
                        }

                        item {
                            SirabasPageHeader(
                                section = "Invoice",
                                title = "Riwayat pembayaran",
                                description =
                                    "${invoice.nomor} · ${invoice.pelanggan}",
                                badge = "Pembayaran"
                            )
                        }

                        item {
                            AccessCard {

                                Text(
                                    text = "Sudah dibayar",
                                    color = warna.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )

                                Text(
                                    text = rupiah(invoice.jumlahDibayar),
                                    color = warna.primary,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )

                                HorizontalDivider(
                                    color = warna.outlineVariant
                                )

                                Text(
                                    text =
                                        "Sisa piutang ${rupiah(invoice.sisaPiutang)}",
                                    color = warna.onSurface,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        if (saldoAwal.signum() > 0) {

                            item {
                                Text(
                                    "Pembayaran sebelumnya ${rupiah(saldoAwal)} " +
                                            "· rincian belum tersedia",
                                    color = warna.onSurfaceVariant
                                )
                            }
                        }

                        if (
                            invoice.jumlahDibayar == 0L &&
                            invoice.riwayatPembayaran.isEmpty()
                        ) {

                            item {
                                AccessCard {
                                    Text(
                                        text =
                                            "Belum ada pembayaran untuk invoice ini.",
                                        color = warna.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        items(pembayaranTerurut) { rincian ->

                            val (
                                nomorCicilan,
                                bayar,
                                sisaSetelahBayar
                            ) = rincian

                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {

                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(5.dp)
                                ) {

                                    Text(
                                        text = "Pembayaran ke-$nomorCicilan",
                                        color = warna.onSurfaceVariant,
                                        style =
                                            MaterialTheme.typography.labelMedium
                                    )

                                    Text(
                                        text = rupiah(bayar.nominal),
                                        color = warna.primary,
                                        style =
                                            MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Text(
                                        text = bayar.metode,
                                        style =
                                            MaterialTheme.typography.bodyMedium
                                    )

                                    val waktuBayar =
                                        formatWaktuPembayaran(
                                            bayar.waktu,
                                            locale
                                        )

                                    Text(
                                        text = "${bayar.metode} · " +
                                                waktuBayar.ifBlank {
                                                    "Tanggal tidak tersedia"
                                                },
                                        color = warna.onSurfaceVariant,
                                        style =
                                            MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        text =
                                            "Sisa setelah pembayaran " +
                                                    rupiah(sisaSetelahBayar),
                                        color = warna.onSurfaceVariant,
                                        style =
                                            MaterialTheme.typography.bodySmall
                                    )

                                    if (
                                        bayar.buktiTransfer != null ||
                                        bayar.buktiTransferTersedia
                                    ) {

                                        TextButton(
                                            onClick = {
                                                lihatBuktiTransfer(bayar)
                                            }
                                        ) {
                                            Text("Lihat bukti transfer")
                                        }
                                    }

                                    if (
                                        bayar.buktiTransfer != null &&
                                        bayar.paymentId != null &&
                                        !bayar.buktiTransferTersedia
                                    ) {

                                        TextButton(
                                            onClick = {
                                                onUnggahBuktiTransfer(
                                                    invoice.nomor,
                                                    bayar.paymentId,
                                                    bayar.buktiTransfer
                                                )
                                            }
                                        ) {
                                            Text("Simpan bukti transfer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================
            // TAMPILAN DETAIL INVOICE
            // =========================================

            else -> {

                val simpanGambar = rememberSimpanGambarInvoice(
                    invoice = invoice,
                    namaPt = namaPt,
                    alamatPt = alamatPt,
                    teleponPt = teleponPt
                )

                val cetakInvoice = rememberCetakInvoice(
                    invoice = invoice,
                    namaPt = namaPt,
                    alamatPt = alamatPt,
                    teleponPt = teleponPt,
                    onGagal = { pesan = it }
                )

                val buktiStruk = invoice.riwayatPembayaran
                    .asReversed()
                    .firstOrNull { pembayaran ->

                        pembayaran.metode.contains(
                            "transfer",
                            ignoreCase = true
                        ) && (
                                pembayaran.buktiTransfer != null ||
                                        pembayaran.buktiTransferTersedia
                                )
                    }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = warna.background
                ) {

                    Column {

                        SirabasBackButton(
                            onClick = { kembali() },
                            label = "Kembali ke penjualan"
                        )

                        if (buktiStruk != null) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {

                                TextButton(
                                    onClick = {
                                        lihatBuktiTransfer(buktiStruk)
                                    }
                                ) {
                                    Text("Lihat bukti transfer")
                                }

                                if (
                                    buktiStruk.buktiTransfer != null &&
                                    buktiStruk.paymentId != null &&
                                    !buktiStruk.buktiTransferTersedia
                                ) {

                                    TextButton(
                                        onClick = {

                                            onUnggahBuktiTransfer(
                                                invoice.nomor,
                                                buktiStruk.paymentId,
                                                buktiStruk.buktiTransfer
                                            )
                                        }
                                    ) {
                                        Text("Simpan bukti transfer")
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {

                            DetailInvoiceScreen(
                                nomorInvoice = invoice.nomor,
                                tanggalPesanan = invoice.tanggal,
                                namaPt = namaPt,
                                alamatPt = alamatPt,
                                teleponPt = teleponPt,
                                namaPelanggan = invoice.pelanggan,
                                daftarItem = invoice.daftarItem,
                                jumlahDibayar = invoice.jumlahDibayar,
                                metodePembayaran = invoice.metodePembayaran,
                                riwayatPembayaran = invoice.riwayatPembayaran,
                                totalTersimpan = invoice.totalTersimpan,
                                memuatRincian = memuatRincian,

                                onUnduhGambar = {

                                    if (onUnduhGambar != null) {
                                        onUnduhGambar(invoice)
                                    } else {
                                        simpanGambar()
                                    }
                                },

                                onCetak = {

                                    if (onCetak != null) {
                                        onCetak(invoice)
                                    } else {
                                        cetakInvoice()
                                    }
                                }
                            )
                        }

                        Surface(
                            color = warna.surface,
                            shadowElevation = 3.dp
                        ) {

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 16.dp,
                                        vertical = 8.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {

                                if (!invoice.lunas) {

                                    Button(
                                        enabled = !memuatRincian,
                                        onClick = {
                                            halaman = "bayar"
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Catat pembayaran")
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        halaman = "riwayat"
                                    }
                                ) {
                                    Text("Riwayat pembayaran")
                                }
                            }
                        }

                        // DIALOG BUKTI TRANSFER

                        if (sedangMemuatBukti || buktiTampil != null) {

                            Dialog(
                                onDismissRequest = {
                                    if (!sedangMemuatBukti) {
                                        buktiTampil = null
                                    }
                                }
                            ) {

                                Surface(
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = warna.surface,
                                    contentColor = warna.onSurface
                                ) {

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement =
                                            Arrangement.spacedBy(12.dp)
                                    ) {

                                        Text(
                                            text = "Bukti transfer",
                                            style =
                                                MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        if (sedangMemuatBukti) {

                                            CircularProgressIndicator()

                                        } else {

                                            buktiTampil?.let { bitmap ->

                                                Image(
                                                    bitmap = bitmap.asImageBitmap(),
                                                    contentDescription =
                                                        "Foto bukti transfer",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(max = 520.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                            }
                                        }

                                        TextButton(
                                            onClick = {
                                                buktiTampil = null
                                            },
                                            modifier = Modifier.align(
                                                Alignment.End
                                            ),
                                            enabled = !sedangMemuatBukti
                                        ) {
                                            Text("Tutup")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return
    }

    // =================================================
    // FILTER INVOICE
    // =================================================

    val kataKunci = pencarian.trim()

    val invoiceTampil = daftarInvoice.filter { item ->

        val cocokPencarian =
            item.nomor.contains(kataKunci, ignoreCase = true) ||
                    item.pelanggan.contains(kataKunci, ignoreCase = true)

        val cocokStatus = when (filter) {
            "Lunas" -> item.lunas
            "Piutang" -> !item.lunas
            else -> true
        }

        cocokPencarian && cocokStatus
    }

    // =================================================
    // DAFTAR RIWAYAT PENJUALAN
    // =================================================

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = warna.background,
        contentColor = warna.onBackground
    ) {

        LazyColumn(
            // PENTING: listState harus dipasang di sini
            // agar panduan dapat menggulir ke fitur yang dituju.
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // =========================================
            // FITUR 1: HEADER PENJUALAN
            // =========================================

            item(key = "penjualan-header") {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("penjualan-header")
                ) {

                    SirabasPageHeader(
                        section = "Penjualan",
                        title = "Riwayat penjualan",
                        description =
                            "Cari invoice dan pantau status pembayaran.",
                        badge = "Invoice"
                    )
                }
            }

            // =========================================
            // FITUR 2: PENCARIAN INVOICE
            // =========================================

            item(key = "penjualan-pencarian") {

                OutlinedTextField(
                    value = pencarian,
                    onValueChange = {
                        pencarian = it
                    },
                    label = {
                        Text("Cari invoice atau pelanggan")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("penjualan-pencarian")
                )
            }

            // =========================================
            // FITUR 3: FILTER PEMBAYARAN
            // =========================================

            item(key = "penjualan-filter") {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .panduanTarget("penjualan-filter"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    listOf(
                        "Semua",
                        "Lunas",
                        "Piutang"
                    ).forEach { pilihan ->

                        FilterChip(
                            selected = filter == pilihan,
                            onClick = {
                                filter = pilihan
                            },
                            label = {
                                Text(pilihan)
                            }
                        )
                    }
                }
            }

            // =========================================
            // FITUR 4: DAFTAR INVOICE
            // =========================================

            item(key = "penjualan-daftar-invoice") {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTarget("penjualan-daftar-invoice"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {

                    Text(
                        text = "Daftar invoice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "${invoiceTampil.distinctBy { it.nomor }.size} invoice",
                        style = MaterialTheme.typography.bodySmall,
                        color = warna.onSurfaceVariant
                    )
                }
            }

            // =========================================
            // KONDISI JIKA INVOICE KOSONG
            // =========================================

            if (invoiceTampil.isEmpty()) {

                item(key = "invoice-kosong") {

                    AccessCard {

                        Text(
                            text = if (daftarInvoice.isEmpty()) {
                                "Belum ada invoice penjualan."
                            } else {
                                "Tidak ada invoice yang cocok."
                            },
                            color = warna.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // =========================================
            // KARTU INVOICE
            // =========================================

            items(
                items = invoiceTampil.distinctBy { it.nomor },
                key = { it.nomor }
            ) { item ->

                OutlinedCard(
                    onClick = {
                        nomorTerpilih = item.nomor
                        halaman = "detail"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        Text(
                            text = item.pelanggan,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "${item.nomor} · ${item.tanggal}",
                            color = warna.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = "Total ${rupiah(item.total)}",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Surface(
                            color = if (item.lunas) {
                                warna.secondaryContainer
                            } else {
                                warna.tertiaryContainer
                            },
                            contentColor = if (item.lunas) {
                                warna.onSecondaryContainer
                            } else {
                                warna.onTertiaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {

                            Text(
                                text = if (item.lunas) {
                                    "Lunas"
                                } else {
                                    "Piutang · tersisa ${rupiah(item.sisaPiutang)}"
                                },
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================================
// PREVIEW
// =====================================================

@Preview(
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun RiwayatPenjualanPreview() {

    val contohProduk = ProdukPenjualanUi(
        kode = "PREMIUM-5",
        nama = "Beras Premium",
        kemasan = "5 kg",
        satuanJual = "karung",
        stokTersedia = 10,
        hargaKatalog = 75_000L
    )

    var contohInvoice by remember {
        mutableStateOf(
            InvoicePenjualanUi(
                nomor = "INV/2026/002",
                tanggal = "18 November 2026",
                pelanggan = "MBG B",
                daftarItem = listOf(
                    ItemPesananUi(
                        produk = contohProduk,
                        jumlah = 1,
                        hargaSatuan = 75_000L
                    )
                ),
                jumlahDibayar = 50_000L,
                metodePembayaran = "Cash"
            )
        )
    }

    SIRABASTheme {

        RiwayatPenjualanScreen(
            daftarInvoice = listOf(contohInvoice),
            namaPt = "PT. Sri Tani Berkah",
            alamatPt = "",
            teleponPt = "",
            onInvoiceDiperbarui = {
                contohInvoice = it
            }
        )
    }
}
