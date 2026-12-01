package com.stb.sirabas.ui.screens

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.stb.sirabas.R
import com.stb.sirabas.ui.theme.SIRABASTheme
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

data class ProdukPenjualanUi(
    val kode: String,
    val nama: String,
    val kemasan: String? = null,
    val satuanJual: String = "kemasan",
    val jenisProduk: String? = null,
    val stokTersedia: Int = 0,
    val stokKg: Double = 0.0,
    val hargaKatalog: Long = 0L,
    @DrawableRes val fotoRes: Int? = null,
    val fotoUrl: String? = null
) {
    val isHasilSamping: Boolean
        get() = jenisProduk.equals("hasil_samping", ignoreCase = true) ||
                satuanJual.equals("kg", ignoreCase = true) ||
                kode.startsWith("SIDE-", ignoreCase = true)

    val labelKemasan: String
        get() = when {
            !kemasan.isNullOrBlank() && kemasan != "—" -> kemasan!!
            isHasilSamping -> "Per Kilogram"
            else -> "Kemasan"
        }

    val stokKgValid: Double
        get() = stokKg.coerceAtLeast(0.0)

    val stokKemasanValid: Int
        get() = stokTersedia.coerceAtLeast(0)

    val adaStok: Boolean
        get() = if (isHasilSamping) stokKgValid > 0.0 else stokKemasanValid > 0
}

