package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.model.DriverId
import com.example.game.model.HudSnapshot
import com.example.game.render.MinimapRadar
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TwilightNight
import kotlin.math.hypot

@Composable
fun GameHud(
    engine: GameEngine,
    hud: HudSnapshot,
    frameTick: Long,
    onOpenJobs: () -> Unit,
    onOpenPhone: () -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onSwitchDriver: (DriverId) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top HUD Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Minimap + Driver badge + Armor/Nitro bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MinimapRadar(
                    engine = engine,
                    frameTick = frameTick,
                    contentDescriptionText = stringResource(R.string.cd_minimap)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TwilightNight.copy(alpha = 0.82f),
                    modifier = Modifier.border(1.dp, hud.activeDriver.accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = hud.districtName,
                            color = IvoryLight,
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                        // Armor / Chassis bar
                        HudBar(
                            ratio = hud.vehicleHealthRatio,
                            color = if (hud.vehicleHealthRatio < 0.35f) AlertRed else PalmEmerald,
                            label = if (hud.inVehicle) "HP" else "HP",
                            width = 88.dp
                        )
                        // Armor bar
                        HudBar(
                            ratio = hud.playerArmorRatio,
                            color = Color(0xFF3E92FF),
                            label = "AR",
                            width = 88.dp
                        )
                        // Nitro bar
                        HudBar(
                            ratio = hud.nitroRatio,
                            color = ElectricTurquoise,
                            label = "N2",
                            width = 88.dp
                        )
                        if (hud.hasGpsWaypoint) {
                            Text(
                                text = "GPS ${hud.gpsDistanceMeters}m",
                                color = ElectricTurquoise,
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            // Right: Cash, Heat Wanted Stars, Jobs button, Sound/Pause, Active Job card
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Driver swap avatar button (48dp touch target)
                    val avatarRes = if (hud.activeDriver == DriverId.ELENA) {
                        R.drawable.img_avatar_elena_1798278391073
                    } else {
                        R.drawable.img_avatar_marco_1798278390831
                    }
                    val previewPainter = if (LocalInspectionMode.current) painterResource(avatarRes) else null
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                val next = if (hud.activeDriver == DriverId.ELENA) DriverId.MARCO else DriverId.ELENA
                                onSwitchDriver(next)
                            }
                            .testTag("hud_driver_switch"),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = avatarRes,
                            contentDescription = if (hud.activeDriver == DriverId.ELENA) {
                                stringResource(R.string.cd_avatar_elena)
                            } else {
                                stringResource(R.string.cd_avatar_marco)
                            },
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(2.dp, hud.activeDriver.accent, CircleShape)
                        )
                    }

                    // Phone button (GPS Map + Radio FM + Apps)
                    Surface(
                        onClick = onOpenPhone,
                        shape = RoundedCornerShape(12.dp),
                        color = TwilightNight.copy(alpha = 0.84f),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, ElectricTurquoise.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .testTag("hud_phone_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = "Phone", tint = ElectricTurquoise, modifier = Modifier.size(16.dp))
                            Text(
                                text = "PHONE",
                                color = IvoryLight,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Jobs quick button
                    Surface(
                        onClick = onOpenJobs,
                        shape = RoundedCornerShape(12.dp),
                        color = TwilightNight.copy(alpha = 0.84f),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, NeonCoral.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .testTag("hud_jobs_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.contracts_label),
                                color = IvoryLight,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(TwilightNight.copy(alpha = 0.82f))
                            .testTag("hud_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (hud.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (hud.soundEnabled) ElectricTurquoise else MistLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(TwilightNight.copy(alpha = 0.82f))
                            .testTag("hud_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause_button),
                            tint = IvoryLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Cash Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TwilightNight.copy(alpha = 0.86f),
                    modifier = Modifier.border(1.dp, SunsetAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "$${formatCash(hud.cash)}",
                        color = SunsetAmber,
                        fontFamily = DisplayFontFamily,
                        fontSize = 18.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                // Heat Wanted Stars Row
                if (hud.heatStars > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TwilightNight.copy(alpha = 0.85f),
                        modifier = Modifier.border(
                            1.dp,
                            if (hud.heatCoolingProgress > 0.05f) PalmEmerald else NeonCoral,
                            RoundedCornerShape(12.dp)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(5) { idx ->
                                    val lit = idx < hud.heatStars
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = if (lit) {
                                            if ((frameTick / 10L) % 2L == 0L) NeonCoral else SunsetAmber
                                        } else {
                                            Color.White.copy(alpha = 0.16f)
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (hud.heliActive) {
                                Text(
                                    text = "AIR PATROL",
                                    color = AlertRed,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp
                                )
                            }
                            if (hud.heatCoolingProgress > 0.05f) {
                                Text(
                                    text = "COOLING ${((1f - hud.heatCoolingProgress) * 100).toInt()}%",
                                    color = PalmEmerald,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                // Active Radio Station Pill
                Surface(
                    onClick = onOpenPhone,
                    shape = RoundedCornerShape(10.dp),
                    color = TwilightNight.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, hud.radioStation.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = hud.radioStation.accent, modifier = Modifier.size(12.dp))
                        Text(hud.radioStation.displayName, color = IvoryLight, fontFamily = MonoFontFamily, fontSize = 9.sp)
                    }
                }

                // Active Contract Card
                if (hud.jobTitle != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TwilightNight.copy(alpha = 0.88f),
                        modifier = Modifier.border(1.dp, NeonCoral.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = hud.jobTitle,
                                color = NeonCoral,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 11.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = hud.jobProgressText ?: "",
                                    color = ElectricTurquoise,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${hud.jobTimerSec}s",
                                    color = if (hud.jobTimerSec <= 10) AlertRed else IvoryLight,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Center Toast Event Banner
        AnimatedVisibility(
            visible = hud.toastText != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 116.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = TwilightNight.copy(alpha = 0.9f),
                modifier = Modifier.border(1.5.dp, hud.toastColor.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
            ) {
                Text(
                    text = hud.toastText ?: "",
                    color = hud.toastColor,
                    fontFamily = DisplayFontFamily,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // Bottom Controls Bar (Virtual Joystick + Speedometer + Action Cluster)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Smooth Floating 360 Joystick
            VirtualJoystick(
                accent = hud.activeDriver.accent,
                onMove = { dx, dy ->
                    engine.joyX = dx
                    engine.joyY = dy
                },
                modifier = Modifier.testTag("virtual_joystick")
            )

            // Center compact Speedometer readout when driving
            if (hud.inVehicle) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TwilightNight.copy(alpha = 0.78f),
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${hud.speedMph}",
                            color = IvoryLight,
                            fontFamily = DisplayFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = "MPH",
                            color = ElectricTurquoise,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }

            // Right: Ergonomic Action Thumb Cluster
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Upper row: Contextual HORN + RIDE/EXIT + SMOKE + EMP PULSE
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hud.inVehicle) {
                        Surface(
                            onClick = { engine.honkHorn() },
                            shape = CircleShape,
                            color = TwilightNight.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.5.dp, SunsetAmber.copy(alpha = 0.75f), CircleShape)
                                .testTag("action_horn_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = "Horn", tint = SunsetAmber, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    if (hud.inVehicle || hud.nearVehiclePrompt) {
                        Surface(
                            onClick = { engine.toggleEnterExitVehicle() },
                            shape = CircleShape,
                            color = if (hud.inVehicle) TwilightNight.copy(alpha = 0.85f) else PalmEmerald,
                            modifier = Modifier
                                .size(52.dp)
                                .border(
                                    2.dp,
                                    if (hud.inVehicle) IvoryLight.copy(alpha = 0.55f) else IvoryLight,
                                    CircleShape
                                )
                                .testTag("action_ride_button")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (hud.inVehicle) Icons.Rounded.DirectionsWalk else Icons.Rounded.DirectionsCar,
                                    contentDescription = if (hud.inVehicle) {
                                        stringResource(R.string.action_exit_car)
                                    } else {
                                        stringResource(R.string.action_enter_car)
                                    },
                                    tint = if (hud.inVehicle) IvoryLight else TwilightNight,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = if (hud.inVehicle) "EXIT" else "RIDE",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hud.inVehicle) IvoryLight else TwilightNight
                                )
                            }
                        }
                    }

                    // Smoke Screen stealth gadget button
                    CooldownGadgetButton(
                        label = "SMK",
                        icon = Icons.Rounded.Cloud,
                        readyRatio = hud.smokeReadyRatio,
                        accent = IvoryLight,
                        onClick = { engine.triggerSmokeScreen() },
                        modifier = Modifier.testTag("action_smoke_button")
                    )

                    // EMP Pulse ring button
                    CooldownGadgetButton(
                        label = "EMP",
                        icon = Icons.Rounded.Radar,
                        readyRatio = hud.empReadyRatio,
                        accent = ElectricTurquoise,
                        onClick = { engine.triggerEmpPulse() },
                        modifier = Modifier.testTag("action_emp_button")
                    )
                }

                // Lower row: DRIFT/BRAKE + NITRO + GAS
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (hud.inVehicle) {
                        HoldPadButton(
                            label = "DRIFT",
                            color = SunsetAmber,
                            size = 62.dp,
                            onPressedChange = { engine.driftPressed = it },
                            modifier = Modifier.testTag("action_drift_button")
                        )
                    }

                    HoldPadButton(
                        label = if (hud.inVehicle) "NITRO" else "RUN",
                        color = ElectricTurquoise,
                        size = 62.dp,
                        icon = Icons.Rounded.Bolt,
                        onPressedChange = { engine.nitroPressed = it },
                        modifier = Modifier.testTag("action_nitro_button")
                    )

                    if (hud.inVehicle) {
                        HoldPadButton(
                            label = "GAS",
                            color = NeonCoral,
                            size = 74.dp,
                            icon = Icons.Rounded.Speed,
                            onPressedChange = { engine.gasPressed = it },
                            modifier = Modifier.testTag("action_gas_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudBar(ratio: Float, color: Color, label: String, width: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = MistLavender, fontFamily = MonoFontFamily, fontSize = 8.sp, modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .width(width - 20.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CooldownGadgetButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    readyRatio: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReady = readyRatio >= 0.99f
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(TwilightNight.copy(alpha = 0.86f))
            .clickable(enabled = isReady, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 5f)
            )
            drawArc(
                color = if (isReady) accent else SunsetAmber,
                startAngle = -90f,
                sweepAngle = 360f * readyRatio,
                useCenter = false,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isReady) accent else MistLavender.copy(alpha = 0.55f),
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                color = if (isReady) accent else MistLavender.copy(alpha = 0.55f),
                fontFamily = MonoFontFamily,
                fontSize = 8.sp
            )
        }
    }
}

@Composable
private fun HoldPadButton(
    label: String,
    color: Color,
    size: Dp,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = if (pressed) {
                        listOf(color, color.copy(alpha = 0.72f))
                    } else {
                        listOf(color.copy(alpha = 0.38f), TwilightNight.copy(alpha = 0.88f))
                    }
                )
            )
            .border(if (pressed) 3.dp else 2.dp, if (pressed) IvoryLight else color, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (pressed) TwilightNight else IvoryLight,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                color = if (pressed) TwilightNight else IvoryLight,
                fontFamily = DisplayFontFamily,
                fontSize = if (size >= 70.dp) 12.sp else 10.sp,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    accent: Color,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val baseSize = 132.dp
    Box(
        modifier = modifier
            .size(baseSize)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val maxR = size.width * 0.36f
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    fun updateFrom(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxR && dist > 0.001f) {
                            Offset(delta.x / dist * maxR, delta.y / dist * maxR)
                        } else {
                            delta
                        }
                        knobOffset = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                    updateFrom(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val drag = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!drag.pressed) break
                        updateFrom(drag.position)
                        drag.consume()
                    } while (true)
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.width * 0.44f
            drawCircle(TwilightNight.copy(alpha = 0.58f), r, c)
            drawCircle(accent.copy(alpha = 0.5f), r, c, style = Stroke(width = 3f))
            drawCircle(accent.copy(alpha = 0.14f), r * 0.52f, c, style = Stroke(width = 2f))
            val knobPos = c + knobOffset
            drawCircle(accent.copy(alpha = 0.9f), size.width * 0.18f, knobPos)
            drawCircle(IvoryLight.copy(alpha = 0.9f), size.width * 0.18f, knobPos, style = Stroke(width = 3f))
        }
    }
}

fun formatCash(amount: Int): String {
    return "%,d".format(amount)
}
