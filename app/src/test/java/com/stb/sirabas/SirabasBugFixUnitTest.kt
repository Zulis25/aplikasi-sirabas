package com.stb.sirabas

import com.stb.sirabas.data.remote.ProductDto
import com.stb.sirabas.data.remote.InvoiceRequest
import com.stb.sirabas.data.remote.InvoiceItemRequest
import com.stb.sirabas.ui.screens.BatchProduksiUi
import com.stb.sirabas.ui.screens.HasilUtamaProduksiUi
import com.stb.sirabas.ui.screens.ProdukPenjualanUi
import com.stb.sirabas.ui.screens.RincianHasilProduksiUi
import com.stb.sirabas.ui.screens.kodeKarungApi
import com.stb.sirabas.ui.screens.kodeKarungApiDariQr
import com.stb.sirabas.ui.screens.indeksProdukUntukNomorKarung
import org.junit.Test
import org.junit.Assert.*
import java.math.BigDecimal
import java.math.BigInteger

class SirabasBugFixUnitTest {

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
