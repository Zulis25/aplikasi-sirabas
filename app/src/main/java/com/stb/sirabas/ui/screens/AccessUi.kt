package com.stb.sirabas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R

// Warna dibaca dari tema yang sedang aktif.
internal object AccessColors {

    val Background: Color
        @Composable
        get() = MaterialTheme.colorScheme.background

    val Green: Color
        @Composable
        get() = MaterialTheme.colorScheme.primary

    val Ink: Color
        @Composable
        get() = MaterialTheme.colorScheme.onSurface

    val Muted: Color
        @Composable
        get() = MaterialTheme.colorScheme.onSurfaceVariant

    val Border: Color
        @Composable
        get() = MaterialTheme.colorScheme.outlineVariant

    val SoftGreen: Color
        @Composable
        get() = MaterialTheme.colorScheme.secondaryContainer

    val SoftGold: Color
        @Composable
        get() = MaterialTheme.colorScheme.tertiaryContainer

    val GoldInk: Color
        @Composable
        get() = MaterialTheme.colorScheme.onTertiaryContainer
}

@Composable
internal fun SirabasBackButton(
    onClick: () -> Unit,
    label: String = "Kembali",
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 44.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.sirabas_arrow_left),
            contentDescription = null,
            tint = if (enabled) {
                AccessColors.Green
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (enabled) {
                AccessColors.Green
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun SirabasPageHeader(
    section: String,
    title: String,
    description: String,
    badge: String? = null
) {
    val warna = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "SIRABAS  /  ${section.uppercase()}",
                color = warna.primary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Text(
                text = title,
                color = warna.onBackground,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = warna.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (!badge.isNullOrBlank()) {
            Surface(
                color = warna.secondaryContainer,
                contentColor = warna.onSecondaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = badge.uppercase(),
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 7.dp
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun AccessPage(
    title: String,
    onBack: () -> Unit,
    headerTetap: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AccessColors.Background,
        contentColor = AccessColors.Ink
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val ukuranHalaman = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()

            Column(
                modifier = if (headerTetap) {
                    ukuranHalaman.fillMaxSize()
                } else {
                    ukuranHalaman.verticalScroll(scrollState)
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SirabasBackButton(onClick = onBack)

                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            color = AccessColors.Ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(color = AccessColors.Border)
                }

                val areaIsi = if (headerTetap) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                } else {
                    Modifier.fillMaxWidth()
                }

                Column(
                    modifier = areaIsi.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.logo_stb),
                            contentDescription = "Logo PT Sri Tani Berkah",
                            modifier = Modifier.size(40.dp)
                        )

                        Text(
                            text = "SIRABAS",
                            fontSize = 20.sp,
                            color = AccessColors.Ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    content()
                }
            }
        }
    }
}
@Composable
internal fun AccessNotice(
    title: String,
    message: String,
    gold: Boolean = false
) {
    val latar = if (gold) {
        AccessColors.SoftGold
    } else {
        AccessColors.SoftGreen
    }

    val warnaTeks = if (gold) {
        AccessColors.GoldInk
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = latar,
        contentColor = warnaTeks
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = message,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
internal fun AccessCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = AccessColors.Border
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun DialogPesanSirabas(
    judul: String,
    pesan: String,
    berhasil: Boolean = false,
    labelTombol: String = "Mengerti",
    onTutup: () -> Unit
) {
    val warna = MaterialTheme.colorScheme
    val warnaLatarIkon = if (berhasil) {
        warna.secondaryContainer
    } else {
        warna.primaryContainer
    }
    val warnaIkon = if (berhasil) {
        warna.onSecondaryContainer
    } else {
        warna.onPrimaryContainer
    }

    AlertDialog(
        onDismissRequest = onTutup,
        icon = {
            Surface(
                modifier = Modifier.size(48.dp),
                color = warnaLatarIkon,
                contentColor = warnaIkon,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (berhasil) "✓" else "i",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        title = {
            Text(
                text = judul,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = pesan,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onTutup,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(labelTombol)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = warna.surface,
        tonalElevation = 6.dp
    )
}