@Composable
fun KartuProdukPenjualan(
    produk: ProdukPenjualanUi,
    onTambah: (
        produk: ProdukPenjualanUi,
        jumlahInt: Int?,
        jumlahKg: Double?,
        hargaSatuan: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val warna = MaterialTheme.colorScheme
    val formatAngka = remember {
        NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
    }

    var hargaTeks by rememberSaveable(produk.kode, produk.hargaKatalog) {
        mutableStateOf(produk.hargaKatalog.toString())
    }

    var jumlahPilihan by rememberSaveable(produk.kode) {
        mutableStateOf(1)
    }

    var jumlahKgTeks by rememberSaveable(produk.kode) {
        mutableStateOf("1")
    }

    val harga = hargaTeks.toLongOrNull()
    val hargaValid = harga != null && harga > 0L

    val kgAngka = jumlahKgTeks.trim().replace(',', '.').toDoubleOrNull()
    val kgValid = kgAngka != null && kgAngka > 0.0 && kgAngka <= produk.stokKgValid

    val stokKemasan = produk.stokKemasanValid
    val jumlahKemasan = if (stokKemasan == 0) 0 else jumlahPilihan.coerceIn(1, stokKemasan)
    val kemasanValid = stokKemasan > 0 && jumlahKemasan in 1..stokKemasan

    val bisaDitambah = if (produk.isHasilSamping) {
        hargaValid && produk.adaStok && kgValid
    } else {
        hargaValid && produk.adaStok && kemasanValid
    }

    val subtotal = if (bisaDitambah && harga != null) {
        if (produk.isHasilSamping && kgAngka != null) {
            BigDecimal.valueOf(harga) * BigDecimal.valueOf(kgAngka)
        } else {
            BigDecimal.valueOf(harga) * BigDecimal.valueOf(jumlahKemasan.toLong())
        }
    } else {
        null
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = warna.surface,
            contentColor = warna.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(warna.secondaryContainer)
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val url = produk.fotoUrl
                    val resId = produk.fotoRes

                    when {
                        !url.isNullOrBlank() -> {
                            val context = androidx.compose.ui.platform.LocalContext.current
                            val request = remember(url) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(url)
                                    .crossfade(true)
                                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                    .build()
                            }
                            AsyncImage(
                                model = request,
                                contentDescription = "${produk.nama}, ${produk.kemasan}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = if (resId != null) painterResource(id = resId) else null
                            )
                        }
                        resId != null -> {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = "${produk.nama}, ${produk.kemasan}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Text(
                                text = "Foto produk",
                                color = warna.onSecondaryContainer,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = produk.nama,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = produk.labelKemasan,
                        color = warna.onSurfaceVariant
                    )

                    Text(
                        text = if (produk.isHasilSamping) {
                            if (produk.stokKgValid > 0.0) {
                                "Tersedia ${produk.stokKgValid} kg"
                            } else {
                                "Stok habis (0 kg)"
                            }
                        } else {
                            if (produk.stokKemasanValid > 0) {
                                "Tersedia ${formatAngka.format(produk.stokKemasanValid)} ${produk.satuanJual}"
                            } else {
                                "Stok habis (0 ${produk.satuanJual})"
                            }
                        },
                        color = if (produk.adaStok) warna.primary else warna.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(color = warna.outlineVariant)

            Text(
                text = "Harga katalog: Rp${formatAngka.format(produk.hargaKatalog)}" +
                        " / ${produk.satuanJual}",
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = hargaTeks,
                onValueChange = { teks ->
                    if (teks.all { it in '0'..'9' }) {
                        hargaTeks = teks
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Harga pesanan per ${produk.satuanJual}") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                singleLine = true,
                enabled = produk.adaStok,
                isError = produk.adaStok && !hargaValid,
                shape = RoundedCornerShape(12.dp)
            )

            if (produk.isHasilSamping) {
                OutlinedTextField(
                    value = jumlahKgTeks,
                    onValueChange = { jumlahKgTeks = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah pesanan (kg)") },
                    supportingText = {
                        if (produk.stokKgValid > 0.0) {
                            Text("Maksimal ${produk.stokKgValid} kg sesuai stok tersedia.")
                        } else {
                            Text("Stok habis.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true,
                    enabled = produk.adaStok,
                    isError = produk.adaStok && !kgValid,
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Jumlah", fontWeight = FontWeight.SemiBold)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { jumlahPilihan = (jumlahKemasan - 1).coerceAtLeast(1) },
                            enabled = jumlahKemasan > 1,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.semantics {
                                contentDescription = "Kurangi jumlah pesanan"
                            }
                        ) {
                            Text("−")
                        }

                        Text("$jumlahKemasan ${produk.satuanJual}")

                        OutlinedButton(
                            onClick = { jumlahPilihan = (jumlahKemasan + 1).coerceAtMost(produk.stokKemasanValid) },
                            enabled = jumlahKemasan < produk.stokKemasanValid,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.semantics {
                                contentDescription = "Tambah jumlah pesanan"
                            }
                        ) {
                            Text("+")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Subtotal",
                        color = warna.onSurfaceVariant,
                        fontSize = 12.sp
                    )

                    Text(
                        text = subtotal?.let { "Rp${formatAngka.format(it)}" } ?: "—",
                        color = warna.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        if (bisaDitambah && harga != null) {
                            if (produk.isHasilSamping && kgAngka != null) {
                                onTambah(produk, null, kgAngka, harga)
                            } else {
                                onTambah(produk, jumlahKemasan, null, harga)
                            }
                        }
                    },
                    enabled = bisaDitambah,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tambah")
                }
            }
        }
    }
}

@Preview(
    name = "Kartu produk · Terang",
    showBackground = true,
    widthDp = 390,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Preview(
    name = "Kartu produk · Gelap",
    showBackground = true,
    widthDp = 390,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun KartuProdukPenjualanPreview() {
    SIRABASTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            KartuProdukPenjualan(
                produk = ProdukPenjualanUi(
                    kode = "PREMIUM-25-HIJAU",
                    nama = "Beras Premium",
                    kemasan = "25 kg hijau",
                    satuanJual = "karung",
                    stokTersedia = 12,
                    hargaKatalog = 350_000L,
                    fotoRes = R.drawable.premium_25kg_hijau
                ),
                onTambah = { _, _, _, _ -> }
            )
        }
    }
}