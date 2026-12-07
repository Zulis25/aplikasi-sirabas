package com.stb.sirabas

import com.stb.sirabas.data.remote.ProductDto
import com.stb.sirabas.data.remote.InvoiceItemRequest
import com.stb.sirabas.data.remote.ProductionOrderDto
import com.stb.sirabas.ui.screens.ProdukPenjualanUi
import com.stb.sirabas.ui.screens.ItemPesananUi
import com.stb.sirabas.ui.screens.mapProductionOrder
import com.stb.sirabas.ui.resolveImageUrl
import org.junit.Test
import org.junit.Assert.*

class SirabasCatalogUnitTest {

    @Test
    fun testNullKemasanParsing() {
        val dto = ProductDto(
            kode = "SIDE-DEDAK-HALUS",
            nama = "Dedak halus",
            jenis_produk = "hasil_samping",
            kemasan = null,
            stok_tersedia = 5,
            stok_kg_belum_dikemas = 12.5,
            ukuran_kemasan_kg = 40.0,
            harga_katalog = 3000L
        )
        assertNull(dto.kemasan)
        val ui = ProdukPenjualanUi(
            kode = dto.kode,
            nama = dto.nama,
            kemasan = dto.kemasan,
            satuanJual = "karung",
            jenisProduk = dto.jenis_produk,
            stokTersedia = dto.stok_tersedia ?: 0,
            stokKg = dto.stok_kg_belum_dikemas ?: 0.0,
            hargaKatalog = dto.harga_katalog
        )
        assertTrue(ui.isHasilSamping)
        assertEquals("Per Kilogram", ui.labelKemasan)
        assertEquals(5, ui.stokTersedia)
    }

    @Test
    fun testInvoicePayloadNoJumlahKg() {
        val produk = ProdukPenjualanUi(
            kode = "SIDE-DEDAK-HALUS",
            nama = "Dedak halus",
            kemasan = "40 kg",
            satuanJual = "karung",
            jenisProduk = "hasil_samping",
            stokTersedia = 5,
            hargaKatalog = 3000L
        )
        val item = ItemPesananUi(
            produk = produk,
            jumlah = 2,
            hargaSatuan = 3000L
        )
        val requestItem = InvoiceItemRequest(
            kode_produk = item.produk.kode,
            jumlah = item.jumlah,
            jumlah_kg = null,
            harga = item.hargaSatuan
        )
        assertEquals("SIDE-DEDAK-HALUS", requestItem.kode_produk)
        assertEquals(2, requestItem.jumlah)
        assertNull(requestItem.jumlah_kg)
        assertEquals(3000L, requestItem.harga)
    }

    @Test
    fun packagedSideProductUsesAvailableBagCountForSales() {
        val product = ProdukPenjualanUi(
            kode = "SIDE-REJECT",
            nama = "Reject",
            kemasan = "50 kg",
            satuanJual = "karung",
            jenisProduk = "hasil_samping",
            stokTersedia = 2,
            stokKg = 100.0,
            hargaKatalog = 3000L
        )

        assertFalse(product.isHasilSampingPerKg)
        assertEquals(2, product.stokMaksimumJual)
        assertEquals("karung", product.satuanTransaksi)
    }

    @Test
    fun productionOrderKeepsOriginalRequestedCountAfterPartialScans() {
        val mapped = mapProductionOrder(
            ProductionOrderDto(
                nomor_invoice = "INV-TEST",
                jumlah_diminta = 5,
                jumlah_dipenuhi = 2,
                jumlah_sisa = 3
            ),
            namaProduk = "Beras Premium",
            kemasan = "25 kg"
        )

        assertEquals(5, mapped.jumlahKarung)
        assertEquals(2, mapped.jumlahDipenuhi)
    }

    @Test
    fun testImageResolver() {
        val baseUrl = "https://aryaganteng.sovereigns.my.id"
        val path = "/uploads/products/dedak.jpg"
        val resolved = resolveImageUrl(baseUrl, path)
        assertEquals("https://aryaganteng.sovereigns.my.id/uploads/products/dedak.jpg", resolved)

        val nullResolved = resolveImageUrl(baseUrl, null)
        assertNull(nullResolved)
    }
}
