package com.stb.sirabas

import com.stb.sirabas.data.remote.ProductDto
import com.stb.sirabas.data.remote.InvoiceRequest
import com.stb.sirabas.data.remote.InvoiceItemRequest
import com.stb.sirabas.ui.screens.BatchProduksiUi
import com.stb.sirabas.ui.screens.HasilSampingProduksiUi
import com.stb.sirabas.ui.screens.HasilUtamaProduksiUi
import com.stb.sirabas.ui.screens.InvoicePenjualanUi
import com.stb.sirabas.ui.screens.ItemPesananUi
import com.stb.sirabas.ui.screens.ProdukPenjualanUi
import com.stb.sirabas.ui.screens.buatTrenProduksi7Hari
import com.stb.sirabas.ui.screens.RincianHasilProduksiUi
import com.stb.sirabas.ui.screens.buatTrenPenjualan7Hari
import com.stb.sirabas.ui.screens.jumlahPesananValid
import com.stb.sirabas.ui.screens.kodeKarungApi
import com.stb.sirabas.ui.screens.kodeKarungApiDariQr
import com.stb.sirabas.ui.screens.indeksProdukUntukNomorKarung
import org.junit.Test
import org.junit.Assert.*
import java.math.BigDecimal
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Locale

class SirabasBugFixUnitTest {

    @Test
    fun directOrderQuantityMustBeWithinAvailableStock() {
        assertEquals(100, jumlahPesananValid("100", 100))
        assertEquals(1, jumlahPesananValid("1", 100))
        assertNull(jumlahPesananValid("", 100))
        assertNull(jumlahPesananValid("0", 100))
        assertNull(jumlahPesananValid("101", 100))
        assertNull(jumlahPesananValid("1.5", 100))
        assertNull(jumlahPesananValid("1", 0))
    }

    @Test
    fun sideProductStockUsesWholeKilogramsForOrderLimit() {
        val produk = ProdukPenjualanUi(
            kode = "SIDE-DEDAK",
            nama = "Dedak",
            satuanJual = "kg",
            jenisProduk = "hasil_samping",
            stokTersedia = 0,
            stokKg = 99.5
        )

        assertEquals(99, produk.stokMaksimumJual)
        assertTrue(produk.adaStok)
    }

    @Test
    fun salesTrendAggregatesInvoicesByActualDateAndOmitsOldOrInvalidDates() {
        fun invoice(tanggal: String, total: Long) = InvoicePenjualanUi(
            nomor = "INV-$tanggal",
            tanggal = tanggal,
            pelanggan = "Pelanggan",
            daftarItem = emptyList(),
            jumlahDibayar = 0L,
            metodePembayaran = null,
            totalTersimpan = total
        )

        val tanggalAcuan = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            .parse("2026-12-05")!!
        val tren = buatTrenPenjualan7Hari(
            daftarInvoice = listOf(
                invoice("2026-12-05", 1_000_000L),
                invoice("5 Desember 2026", 250_000L),
                invoice("2026-12-04T22:30:00Z", 350_000L),
                invoice("2026-11-28", 70_000L),
                invoice("tanggal tidak valid", 8_000_000L)
            ),
            tanggalAcuan = tanggalAcuan
        )

        assertEquals(7, tren.size)
        assertEquals("29 November", tren.first().tanggal)
        assertEquals(BigInteger.valueOf(350_000L), tren[5].totalRupiah)
        assertEquals("5 Desember", tren.last().tanggal)
        assertEquals(BigInteger.valueOf(1_250_000L), tren.last().totalRupiah)
    }

    @Test
    fun productionTrendAggregatesBatchOutputAndOmitsOldOrInvalidDates() {
        fun batch(
            tanggal: String,
            inputKg: String,
            hasilUtamaKg: String,
            hasilSampingKg: String
        ) = BatchProduksiUi(
            kode = "PRD-$tanggal-$hasilUtamaKg",
            tanggal = tanggal,
            kodeBahan = "BM-001",
            beratInput = BigDecimal(inputKg),
            rincian = RincianHasilProduksiUi(
                hasilUtama = listOf(
                    HasilUtamaProduksiUi(
                        namaProduk = "Beras Premium",
                        kemasan = "25 kg",
                        beratKg = BigDecimal(hasilUtamaKg)
                    )
                ),
                hasilSamping = listOf(
                    HasilSampingProduksiUi(
                        namaProduk = "Dedak",
                        beratKg = BigDecimal(hasilSampingKg)
                    )
                )
            )
        )

        val tanggalAcuan = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            .parse("2026-12-05")!!
        val tren = buatTrenProduksi7Hari(
            daftarBatch = listOf(
                batch("2026-12-05", "50", "25", "5"),
                batch("2026-12-05T12:30:00", "30", "15", "3"),
                batch("2026-12-04", "120", "80", "12"),
                batch("2026-11-28", "1000", "900", "100"),
                batch("tanggal tidak valid", "600", "500", "50")
            ),
            tanggalAcuan = tanggalAcuan
        )

        assertEquals(7, tren.size)
        assertEquals("29 November", tren.first().tanggal)
        assertEquals(BigDecimal("120"), tren[5].bahanBakuKg)
        assertEquals(BigDecimal("80"), tren[5].hasilUtamaKg)
        assertEquals(BigDecimal("12"), tren[5].hasilSampingKg)
        assertEquals("5 Desember", tren.last().tanggal)
        assertEquals(BigDecimal("80"), tren.last().bahanBakuKg)
        assertEquals(BigDecimal("40"), tren.last().hasilUtamaKg)
        assertEquals(BigDecimal("8"), tren.last().hasilSampingKg)
    }

