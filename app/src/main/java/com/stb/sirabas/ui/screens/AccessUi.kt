package com.stb.sirabas.ui.screens

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
internal fun AuthBrandPanel(compact: Boolean = false) {
    val hijauTua = Color(0xFF174536)
    val hijauMuda = Color(0xFF26714F)
    val paddingPanel = if (compact) 12.dp else 20.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(hijauMuda, hijauTua)
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(paddingPanel)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.98f, size.height * 0.12f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.minDimension * 0.38f,
                center = Offset(size.width * 0.9f, size.height * 0.16f)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_stb),
                        contentDescription = "Logo PT Sri Tani Berkah",
                        modifier = Modifier
                            .size(if (compact) 38.dp else 58.dp)
                            .padding(if (compact) 3.dp else 5.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "SIRABAS",
                        color = Color.White,
                        fontSize = if (compact) 17.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    if (!compact) {
                        Text(
                            text = "PT Sri Tani Berkah",
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (!compact) {
                Text(
                    text = "Operasional beras, lebih terhubung.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Produksi dan penjualan dalam satu sistem.",
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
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
        modifier = modifier.heightIn(min = 48.dp),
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
internal fun Modifier.pembatasHeader(): Modifier {
    val garis = MaterialTheme.colorScheme.outlineVariant
    return drawBehind {
        val y = size.height - 0.5.dp.toPx()
        drawLine(garis, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
    }.padding(bottom = 12.dp)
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
        modifier = Modifier.fillMaxWidth().pembatasHeader(),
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
    showBrandHeader: Boolean = true,
    authHeader: Boolean = false,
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
                    if (authHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AccessColors.SoftGreen
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sirabas_arrow_left),
                                        contentDescription = "Kembali",
                                        tint = AccessColors.Green,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "PENDAFTARAN STAF",
                                    color = AccessColors.Green,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = title,
                                    color = AccessColors.Ink,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AccessColors.SoftGold
                            ) {
                                Text(
                                    text = "AKUN BARU",
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 7.dp
                                    ),
                                    color = AccessColors.GoldInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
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
                    if (showBrandHeader) {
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