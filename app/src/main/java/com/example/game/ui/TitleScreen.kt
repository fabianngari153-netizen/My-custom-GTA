package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.DriverId
import com.example.game.model.PersistentProgress
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TwilightNight

@Composable
fun TitleScreen(
    progress: PersistentProgress,
    onPlayFreeRoam: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenJobs: () -> Unit,
    onSelectDriver: (DriverId) -> Unit
) {
    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_solana_1798278389961)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(TwilightNight)) {
        // Full-bleed Miami sunset coastal boulevard key art
        AsyncImage(
            model = R.drawable.img_hero_solana_1798278389961,
            contentDescription = stringResource(R.string.cd_hero_art),
            placeholder = heroPreview,
            error = heroPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic dark gradient scrims for crisp title legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to TwilightNight.copy(alpha = 0.78f),
                        0.32f to TwilightNight.copy(alpha = 0.12f),
                        0.58f to TwilightNight.copy(alpha = 0.28f),
                        1f to TwilightNight.copy(alpha = 0.94f)
                    )
                )
        )

        // Main layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Cash & Best pills
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TwilightNight.copy(alpha = 0.76f),
                    modifier = Modifier.border(1.dp, SunsetAmber.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = "$${formatCash(progress.cash)}",
                        color = SunsetAmber,
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TwilightNight.copy(alpha = 0.76f),
                    modifier = Modifier.border(1.dp, ElectricTurquoise.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = "BEST $${formatCash(progress.bestScore)}",
                        color = ElectricTurquoise,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Stacked Retro-Modern Neon Poster Title
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.tagline),
                    color = ElectricTurquoise,
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    letterSpacing = 3.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "SOLANA",
                        color = NeonCoral,
                        fontFamily = DisplayFontFamily,
                        fontSize = 54.sp,
                        letterSpacing = 2.sp,
                        modifier = Modifier.offset(x = 3.dp, y = 3.dp)
                    )
                    Text(
                        text = "SOLANA",
                        color = IvoryLight,
                        fontFamily = DisplayFontFamily,
                        fontSize = 54.sp,
                        letterSpacing = 2.sp
                    )
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.offset(y = (-8).dp)) {
                    Text(
                        text = "DRIFT",
                        color = ElectricTurquoise,
                        fontFamily = DisplayFontFamily,
                        fontSize = 56.sp,
                        letterSpacing = 5.sp,
                        modifier = Modifier.offset(x = 3.dp, y = 3.dp)
                    )
                    Text(
                        text = "DRIFT",
                        color = SunsetAmber,
                        fontFamily = DisplayFontFamily,
                        fontSize = 56.sp,
                        letterSpacing = 5.sp
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom Duo Picker & Primary Actions
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Elena / Marco duo switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DriverChip(
                        driver = DriverId.ELENA,
                        avatarRes = R.drawable.img_avatar_elena_1798278391073,
                        selected = progress.selectedDriver == DriverId.ELENA,
                        onClick = { onSelectDriver(DriverId.ELENA) },
                        modifier = Modifier.weight(1f).testTag("select_driver_elena")
                    )
                    DriverChip(
                        driver = DriverId.MARCO,
                        avatarRes = R.drawable.img_avatar_marco_1798278390831,
                        selected = progress.selectedDriver == DriverId.MARCO,
                        onClick = { onSelectDriver(DriverId.MARCO) },
                        modifier = Modifier.weight(1f).testTag("select_driver_marco")
                    )
                }

                // Giant glowing PLAY CTA
                Button(
                    onClick = onPlayFreeRoam,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCoral,
                        contentColor = IvoryLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.play_free_roam),
                        fontFamily = DisplayFontFamily,
                        fontSize = 22.sp,
                        letterSpacing = 2.sp
                    )
                }

                // Secondary Actions: JOBS & GARAGE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = onOpenJobs,
                        shape = RoundedCornerShape(16.dp),
                        color = TwilightNight.copy(alpha = 0.85f),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .border(1.5.dp, ElectricTurquoise.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .testTag("title_jobs_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = ElectricTurquoise, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.contracts_label),
                                color = IvoryLight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenGarage,
                        shape = RoundedCornerShape(16.dp),
                        color = TwilightNight.copy(alpha = 0.85f),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .border(1.5.dp, SunsetAmber.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .testTag("title_garage_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = SunsetAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.garage_label),
                                color = IvoryLight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverChip(
    driver: DriverId,
    avatarRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(avatarRes) else null
    val borderColor = if (selected) driver.accent else Color.White.copy(alpha = 0.18f)
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) driver.accent.copy(alpha = 0.22f) else TwilightNight.copy(alpha = 0.75f))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = avatarRes,
            contentDescription = driver.displayName,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .border(1.5.dp, driver.accent, CircleShape)
        )
        Column {
            Text(
                text = driver.displayName,
                color = IvoryLight,
                fontFamily = DisplayFontFamily,
                fontSize = 14.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = if (selected) "ACTIVE" else "TAP SWAP",
                color = if (selected) driver.accent else MistLavender,
                fontFamily = MonoFontFamily,
                fontSize = 9.sp
            )
        }
    }
}