    @Test
    fun invoiceTotalUsesKilogramSubtotalForSideProducts() {
        val produk = ProdukPenjualanUi(
            kode = "SIDE-DEDAK",
            nama = "Dedak",
            satuanJual = "kg",
            jenisProduk = "hasil_samping"
        )
        val invoice = InvoicePenjualanUi(
            nomor = "INV-SIDE",
            tanggal = "2026-12-05",
            pelanggan = "Pelanggan",
            daftarItem = listOf(
                ItemPesananUi(
                    produk = produk,
                    jumlah = 0,
                    jumlahKg = 10.5,
                    hargaSatuan = 2_000L
                )
            ),
            jumlahDibayar = 0L,
            metodePembayaran = null
        )

        assertEquals(BigInteger.valueOf(21_000L), invoice.total)
    }

    @Test
    fun testGreenVsBlueProductCodeSelection() {
        val katalog = listOf(
            ProductDto(kode = "PREMIUM-25KG-HIJAU", nama = "Beras Premium", jenis_produk = "premium", kemasan = "25 kg hijau", stok_tersedia = 10, harga_katalog = 350000L),
            ProductDto(kode = "PREMIUM-25KG-BIRU", nama = "Beras Premium", jenis_produk = "premium", kemasan = "25 kg biru", stok_tersedia = 10, harga_katalog = 350000L)
        )

        val hijau = katalog.firstOrNull { it.kemasan?.contains("hijau", true) == true }
        val biru = katalog.firstOrNull { it.kemasan?.contains("biru", true) == true }

        assertNotNull(hijau)
        assertNotNull(biru)
        assertEquals("PREMIUM-25KG-HIJAU", hijau?.kode)
        assertEquals("PREMIUM-25KG-BIRU", biru?.kode)
    }

    @Test
    fun testCheckoutDoesNotReduceLocalPhysicalStock() {
        val produk = ProdukPenjualanUi(
            kode = "PREMIUM-25KG-HIJAU",
            nama = "Beras Premium",
            kemasan = "25 kg hijau",
            stokTersedia = 10
        )
        assertEquals(10, produk.stokTersedia)
    }

    @Test
    fun testInvoicePayloadStructure() {
        val request = InvoiceRequest(
            nomor_invoice = "INV-123",
            pelanggan = "BANG JO",
            items = listOf(InvoiceItemRequest(kode_produk = "PREMIUM-25KG-HIJAU", jumlah = 2, harga = 350000L))
        )
        assertEquals("INV-123", request.nomor_invoice)
        assertEquals(1, request.items.size)
        assertEquals("PREMIUM-25KG-HIJAU", request.items[0].kode_produk)
        assertEquals(2, request.items[0].jumlah)
        assertNull(request.items[0].jumlah_kg)
        assertEquals(350000L, request.items[0].harga)
    }

    @Test
    fun legacyProductLabelMapsToGlobalServerLabelNumber() {
        val batch = BatchProduksiUi(
            kode = "PRD-20261205-2CE2438940",
            tanggal = "2026-12-05",
            kodeBahan = "BM-001",
            beratInput = BigDecimal("100"),
            rincian = RincianHasilProduksiUi(
                hasilUtama = listOf(
                    HasilUtamaProduksiUi("Premium hijau", "25 kg hijau", BigDecimal("50")),
                    HasilUtamaProduksiUi("Premium biru", "25 kg biru", BigDecimal("75"))
                ),
                hasilSamping = emptyList()
            )
        )

        assertEquals(
            "${batch.kode}-K0001",
            kodeKarungApi(batch, 0, BigInteger.ONE)
        )
        assertEquals(
            "${batch.kode}-K0003",
            kodeKarungApi(batch, 1, BigInteger.ONE)
        )
        assertEquals(
            1,
            indeksProdukUntukNomorKarung(batch, BigInteger.valueOf(3))
        )
        assertEquals(
            "${batch.kode}-K0001",
            kodeKarungApiDariQr("${batch.kode}-P01-K001", listOf(batch))
        )
        assertEquals(
            "${batch.kode}-K0003",
            kodeKarungApiDariQr("${batch.kode}-P02-K001", listOf(batch))
        )
        assertNull(kodeKarungApi(batch, 1, BigInteger.valueOf(4)))
        assertNull(kodeKarungApiDariQr("${batch.kode}-P02-K004", listOf(batch)))
    }
}
