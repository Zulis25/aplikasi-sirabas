package com.stb.sirabas.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.ui.theme.SIRABASTheme
import kotlin.math.roundToInt

@Composable
fun PersiapanPengirimanScreen(
    pesanan: ProductionOrderUi,
    kodeKarungTerpindai: List<String>,
    onKembali: () -> Unit,
    onPindaiKarung: () -> Unit
) {
    // Setiap kode mewakili satu karung fisik.
    val daftarKode = kodeKarungTerpindai.distinct()
    val sudahDipindai = daftarKode.size
    val jumlahKarung = pesanan.jumlahKarung.coerceAtLeast(0)
    val jumlahTerverifikasi = sudahDipindai.coerceAtMost(jumlahKarung)
    val sisa = jumlahKarung - jumlahTerverifikasi
    val progres = if (jumlahKarung == 0) {
        0f
    } else {
        jumlahTerverifikasi.toFloat() / jumlahKarung
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccessColors.Background)
    ) {
        SirabasBackButton(
            onClick = onKembali,
            label = "Kembali ke Beranda",
            modifier = Modifier.padding(start = 8.dp)
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Persiapan pengiriman",
                    color = AccessColors.Ink,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Verifikasi setiap karung sebelum pesanan dikirim.",
                    color = AccessColors.Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            AccessCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PELANGGAN",
                            color = AccessColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = pesanan.namaPelanggan,
                            color = AccessColors.Ink,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$jumlahKarung karung",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = pesanan.namaProduk,
                    color = AccessColors.Ink,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pesanan.nomorPesanan} · ${pesanan.kemasan}",
                    color = AccessColors.Muted
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Progres pemindaian",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$jumlahTerverifikasi / $jumlahKarung",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                jumlahKarung == 0 -> "Pesanan ini tidak memiliki karung."
                                sisa > 0 -> "$sisa karung masih perlu dipindai"
                                else -> "Semua karung sudah terverifikasi"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    LingkaranProgres(progres)
                }
            }

            Button(
                onClick = onPindaiKarung,
                enabled = sisa > 0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccessColors.Green,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = when {
                        jumlahKarung == 0 -> "Tidak ada karung"
                        sisa > 0 -> "Pindai label karung"
                        else -> "Pemindaian selesai"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Riwayat pemindaian",
                    modifier = Modifier.weight(1f),
                    color = AccessColors.Ink,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$sudahDipindai dipindai",
                    color = AccessColors.Muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            AccessCard {
                if (daftarKode.isEmpty()) {
                    Text(
                        text = "Belum ada karung yang dipindai untuk pesanan ini.",
                        color = AccessColors.Muted
                    )
                } else {
                    daftarKode.takeLast(3).asReversed().forEachIndexed { index, kode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${sudahDipindai - index}",
                                    modifier = Modifier.padding(
                                        horizontal = 9.dp,
                                        vertical = 6.dp
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = kode,
                                    color = AccessColors.Ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (index == 0) "Terakhir dipindai" else "Sebelumnya",
                                    color = AccessColors.Muted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LingkaranProgres(progres: Float) {
    val warna = MaterialTheme.colorScheme
    val persen = (progres * 100).roundToInt()

    Box(
        modifier = Modifier
            .size(82.dp)
            .semantics {
                contentDescription = "Progres pemindaian $persen persen"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tebal = 7.dp.toPx()
            val inset = tebal / 2f
            val ukuranArc = Size(size.width - tebal, size.height - tebal)
            drawArc(
                color = warna.onPrimaryContainer.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = ukuranArc,
                style = Stroke(width = tebal, cap = StrokeCap.Round)
            )
            if (progres > 0f) {
                drawArc(
                    color = warna.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * progres,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = ukuranArc,
                    style = Stroke(width = tebal, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$persen%",
            color = warna.onPrimaryContainer,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(
    name = "Produksi · Persiapan pengiriman",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PersiapanPengirimanPreview() {
    SIRABASTheme {
        PersiapanPengirimanScreen(
            pesanan = ProductionOrderUi(
                nomorPesanan = "PS-001",
                namaPelanggan = "MBG A",
                namaProduk = "Premium hijau",
                beratPerKarungKg = 25,
                jumlahKarung = 50
            ),
            kodeKarungTerpindai = listOf(
                "PR002-K001",
                "PR002-K002",
                "PR002-K003"
            ),
            onKembali = {},
            onPindaiKarung = {}
        )
    }
}