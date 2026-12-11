
package com.stb.sirabas.ui.screens.akun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.ui.screens.panduanTargetScroll
import com.stb.sirabas.ui.screens.pembatasHeader
import com.stb.sirabas.ui.theme.SIRABASTheme
import com.stb.sirabas.ui.theme.UkuranTeks

data class ProfilAkunUi(
    val namaLengkap: String,
    val username: String,
    val nomorWhatsApp: String,
    val role: String,
    val namaPerusahaan: String,
    val alamatPerusahaan: String,
    val teleponPerusahaan: String
)

@Composable
fun AkunScreen(
    profil: ProfilAkunUi,
    bahasa: String,
    modeGelap: Boolean,
    ukuranTeks: UkuranTeks,
    onEditProfil: () -> Unit,
    onPilihBahasa: () -> Unit,
    onUbahModeGelap: (Boolean) -> Unit,
    onUbahUkuranTeks: (UkuranTeks) -> Unit,
    onTentang: () -> Unit,
    onKeluar: () -> Unit
) {

    val warna = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(warna.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // =============================================
        // 1. HEADER AKUN
        // =============================================

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .panduanTargetScroll("akun-header").pembatasHeader()
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {

                Text(
                    text = "SIRABAS / AKUN",
                    color = warna.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Profil & pengaturan",
                    color = warna.onBackground,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Kelola informasi akun dan preferensi tampilan.",
                    color = warna.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // =============================================
        // 2. PROFIL PENGGUNA
        // =============================================

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .panduanTargetScroll("akun-profil"),
            color = warna.primaryContainer,
            contentColor = warna.onPrimaryContainer,
            shape = RoundedCornerShape(18.dp)
        ) {

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {

                Text(
                    text = profil.role,
                    color = warna.onPrimaryContainer.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = profil.namaLengkap,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "@${profil.username}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // =============================================
        // 3. DATA PENGGUNA
        // =============================================

        KartuAkun(
            judul = "Profil pengguna",
            targetJudul = "akun-data-pengguna"
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-nomor-whatsapp")
            ) {

                DetailAkun(
                    label = "Nomor WhatsApp",
                    nilai = profil.nomorWhatsApp.ifBlank {
                        "Belum diisi"
                    }
                )
            }

            // 4. EDIT PROFIL

            OutlinedButton(
                onClick = onEditProfil,
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-edit-profil"),
                shape = RoundedCornerShape(12.dp)
            ) {

                Text("Edit profil")
            }
        }

        // =============================================
        // 5. IDENTITAS PERUSAHAAN
        // =============================================

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .panduanTargetScroll("akun-perusahaan")
        ) {

            KartuAkun(
                judul = "Identitas perusahaan"
            ) {

                DetailAkun(
                    label = "Nama perusahaan",
                    nilai = profil.namaPerusahaan.ifBlank {
                        "Belum diisi"
                    }
                )

                DetailAkun(
                    label = "Alamat",
                    nilai = profil.alamatPerusahaan.ifBlank {
                        "Belum diisi"
                    }
                )

                DetailAkun(
                    label = "Nomor telepon",
                    nilai = profil.teleponPerusahaan.ifBlank {
                        "Belum diisi"
                    }
                )
            }
        }

        // =============================================
        // 6. PENGATURAN
        // =============================================

        KartuAkun(
            judul = "Pengaturan",
            targetJudul = "akun-pengaturan"
        ) {

            // 7. BAHASA

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-bahasa")
            ) {

                BarisPilihanAkun(
                    judul = "Bahasa",
                    nilai = bahasa,
                    onClick = onPilihBahasa
                )
            }

            HorizontalDivider(
                color = warna.outlineVariant
            )

            // 8. MODE GELAP

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-mode-gelap")
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {

                        Text("Mode gelap")

                        Text(
                            text = "Ubah tampilan aplikasi menjadi gelap atau terang.",
                            color = warna.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Switch(
                        checked = modeGelap,
                        onCheckedChange = onUbahModeGelap
                    )
                }
            }

            HorizontalDivider(
                color = warna.outlineVariant
            )

            // 9. UKURAN TEKS

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-ukuran-teks")
            ) {

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    Text(
                        text = "Ukuran teks",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Sesuaikan agar lebih nyaman dibaca.",
                        color = warna.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {

                        UkuranTeks.values().forEach { pilihan ->

                            FilterChip(
                                selected = ukuranTeks == pilihan,
                                onClick = {
                                    onUbahUkuranTeks(pilihan)
                                },
                                modifier = Modifier.weight(1f),
                                label = {
                                    Text(
                                        text = pilihan.label,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = warna.outlineVariant
            )

            // 10. TENTANG APLIKASI

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .panduanTargetScroll("akun-tentang")
            ) {

                BarisPilihanAkun(
                    judul = "Tentang aplikasi",
                    nilai = "SIRABAS",
                    onClick = onTentang
                )
            }
        }

        // =============================================
        // 11. LOGOUT
        // =============================================

        OutlinedButton(
            onClick = onKeluar,
            modifier = Modifier
                .fillMaxWidth()
                .panduanTargetScroll("akun-logout"),
            shape = RoundedCornerShape(12.dp)
        ) {

            Text(
                text = "Keluar dari akun",
                color = warna.error
            )
        }
    }
}

// =====================================================
// KARTU AKUN
// =====================================================

@Composable
private fun KartuAkun(
    judul: String,
    targetJudul: String? = null,
    isi: @Composable ColumnScope.() -> Unit
) {

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            if (targetJudul != null) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .panduanTargetScroll(targetJudul)
                ) {

                    Text(
                        text = judul,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

            } else {

                Text(
                    text = judul,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            isi()
        }
    }
}

// =====================================================
// DETAIL AKUN
// =====================================================

@Composable
private fun DetailAkun(
    label: String,
    nilai: String
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {

        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )

        Text(
            text = nilai,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// =====================================================
// BARIS PILIHAN
// =====================================================

@Composable
private fun BarisPilihanAkun(
    judul: String,
    nilai: String,
    onClick: () -> Unit
) {

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = judul,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = nilai,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("›")
        }
    }
}

// =====================================================
// PREVIEW
// =====================================================

@Preview(
    name = "Akun · Petugas Produksi",
    showBackground = true,
    widthDp = 390,
    heightDp = 960
)
@Composable
private fun AkunProduksiPreview() {

    SIRABASTheme {

        AkunScreen(
            profil = ProfilAkunUi(
                namaLengkap = "Dedi",
                username = "Dedi",
                nomorWhatsApp = "08xx xxxx 1024",
                role = "Petugas Produksi",
                namaPerusahaan = "PT. Sri Tani Berkah",
                alamatPerusahaan = "Belum diisi",
                teleponPerusahaan = "Belum diisi"
            ),
            bahasa = "Bahasa Indonesia",
            modeGelap = false,
            ukuranTeks = UkuranTeks.STANDAR,
            onEditProfil = {},
            onPilihBahasa = {},
            onUbahModeGelap = {},
            onUbahUkuranTeks = {},
            onTentang = {},
            onKeluar = {}
        )
    }
}
