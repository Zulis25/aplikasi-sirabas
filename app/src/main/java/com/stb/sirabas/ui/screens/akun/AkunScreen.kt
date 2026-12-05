package com.stb.sirabas.ui.screens.akun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "SIRABAS  /  AKUN",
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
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

        KartuAkun(judul = "Profil pengguna") {
            DetailAkun("Nomor WhatsApp", profil.nomorWhatsApp)

            OutlinedButton(
                onClick = onEditProfil,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Edit profil")
            }
        }

        KartuAkun(judul = "Identitas perusahaan") {
            DetailAkun("Nama perusahaan", profil.namaPerusahaan)
            DetailAkun("Alamat", profil.alamatPerusahaan)
            DetailAkun("Nomor telepon", profil.teleponPerusahaan)
        }

        KartuAkun(judul = "Pengaturan") {
            BarisPilihanAkun(
                judul = "Bahasa",
                nilai = bahasa,
                onClick = onPilihBahasa
            )

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mode gelap")
                Switch(
                    checked = modeGelap,
                    onCheckedChange = onUbahModeGelap
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            onClick = { onUbahUkuranTeks(pilihan) },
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

            HorizontalDivider()

            BarisPilihanAkun(
                judul = "Tentang aplikasi",
                nilai = "SIRABAS",
                onClick = onTentang
            )
        }

        OutlinedButton(
            onClick = onKeluar,
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
        ) {
            Text("Keluar dari akun", color = warna.error)
        }
    }
}

@Composable
private fun KartuAkun(
    judul: String,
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
            Text(
                text = judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            isi()
        }
    }
}

@Composable
private fun DetailAkun(label: String, nilai: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Text(text = nilai, style = MaterialTheme.typography.bodyMedium)
    }
}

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
            Text(judul, modifier = Modifier.weight(1f))
            Text(nilai, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("›")
        }
    }
}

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