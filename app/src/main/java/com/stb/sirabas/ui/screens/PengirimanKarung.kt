package com.stb.sirabas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun DialogPeriksaKarung(
    pesanan: NotifikasiPesananProduksiUi,
    karungPesanan: Map<String, KarungDipindaiUi>,
    sedangKonfirmasi: Boolean,
    konfirmasiTersedia: Boolean,
    onKembali: () -> Unit,
    onKonfirmasi: () -> Unit
) {
    val jumlahSisa = pesanan.daftarItem.sumOf {
        (it.jumlahPesanan - it.jumlahDikonfirmasi).coerceAtLeast(0)
    }
    val lengkap = jumlahSisa > 0 &&
            karungPesanan.size == jumlahSisa &&
            pesanan.daftarItem.all { item ->
                karungPesanan.values.count {
                    it.namaProduk == item.namaProduk && it.kemasan == item.kemasan
                } == (item.jumlahPesanan - item.jumlahDikonfirmasi).coerceAtLeast(0)
            }

    AlertDialog(
        onDismissRequest = { if (!sedangKonfirmasi) onKembali() },
        title = { Text("Periksa pengiriman") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(pesanan.pelanggan, fontWeight = FontWeight.Bold)
                        Text(pesanan.nomorPesanan)
                        HorizontalDivider()
                    }
                }

                items(pesanan.daftarItem) { item ->
                    Text(
                        "${item.namaProduk} · ${item.kemasan} " +
                                "× ${item.jumlahPesanan} karung"
                    )
                }

                item {
                    HorizontalDivider()
                    Text("Kode karung yang akan keluar", fontWeight = FontWeight.SemiBold)
                }

                items(karungPesanan.keys.sorted()) { kode ->
                    Text(kode)
                }

                item {
                    Text(
                        if (lengkap) "Konfirmasi setelah seluruh karung dimuat."
                        else "Jumlah atau jenis karung belum sesuai dengan pesanan."
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onKonfirmasi,
                enabled = lengkap && konfirmasiTersedia && !sedangKonfirmasi
            ) {
                Text(if (sedangKonfirmasi) "Menyimpan..." else "Konfirmasi barang keluar")
            }
        },
        dismissButton = {
            TextButton(onClick = onKembali, enabled = !sedangKonfirmasi) {
                Text("Kembali")
            }
        }
    )
}